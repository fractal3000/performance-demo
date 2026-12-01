package ru.perfdemo.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.jspecify.annotations.Nullable;

public enum PartCondition implements EnumClass<String> {
    SERVICEABLE("SERVICEABLE"),
    NEEDS_REPAIR("NEEDS_REPAIR"),
    SCRAPPED("SCRAPPED");

    private final String id;

    PartCondition(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static PartCondition fromId(String id) {
        for (PartCondition value : PartCondition.values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
