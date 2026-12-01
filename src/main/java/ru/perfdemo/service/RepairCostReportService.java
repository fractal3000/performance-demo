package ru.perfdemo.service;

import io.jmix.core.DataManager;
import io.jmix.core.FetchPlan;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.stereotype.Service;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairCostReportRow;
import ru.perfdemo.entity.Wagon;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RepairCostReportService {

    private final DataManager dataManager;
    private final ObservationRegistry observationRegistry;

    public RepairCostReportService(DataManager dataManager, ObservationRegistry observationRegistry) {
        this.dataManager = dataManager;
        this.observationRegistry = observationRegistry;
    }

    /**
     * Стоимость ремонтов, начатых в период с {@code from} по {@code to} включительно,
     * по депо и собственникам вагонов.
     */
    public List<RepairCostReportRow> build(LocalDate from, LocalDate to) {
        // Собственное наблюдение «построение справки»: таймер depot.report.build с меткой длины
        // периода. Сами даты меняются от запуска к запуску, поэтому они только в трассе.
        return Observation.createNotStarted("depot.report.build", observationRegistry)
                .contextualName("build repair cost report")
                .lowCardinalityKeyValue("report", "repair-cost")
                .lowCardinalityKeyValue("report.period", periodBucket(from, to))
                .highCardinalityKeyValue("report.from", from.toString())
                .highCardinalityKeyValue("report.to", to.toString())
                .observe(() -> load(from, to));
    }

    private List<RepairCostReportRow> load(LocalDate from, LocalDate to) {
        List<Repair> repairs = dataManager.load(Repair.class)
                .query("select r from Repair r where r.startDate >= :from and r.startDate <= :to")
                .parameter("from", from)
                .parameter("to", to)
                .fetchPlan(fp -> fp.addFetchPlan(FetchPlan.BASE)
                        .add("depot", FetchPlan.BASE)
                        .add("wagon", wagon -> wagon
                                .addFetchPlan(FetchPlan.BASE)
                                .add("owner", FetchPlan.BASE)))
                .list();

        // Вагон считается один раз в каждой строке справки, сколько бы ремонтов в этом депо у него ни было
        Map<Wagon, List<Repair>> repairsByWagon = repairs.stream()
                .collect(Collectors.groupingBy(Repair::getWagon));

        Map<RowKey, RepairCostReportRow> rows = new HashMap<>();
        repairsByWagon.forEach((wagon, wagonRepairs) -> {
            Set<RowKey> rowsOfWagon = new HashSet<>();
            for (Repair repair : wagonRepairs) {
                RowKey key = new RowKey(repair.getDepot().getId(), wagon.getOwner().getId());
                RepairCostReportRow row = rows.computeIfAbsent(key,
                        k -> newRow(repair.getDepot().getName(), wagon.getOwner().getName()));
                row.setRepairCount(row.getRepairCount() + 1);
                row.setTotalCost(row.getTotalCost().add(repair.getCost()));
                if (rowsOfWagon.add(key)) {
                    row.setWagonCount(row.getWagonCount() + 1);
                }
            }
        });

        return rows.values().stream()
                .sorted(Comparator.comparing(RepairCostReportRow::getDepotName)
                        .thenComparing(RepairCostReportRow::getOwnerName))
                .toList();
    }

    private record RowKey(UUID depotId, UUID ownerId) {
    }

    static String periodBucket(LocalDate from, LocalDate to) {
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days <= 31) {
            return "month";
        }
        if (days <= 92) {
            return "quarter";
        }
        return days <= 366 ? "year" : "over-year";
    }

    private RepairCostReportRow newRow(String depotName, String ownerName) {
        RepairCostReportRow row = dataManager.create(RepairCostReportRow.class);
        row.setDepotName(depotName);
        row.setOwnerName(ownerName);
        row.setRepairCount(0L);
        row.setWagonCount(0L);
        row.setTotalCost(BigDecimal.ZERO);
        return row;
    }
}
