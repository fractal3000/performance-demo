package ru.perfdemo.service;

import io.jmix.core.DataManager;
import io.jmix.core.entity.KeyValueEntity;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import ru.perfdemo.entity.RepairKind;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class WagonSummaryService {

    // Сводка считается не чаще раза в минуту на вагон: ключ включает минуту запроса
    private static final Map<SummaryKey, WagonSummary> SUMMARIES = new ConcurrentHashMap<>();

    private record SummaryKey(String wagonNumber, LocalDateTime minute) {
    }

    private final DataManager dataManager;

    public WagonSummaryService(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    /**
     * Сводка по вагону с указанным номером; null, если такого вагона нет.
     */
    @Nullable
    public WagonSummary getSummary(String wagonNumber) {
        SummaryKey key = new SummaryKey(wagonNumber, LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
        WagonSummary summary = SUMMARIES.get(key);
        if (summary == null) {
            summary = calculate(wagonNumber);
            if (summary != null) {
                SUMMARIES.put(key, summary);
            }
        }
        return summary;
    }

    public void evict(String wagonNumber) {
        SUMMARIES.keySet().removeIf(key -> key.wagonNumber().equals(wagonNumber));
    }

    // Итоги считает база агрегатным запросом, ремонты как сущности не загружаются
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
        return new WagonSummary(wagonNumber, repairCount, totalCost, lastRepairDate, List.copyOf(byKind),
                loadRepairHistory(wagonNumber));
    }

    private List<WagonSummary.RepairHistoryItem> loadRepairHistory(String wagonNumber) {
        List<KeyValueEntity> rows = dataManager.loadValues("""
                        select r.actNumber, d.name, r.kind, r.startDate, r.endDate, r.cost,
                               t.code, t.name, w.quantity, w.amount
                        from RepairWork w join w.repair r join r.depot d join w.workType t
                        where r.wagon.number = :number
                        order by r.startDate desc, r.actNumber, t.code""")
                .properties("actNumber", "depotName", "kind", "startDate", "endDate", "cost",
                        "workCode", "workName", "quantity", "amount")
                .parameter("number", wagonNumber)
                .list();

        Map<String, WagonSummary.RepairHistoryItem> repairs = new LinkedHashMap<>();
        for (KeyValueEntity row : rows) {
            WagonSummary.RepairHistoryItem repair = repairs.computeIfAbsent(row.getValue("actNumber"),
                    actNumber -> new WagonSummary.RepairHistoryItem(actNumber, row.getValue("depotName"),
                            toKind(row.getValue("kind")), row.getValue("startDate"), row.getValue("endDate"),
                            row.getValue("cost"), new ArrayList<>()));
            repair.works().add(new WagonSummary.WorkItem(row.getValue("workCode"), row.getValue("workName"),
                    row.<Integer>getValue("quantity"), row.getValue("amount")));
        }
        return List.copyOf(repairs.values());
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
