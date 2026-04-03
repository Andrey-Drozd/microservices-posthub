package com.posthub.commentservice.security.access;

import com.posthub.commentservice.repository.CommentRepository;
import com.posthub.commentservice.security.SecurityUtils;
import com.posthub.commentservice.service.model.IamServiceUserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component("commentAccess")
@RequiredArgsConstructor
public class CommentAccess {

    private final CommentRepository commentRepository;

    public boolean canReadComment(Integer commentId) {
        return canAccessComment(commentId);
    }

    public boolean canModifyComment(Integer commentId) {
        return canAccessComment(commentId);
    }

    public boolean canCreateComment() {
        return SecurityUtils.isAuthenticated();
    }

    public boolean canReadComments() {
        return SecurityUtils.isAuthenticated();
    }

    private boolean canAccessComment(Integer commentId) {
        return isAdminOrSuperAdmin() || isOwner(commentId);
    }

    private boolean isOwner(Integer commentId) {
        if (commentId == null) {
            return false;
        }

        return SecurityUtils.getCurrentUserIdOptional()
                .map(userId -> commentRepository.existsByIdAndDeletedFalseAndAuthorUserId(commentId, userId))
                .orElse(false);
    }

    private boolean isAdminOrSuperAdmin() {
        return SecurityUtils.hasAnyAuthority(IamServiceUserRole.ADMIN, IamServiceUserRole.SUPER_ADMIN);
    }
}
