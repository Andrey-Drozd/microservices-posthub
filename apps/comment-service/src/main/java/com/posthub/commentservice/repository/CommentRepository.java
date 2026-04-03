package com.posthub.commentservice.repository;

import com.posthub.commentservice.model.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment, Integer> {

    Optional<Comment> findByIdAndDeletedFalse(Integer id);

    List<Comment> findAllByPostIdAndDeletedFalse(Integer postId);

    boolean existsByIdAndDeletedFalseAndAuthorUserId(Integer id, Integer authorUserId);
}
