package ru.perfdemo.service;

import org.springframework.stereotype.Component;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairWork;

import java.math.BigDecimal;
import java.util.List;

@Component
public class RepairCostCalculator {

    public BigDecimal workAmount(RepairWork work) {
        if (work.getPrice() == null || work.getQuantity() == null) {
            return BigDecimal.ZERO;
        }
        return work.getPrice().multiply(BigDecimal.valueOf(work.getQuantity()));
    }

    public BigDecimal repairCost(Repair repair) {
        List<RepairWork> works = repair.getWorks();
        if (works == null) {
            return BigDecimal.ZERO;
        }
        return works.stream()
                .map(this::workAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
