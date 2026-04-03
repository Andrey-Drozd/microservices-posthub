package com.posthub.postservice.model.request.post;

import com.posthub.postservice.model.enums.PostSortField;
import lombok.Data;

import java.io.Serializable;

@Data
public class PostSearchRequest implements Serializable {
    private String title;
    private String content;
    private Integer likes;
    private Boolean deleted;
    private String keyword;
    private PostSortField sortField;
    private String createdBy;
}
