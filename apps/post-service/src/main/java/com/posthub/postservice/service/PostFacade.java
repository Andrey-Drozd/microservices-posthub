package com.posthub.postservice.service;

import com.posthub.postservice.model.dto.post.PostDTO;
import com.posthub.postservice.model.dto.post.PostSearchDTO;
import com.posthub.postservice.model.request.post.PostRequest;
import com.posthub.postservice.model.request.post.PostSearchRequest;
import com.posthub.postservice.model.request.post.UpdatePostRequest;
import com.posthub.postservice.model.response.IamResponse;
import com.posthub.postservice.model.response.PaginationResponse;
import com.posthub.postservice.security.SecurityUtils;
import com.posthub.postservice.security.access.PostAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PostFacade {

    private final PostService postService;
    private final PostAccess postAccess;

    public IamResponse<PostDTO> createPost(PostRequest postRequest) {
        Integer userId = SecurityUtils.getCurrentUserId();
        return postService.createPost(userId, postRequest);
    }

    public IamResponse<PostDTO> getById(Integer postId) {
        return postService.getById(postId);
    }

    public IamResponse<PostDTO> updatePost(Integer postId, UpdatePostRequest request) {
        return postService.updatePost(postId, request);
    }

    public void softDeletePost(Integer postId) {
        postService.softDeletePost(postId);
    }

    public IamResponse<PaginationResponse<PostSearchDTO>> findAllPosts(Pageable pageable) {
        return postService.findAllPosts(pageable);
    }

    public IamResponse<PaginationResponse<PostSearchDTO>> searchPosts(PostSearchRequest request, Pageable pageable) {
        return postService.searchPosts(request, pageable);
    }

    public IamResponse<PaginationResponse<PostSearchDTO>> findAllMyPosts(Pageable pageable) {
        Integer userId = SecurityUtils.getCurrentUserId();
        return postService.findAllPostsByUser(userId, pageable);
    }

    public IamResponse<PaginationResponse<PostSearchDTO>> searchMyPosts(PostSearchRequest request, Pageable pageable) {
        Integer userId = SecurityUtils.getCurrentUserId();
        return postService.searchPostsByUser(userId, request, pageable);
    }

    public boolean existsById(Integer postId) {
        return postService.existsById(postId);
    }
}
