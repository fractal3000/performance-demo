package ru.perfdemo.entity;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.Composition;
import io.jmix.core.metamodel.annotation.InstanceName;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@JmixEntity
@Table(name = "REPAIR", indexes = {
        @Index(name = "IDX_REPAIR_DEPOT_ACT_NUMBER", columnList = "DEPOT_ID, ACT_NUMBER", unique = true),
        @Index(name = "IDX_REPAIR_WAGON", columnList = "WAGON_ID"),
        @Index(name = "IDX_REPAIR_DEPOT", columnList = "DEPOT_ID"),
        @Index(name = "IDX_REPAIR_START_DATE", columnList = "START_DATE")
})
@Entity
public class Repair {

    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @InstanceName
    @NotNull
    @Column(name = "ACT_NUMBER", nullable = false, length = 20)
    private String actNumber;

    @NotNull
    @JoinColumn(name = "WAGON_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Wagon wagon;

    @NotNull
    @JoinColumn(name = "DEPOT_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Depot depot;

    @NotNull
    @Column(name = "KIND", nullable = false, length = 50)
    private String kind;

    @NotNull
    @Column(name = "START_DATE", nullable = false)
    private LocalDate startDate;

    @Column(name = "END_DATE")
    private LocalDate endDate;

    @NotNull
    @Column(name = "STATUS", nullable = false, length = 50)
    private String status = RepairStatus.OPEN.getId();

    @NotNull
    @Column(name = "COST", nullable = false, precision = 15, scale = 2)
    private BigDecimal cost = BigDecimal.ZERO;

    @Composition
    @OneToMany(mappedBy = "repair")
    private List<RepairWork> works;

    @Composition
    @OneToMany(mappedBy = "repair")
    private List<PartReplacement> partReplacements;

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

    public String getActNumber() {
        return actNumber;
    }

    public void setActNumber(String actNumber) {
        this.actNumber = actNumber;
    }

    public Wagon getWagon() {
        return wagon;
    }

    public void setWagon(Wagon wagon) {
        this.wagon = wagon;
    }

    public Depot getDepot() {
        return depot;
    }

    public void setDepot(Depot depot) {
        this.depot = depot;
    }

    public RepairKind getKind() {
        return kind == null ? null : RepairKind.fromId(kind);
    }

    public void setKind(RepairKind kind) {
        this.kind = kind == null ? null : kind.getId();
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public RepairStatus getStatus() {
        return status == null ? null : RepairStatus.fromId(status);
    }

    public void setStatus(RepairStatus status) {
        this.status = status == null ? null : status.getId();
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }

    public List<RepairWork> getWorks() {
        return works;
    }

    public void setWorks(List<RepairWork> works) {
        this.works = works;
    }

    public List<PartReplacement> getPartReplacements() {
        return partReplacements;
    }

    public void setPartReplacements(List<PartReplacement> partReplacements) {
        this.partReplacements = partReplacements;
    }
}
