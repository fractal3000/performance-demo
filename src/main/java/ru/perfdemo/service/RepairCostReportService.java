package ru.perfdemo.service;

import io.jmix.core.DataManager;
import io.jmix.core.entity.KeyValueEntity;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.stereotype.Service;
import ru.perfdemo.entity.RepairCostReportRow;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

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
        // Правильное решение: собственное наблюдение «построение справки». Таймер
        // depot.report.build с меткой длины периода показывает, как время зависит от периода:
        // линейно при проекции, квадратично при сущностях в HashMap (ветка perf/03).
        // Сами даты меняются от запуска к запуску, поэтому они только в трассе.
        return Observation.createNotStarted("depot.report.build", observationRegistry)
                .contextualName("build repair cost report")
                .lowCardinalityKeyValue("report", "repair-cost")
                .lowCardinalityKeyValue("report.period", periodBucket(from, to))
                .highCardinalityKeyValue("report.from", from.toString())
                .highCardinalityKeyValue("report.to", to.toString())
                .observe(() -> load(from, to));
    }

    private List<RepairCostReportRow> load(LocalDate from, LocalDate to) {
        // Правильное решение: справку строит проекция (loadValues) с группировкой в базе. Загрузка
        // ремонтов с вагонами как сущностей и раскладка их в HashMap по вагону вырождается в
        // квадратичное время: у вагона константный hashCode (jmix#5571, см. Wagon), ветка perf/03.
        List<KeyValueEntity> rows = dataManager.loadValues("""
                        select d.name, o.name, count(r), sum(r.cost)
                        from Repair r join r.depot d join r.wagon w join w.owner o
                        where r.startDate >= :from and r.startDate <= :to
                        group by d.id, d.name, o.id, o.name
                        order by d.name, o.name""")
                .properties("depotName", "ownerName", "repairCount", "totalCost")
                .parameter("from", from)
                .parameter("to", to)
                .list();

        return rows.stream().map(this::toRow).toList();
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

    private RepairCostReportRow toRow(KeyValueEntity value) {
        RepairCostReportRow row = dataManager.create(RepairCostReportRow.class);
        row.setDepotName(value.getValue("depotName"));
        row.setOwnerName(value.getValue("ownerName"));
        row.setRepairCount(value.<Number>getValue("repairCount").longValue());
        row.setTotalCost(value.<BigDecimal>getValue("totalCost"));
        return row;
    }
}
