package com.post_hub.audit_service.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UtilsResponse<P extends Serializable> implements Serializable {

    private String message;

    private P payload;

    private boolean success;

    public static <T extends Serializable> UtilsResponse<T> create(String message, T payload, boolean success) {
        return new UtilsResponse<>(message, payload, success);
    }

    public static <T extends Serializable> UtilsResponse<T> createFailed(String message) {
        return new UtilsResponse<>(message, null, false);
    }

    public static <T extends Serializable> UtilsResponse<T> createFailed(String message, T payload) {
        return new UtilsResponse<>(message, payload, false);
    }

    public static <T extends Serializable> UtilsResponse<T> createSuccessful(T payload) {
        return new UtilsResponse<>(StringUtils.EMPTY, payload, true);
    }

}
