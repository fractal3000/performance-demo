package ru.perfdemo.service;

import io.jmix.core.DataManager;
import io.jmix.core.entity.KeyValueEntity;
import org.springframework.stereotype.Service;
import ru.perfdemo.entity.RepairCostReportRow;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class RepairCostReportService {

    private final DataManager dataManager;

    public RepairCostReportService(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    /**
     * Стоимость ремонтов, начатых в период с {@code from} по {@code to} включительно,
     * по депо и собственникам вагонов.
     */
    public List<RepairCostReportRow> build(LocalDate from, LocalDate to) {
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

    private RepairCostReportRow toRow(KeyValueEntity value) {
        RepairCostReportRow row = dataManager.create(RepairCostReportRow.class);
        row.setDepotName(value.getValue("depotName"));
        row.setOwnerName(value.getValue("ownerName"));
        row.setRepairCount(value.<Number>getValue("repairCount").longValue());
        row.setTotalCost(value.<BigDecimal>getValue("totalCost"));
        return row;
    }
}
