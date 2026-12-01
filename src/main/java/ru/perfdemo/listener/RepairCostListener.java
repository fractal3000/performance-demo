package ru.perfdemo.listener;

import io.jmix.core.EntityStates;
import io.jmix.core.event.EntitySavingEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairWork;
import ru.perfdemo.service.RepairCostCalculator;

/**
 * Пересчитывает сумму работы и стоимость ремонта при сохранении.
 * Работы редактируются только в карточке ремонта, поэтому ремонт всегда
 * сохраняется вместе с ними.
 */
@Component
public class RepairCostListener {

    private final RepairCostCalculator calculator;
    private final EntityStates entityStates;

    public RepairCostListener(RepairCostCalculator calculator, EntityStates entityStates) {
        this.calculator = calculator;
        this.entityStates = entityStates;
    }

    @EventListener
    public void onRepairWorkSaving(EntitySavingEvent<RepairWork> event) {
        RepairWork work = event.getEntity();
        work.setAmount(calculator.workAmount(work));
    }

    @EventListener
    public void onRepairSaving(EntitySavingEvent<Repair> event) {
        Repair repair = event.getEntity();
        if (entityStates.isLoaded(repair, "works")) {
            repair.setCost(calculator.repairCost(repair));
        }
    }
}
