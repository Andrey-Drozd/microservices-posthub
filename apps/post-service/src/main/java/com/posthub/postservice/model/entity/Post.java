package com.posthub.postservice.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "posts", schema = "v1_post_service")
@Getter
@Setter
@NoArgsConstructor
public class Post {
    public static final String ID_FIELD = "id";
    public static final String TITLE_NAME_FIELD = "title";
    public static final String CONTENT_NAME_FIELD = "content";
    public static final String LIKES_NAME_FIELD = "likes";
    public static final String DELETED_NAME_FIELD = "deleted";
    public static final String CREATED_BY_FIELD = "createdBy";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Size(max = 255)
    @Column(nullable = false, length = 255, unique = true)
    private String title;

    @Size(max = 500)
    @Column(nullable = false, length = 500)
    private String content;

    @Column(nullable = false, updatable = false)
    private LocalDateTime created = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime updated = LocalDateTime.now();

    @Column(nullable = false, columnDefinition = "integer default 0")
    private Integer likes = 0;

    @Column(nullable = false)
    private Boolean deleted = false;

    @Column(name = "author_user_id", nullable = false)
    private Integer authorUserId;

    @Size(max = 50)
    @Column(name = "created_by", length = 50)
    private String createdBy;
}
