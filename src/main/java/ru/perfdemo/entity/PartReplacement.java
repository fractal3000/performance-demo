package ru.perfdemo.entity;

import io.jmix.core.DeletePolicy;
import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.entity.annotation.OnDeleteInverse;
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
@Table(name = "PART_REPLACEMENT", indexes = {
        @Index(name = "IDX_PART_REPLACEMENT_REPAIR", columnList = "REPAIR_ID"),
        @Index(name = "IDX_PART_REPLACEMENT_REMOVED_PART", columnList = "REMOVED_PART_ID"),
        @Index(name = "IDX_PART_REPLACEMENT_INSTALLED_PART", columnList = "INSTALLED_PART_ID")
})
@Entity
public class PartReplacement {

    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @OnDeleteInverse(DeletePolicy.CASCADE)
    @NotNull
    @JoinColumn(name = "REPAIR_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Repair repair;

    @NotNull
    @JoinColumn(name = "REMOVED_PART_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Part removedPart;

    @NotNull
    @JoinColumn(name = "INSTALLED_PART_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Part installedPart;

    @NotNull
    @Column(name = "REASON", nullable = false)
    private String reason;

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

    public Repair getRepair() {
        return repair;
    }

    public void setRepair(Repair repair) {
        this.repair = repair;
    }

    public Part getRemovedPart() {
        return removedPart;
    }

    public void setRemovedPart(Part removedPart) {
        this.removedPart = removedPart;
    }

    public Part getInstalledPart() {
        return installedPart;
    }

    public void setInstalledPart(Part installedPart) {
        this.installedPart = installedPart;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
