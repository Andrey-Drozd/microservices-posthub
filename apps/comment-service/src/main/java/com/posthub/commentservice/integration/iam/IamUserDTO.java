package com.posthub.commentservice.integration.iam;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record IamUserDTO(
        Integer id,
        String username
) implements java.io.Serializable {
}
