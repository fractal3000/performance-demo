package ru.perfdemo.service;

import ru.perfdemo.entity.RepairKind;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Сводка по ремонтам вагона: всего, по видам ремонта и история ремонтов с работами.
 */
public record WagonSummary(String wagonNumber,
                           long repairCount,
                           BigDecimal totalCost,
                           LocalDate lastRepairDate,
                           List<KindSummary> byKind,
                           List<RepairHistoryItem> repairs) {

    public record KindSummary(RepairKind kind, long repairCount, BigDecimal totalCost) {
    }

    public record RepairHistoryItem(String actNumber, String depotName, RepairKind kind,
                                    LocalDate startDate, LocalDate endDate, BigDecimal cost,
                                    List<WorkItem> works) {
    }

    public record WorkItem(String workCode, String workName, int quantity, BigDecimal amount) {
    }
}
