package com.post_hub.audit_service.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@Builder
public class PaginationResponse<T> implements Serializable {

    private List<T> content;

    private Pagination pagination;

    public PaginationResponse() {
    }

    public PaginationResponse(List<T> content, Pagination pagination) {
        this.content = content;
        this.pagination = pagination;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Pagination implements Serializable {
        private long total;
        private int limit;
        private int page;
        private int pages;
    }
}
