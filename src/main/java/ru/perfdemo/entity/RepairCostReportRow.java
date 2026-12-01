package ru.perfdemo.entity;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.entity.annotation.JmixId;
import io.jmix.core.metamodel.annotation.InstanceName;
import io.jmix.core.metamodel.annotation.JmixEntity;
import io.jmix.core.metamodel.annotation.JmixProperty;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Строка справки «Стоимость ремонтов»: депо, собственник, число ремонтов, число вагонов и стоимость
 * ремонтов за период.
 */
@JmixEntity(annotatedPropertiesOnly = true)
public class RepairCostReportRow {

    @JmixId
    @JmixGeneratedValue
    @JmixProperty(mandatory = true)
    private UUID id;

    @InstanceName
    @JmixProperty(mandatory = true)
    private String depotName;

    @JmixProperty(mandatory = true)
    private String ownerName;

    @JmixProperty(mandatory = true)
    private Long repairCount;

    @JmixProperty(mandatory = true)
    private Long wagonCount;

    @JmixProperty(mandatory = true)
    private BigDecimal totalCost;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getDepotName() {
        return depotName;
    }

    public void setDepotName(String depotName) {
        this.depotName = depotName;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public Long getRepairCount() {
        return repairCount;
    }

    public void setRepairCount(Long repairCount) {
        this.repairCount = repairCount;
    }

    public Long getWagonCount() {
        return wagonCount;
    }

    public void setWagonCount(Long wagonCount) {
        this.wagonCount = wagonCount;
    }

    public BigDecimal getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(BigDecimal totalCost) {
        this.totalCost = totalCost;
    }
}
