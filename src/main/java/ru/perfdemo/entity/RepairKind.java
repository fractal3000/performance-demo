package ru.perfdemo.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum RepairKind implements EnumClass<String> {
    DEPOT("DEPOT"),
    CAPITAL("CAPITAL"),
    CURRENT("CURRENT");

    private final String id;

    RepairKind(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static RepairKind fromId(String id) {
        for (RepairKind value : RepairKind.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
