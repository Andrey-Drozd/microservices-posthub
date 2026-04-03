package com.posthub.commentservice.model.response;

import com.posthub.commentservice.model.constants.ApiMessage;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;

import java.io.Serializable;

@Getter
@Setter
public class IamResponse<P extends Serializable> implements Serializable {
    private String message;
    private P payload;
    private boolean success;

    public IamResponse() {
    }

    public IamResponse(String message, P payload, boolean success) {
        this.message = message;
        this.payload = payload;
        this.success = success;
    }

    public static <T extends Serializable> IamResponse<T> createSuccessful(T payload) {
        return new IamResponse<>(StringUtils.EMPTY, payload, true);
    }

    public static <T extends Serializable> IamResponse<T> createSuccessfulWithNewToken(T payload) {
        return new IamResponse<>(ApiMessage.TOKEN_CREATED_OR_UPDATED.getMessage(), payload, true);
    }
}
