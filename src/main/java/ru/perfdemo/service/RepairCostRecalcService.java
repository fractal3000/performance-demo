package ru.perfdemo.service;

import io.jmix.core.DataManager;
import io.jmix.core.FetchPlan;
import io.jmix.core.SaveContext;
import io.jmix.core.entity.KeyValueEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ru.perfdemo.entity.Repair;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

/**
 * Пересчёт стоимости ремонтов депо за период по работам: стоимость ремонта равна сумме
 * цены, умноженной на количество, по всем его работам.
 */
@Service
public class RepairCostRecalcService {

    private static final Logger log = LoggerFactory.getLogger(RepairCostRecalcService.class);

    private final DataManager dataManager;
    private final int batchSize;

    public RepairCostRecalcService(DataManager dataManager,
                                   @Value("${depot.recalc.batch-size:500}") int batchSize) {
        this.dataManager = dataManager;
        this.batchSize = batchSize;
    }

    public record Result(int processed, int changed, boolean cancelled) {
    }

    public long countRepairs(UUID depotId, LocalDate from, LocalDate to) {
        return dataManager.loadValue("""
                        select count(r) from Repair r
                        where r.depot.id = :depotId and r.startDate >= :from and r.startDate <= :to""", Long.class)
                .parameter("depotId", depotId)
                .parameter("from", from)
                .parameter("to", to)
                .one();
    }

    /**
     * @param onProgress получает число обработанных ремонтов после каждого пакета
     * @param cancelled  проверяется между пакетами; уже сохранённые пакеты остаются сохранёнными
     */
    public Result recalculate(UUID depotId, LocalDate from, LocalDate to,
                              IntConsumer onProgress, BooleanSupplier cancelled) {
        List<UUID> ids = dataManager.loadValues("""
                        select r.id from Repair r
                        where r.depot.id = :depotId and r.startDate >= :from and r.startDate <= :to
                        order by r.id""")
                .properties("id")
                .parameter("depotId", depotId)
                .parameter("from", from)
                .parameter("to", to)
                .list()
                .stream()
                .map(v -> v.<UUID>getValue("id"))
                .toList();

        int processed = 0;
        int changed = 0;
        // Правильное решение: пакетами, каждый пакет в своей короткой транзакции. Одна транзакция
        // на десятки тысяч ремонтов держит соединение и блокировки строк всё время пересчёта.
        for (int start = 0; start < ids.size(); start += batchSize) {
            if (cancelled.getAsBoolean()) {
                log.info("Пересчёт стоимости отменён после {} ремонтов из {}", processed, ids.size());
                return new Result(processed, changed, true);
            }
            List<UUID> batch = ids.subList(start, Math.min(start + batchSize, ids.size()));
            changed += recalculateBatch(batch);
            processed += batch.size();
            onProgress.accept(processed);
        }
        return new Result(processed, changed, false);
    }

    private int recalculateBatch(List<UUID> repairIds) {
        Map<UUID, BigDecimal> costs = new HashMap<>();
        for (KeyValueEntity row : dataManager.loadValues("""
                        select w.repair.id, sum(w.price * w.quantity)
                        from RepairWork w
                        where w.repair.id in :ids
                        group by w.repair.id""")
                .properties("repairId", "cost")
                .parameter("ids", repairIds)
                .list()) {
            costs.put(row.getValue("repairId"), toBigDecimal(row.getValue("cost")));
        }

        List<Repair> repairs = dataManager.load(Repair.class)
                .query("select r from Repair r where r.id in :ids")
                .parameter("ids", repairIds)
                .fetchPlan(FetchPlan.BASE)
                .list();

        SaveContext saveContext = new SaveContext().setDiscardSaved(true);
        for (Repair repair : repairs) {
            BigDecimal cost = costs.getOrDefault(repair.getId(), BigDecimal.ZERO);
            if (repair.getCost().compareTo(cost) != 0) {
                repair.setCost(cost);
                saveContext.saving(repair);
            }
        }
        int changed = saveContext.getEntitiesToSave().size();
        if (changed > 0) {
            dataManager.save(saveContext);
        }
        return changed;
    }

    private static BigDecimal toBigDecimal(Object value) {
        return value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString());
    }
}
