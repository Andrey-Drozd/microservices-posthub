package com.posthub.contract.actionlog;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;

public enum PriorityType {
    LOW,
    MEDIUM,
    HIGH,

    @JsonEnumDefaultValue
    UNKNOWN
}
