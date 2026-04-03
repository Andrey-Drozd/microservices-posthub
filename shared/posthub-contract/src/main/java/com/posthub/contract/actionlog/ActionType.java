package com.posthub.contract.actionlog;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;

public enum ActionType {
    CREATE,
    UPDATE,
    DELETE,
    ERROR,
    ALERT,

    @JsonEnumDefaultValue
    UNKNOWN
}
