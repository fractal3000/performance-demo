package ru.perfdemo.service;

import ru.perfdemo.entity.RepairKind;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Сводка по ремонтам вагона: всего и по видам ремонта.
 */
public record WagonSummary(String wagonNumber,
                           long repairCount,
                           BigDecimal totalCost,
                           LocalDate lastRepairDate,
                           List<KindSummary> byKind) {

    public record KindSummary(RepairKind kind, long repairCount, BigDecimal totalCost) {
    }
}
