package com.posthub.postservice.repository;

import com.posthub.postservice.model.entity.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Integer>, JpaSpecificationExecutor<Post> {
    boolean existsByTitle(String title);

    Optional<Post> findByIdAndDeletedFalse(Integer id);

    boolean existsByIdAndDeletedFalseAndAuthorUserId(Integer id, Integer authorUserId);

    Page<Post> findAllByDeletedFalse(Pageable pageable);

    Page<Post> findAllByAuthorUserIdAndDeletedFalse(Integer authorUserId, Pageable pageable);
}
