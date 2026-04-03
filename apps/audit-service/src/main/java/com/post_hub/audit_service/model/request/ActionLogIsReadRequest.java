package com.post_hub.audit_service.model.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class ActionLogIsReadRequest implements Serializable {

    @NotNull(message = "userId must not be null")
    private Integer userId;

    @NotEmpty(message = "ids must not be empty")
    private List<Integer> ids;
}
