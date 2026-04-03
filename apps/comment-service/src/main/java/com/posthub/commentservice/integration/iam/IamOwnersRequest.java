package com.posthub.commentservice.integration.iam;

import java.io.Serializable;
import java.util.List;

public record IamOwnersRequest(
        List<Integer> ids
) implements Serializable {}
