package ru.perfdemo.entity;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.InstanceName;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JmixEntity
@Table(name = "PART", indexes = {
        @Index(name = "IDX_PART_PART_TYPE", columnList = "PART_TYPE_ID"),
        @Index(name = "IDX_PART_WAGON", columnList = "WAGON_ID")
})
@Entity
public class Part {

    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @NotNull
    @JoinColumn(name = "PART_TYPE_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private PartType partType;

    @InstanceName
    @NotNull
    @Column(name = "FACTORY_NUMBER", nullable = false, length = 20)
    private String factoryNumber;

    @NotNull
    @Column(name = "MANUFACTURE_YEAR", nullable = false)
    private Integer manufactureYear;

    @JoinColumn(name = "WAGON_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private Wagon wagon;

    @NotNull
    @Column(name = "CONDITION_", nullable = false, length = 50)
    private String condition = PartCondition.SERVICEABLE.getId();

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public PartType getPartType() {
        return partType;
    }

    public void setPartType(PartType partType) {
        this.partType = partType;
    }

    public String getFactoryNumber() {
        return factoryNumber;
    }

    public void setFactoryNumber(String factoryNumber) {
        this.factoryNumber = factoryNumber;
    }

    public Integer getManufactureYear() {
        return manufactureYear;
    }

    public void setManufactureYear(Integer manufactureYear) {
        this.manufactureYear = manufactureYear;
    }

    public Wagon getWagon() {
        return wagon;
    }

    public void setWagon(Wagon wagon) {
        this.wagon = wagon;
    }

    public PartCondition getCondition() {
        return condition == null ? null : PartCondition.fromId(condition);
    }

    public void setCondition(PartCondition condition) {
        this.condition = condition == null ? null : condition.getId();
    }
}
