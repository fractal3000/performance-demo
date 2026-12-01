package ru.perfdemo.entity;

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
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

/**
 * Вагон. Идентификатор назначает внешняя система учёта вагонного парка, поэтому
 * у поля id нет {@code @JmixGeneratedValue}.
 * <p>
 * Следствие: у таких сущностей Jmix {@code hashCode()} константный
 * (https://github.com/jmix-framework/jmix/issues/5571), и HashSet или HashMap из
 * тысяч вагонов вырождается в список с квадратичным временем. Массовая обработка
 * берёт проекцию через {@code DataManager.loadValues()}, а не сущности в коллекциях.
 */
@JmixEntity
@Table(name = "WAGON", indexes = {
        @Index(name = "IDX_WAGON_NUMBER", columnList = "NUMBER", unique = true),
        @Index(name = "IDX_WAGON_TYPE", columnList = "TYPE_ID"),
        @Index(name = "IDX_WAGON_OWNER", columnList = "OWNER_ID")
})
@Entity
public class Wagon {

    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @InstanceName
    @NotNull
    @Pattern(regexp = "[0-9]{8}")
    @Column(name = "NUMBER", nullable = false, length = 8)
    private String number;

    @NotNull
    @JoinColumn(name = "TYPE_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private WagonType type;

    @NotNull
    @JoinColumn(name = "OWNER_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Owner owner;

    @NotNull
    @Column(name = "BUILD_YEAR", nullable = false)
    private Integer buildYear;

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

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public WagonType getType() {
        return type;
    }

    public void setType(WagonType type) {
        this.type = type;
    }

    public Owner getOwner() {
        return owner;
    }

    public void setOwner(Owner owner) {
        this.owner = owner;
    }

    public Integer getBuildYear() {
        return buildYear;
    }

    public void setBuildYear(Integer buildYear) {
        this.buildYear = buildYear;
    }
}
