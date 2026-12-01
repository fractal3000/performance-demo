package ru.perfdemo.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum RepairStatus implements EnumClass<String> {
    OPEN("OPEN"),
    CLOSED("CLOSED");

    private final String id;

    RepairStatus(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static RepairStatus fromId(String id) {
        for (RepairStatus value : RepairStatus.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
