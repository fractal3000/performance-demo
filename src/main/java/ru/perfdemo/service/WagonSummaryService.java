package ru.perfdemo.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.jmix.core.DataManager;
import io.jmix.core.entity.KeyValueEntity;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.cache.CaffeineCacheMetrics;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ru.perfdemo.entity.RepairKind;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class WagonSummaryService {

    private final DataManager dataManager;
    private final Cache<String, WagonSummary> cache;

    public WagonSummaryService(DataManager dataManager,
                               MeterRegistry meterRegistry,
                               @Value("${depot.wagon-summary.cache.maximum-size:5000}") long maximumSize,
                               @Value("${depot.wagon-summary.cache.expire-after-write:10m}") Duration expireAfterWrite) {
        this.dataManager = dataManager;
        // Правильное решение: кеш ограничен и по числу записей, и по времени жизни. Неограниченная
        // карта растёт с каждым новым вагоном и при 20 000 вагонов съедает кучу (ветка perf/06).
        this.cache = CaffeineCacheMetrics.monitor(meterRegistry,
                Caffeine.newBuilder()
                        .maximumSize(maximumSize)
                        .expireAfterWrite(expireAfterWrite)
                        .recordStats()
                        .<String, WagonSummary>build(),
                "wagonSummary");
    }

    /**
     * Сводка по вагону с указанным номером; null, если такого вагона нет.
     */
    @Nullable
    public WagonSummary getSummary(String wagonNumber) {
        return cache.get(wagonNumber, this::calculate);
    }

    public void evict(String wagonNumber) {
        cache.invalidate(wagonNumber);
    }

    // Правильное решение: сводку считает база одним агрегатным запросом, ремонты как сущности не загружаются
    @Nullable
    WagonSummary calculate(String wagonNumber) {
        List<KeyValueEntity> rows = dataManager.loadValues("""
                        select r.kind, count(r), sum(r.cost), max(r.startDate)
                        from Repair r
                        where r.wagon.number = :number
                        group by r.kind""")
                .properties("kind", "repairCount", "totalCost", "lastRepairDate")
                .parameter("number", wagonNumber)
                .list();
        if (rows.isEmpty() && !wagonExists(wagonNumber)) {
            return null;
        }

        long repairCount = 0;
        BigDecimal totalCost = BigDecimal.ZERO;
        LocalDate lastRepairDate = null;
        List<WagonSummary.KindSummary> byKind = new ArrayList<>();
        for (KeyValueEntity row : rows) {
            long count = row.<Number>getValue("repairCount").longValue();
            BigDecimal cost = row.getValue("totalCost");
            LocalDate date = row.getValue("lastRepairDate");
            repairCount += count;
            totalCost = totalCost.add(cost);
            if (lastRepairDate == null || date.isAfter(lastRepairDate)) {
                lastRepairDate = date;
            }
            byKind.add(new WagonSummary.KindSummary(toKind(row.getValue("kind")), count, cost));
        }
        byKind.sort(Comparator.comparing(WagonSummary.KindSummary::kind));
        return new WagonSummary(wagonNumber, repairCount, totalCost, lastRepairDate, List.copyOf(byKind));
    }

    private boolean wagonExists(String wagonNumber) {
        return dataManager.loadValue("select count(w) from Wagon w where w.number = :number", Long.class)
                .parameter("number", wagonNumber)
                .one() > 0;
    }

    private static RepairKind toKind(Object value) {
        return value instanceof RepairKind kind ? kind : RepairKind.fromId((String) value);
    }
}
