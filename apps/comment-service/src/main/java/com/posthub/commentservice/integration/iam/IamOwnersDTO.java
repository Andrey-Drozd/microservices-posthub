package com.posthub.commentservice.integration.iam;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record IamOwnersDTO(
        List<IamUserDTO> owners
) implements java.io.Serializable {}
