package com.posthub.postservice.security.access;

import com.posthub.postservice.repository.PostRepository;
import com.posthub.postservice.security.SecurityUtils;
import com.posthub.postservice.service.model.IamServiceUserRole;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component("postAccess")
@RequiredArgsConstructor
public class PostAccess {

    private final PostRepository postRepository;

    public boolean canReadPost(Integer postId) {
        return SecurityUtils.isAuthenticated();
    }

    public boolean canModifyPost(Integer postId) {
        return canAccessPost(postId);
    }

    public boolean canCreatePost() {
        return SecurityUtils.isAuthenticated();
    }

    public boolean canReadAllPosts() {
        return SecurityUtils.isAuthenticated();
    }

    public boolean canReadUserPosts(Integer userId) {
        if (userId == null) {
            return false;
        }

        if (isAdminOrSuperAdmin()) {
            return true;
        }

        return SecurityUtils.getCurrentUserIdOptional()
                .map(currentUserId -> currentUserId.equals(userId))
                .orElse(false);
    }

    private boolean canAccessPost(Integer postId) {
        return isAdminOrSuperAdmin() || isOwner(postId);
    }

    private boolean isOwner(Integer postId) {

        if (postId == null) {
            return false;
        }

        return SecurityUtils.getCurrentUserIdOptional()

                .map(userId ->
                        postRepository.existsByIdAndDeletedFalseAndAuthorUserId(postId, userId)
                )
                .orElse(false);
    }

    private boolean isAdminOrSuperAdmin() {
        return SecurityUtils.hasAnyAuthority(IamServiceUserRole.ADMIN, IamServiceUserRole.SUPER_ADMIN);
    }
}
