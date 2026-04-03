package com.posthub.iamservice.security.access;

import com.posthub.iamservice.security.SecurityUtils;
import com.posthub.iamservice.service.model.IamServiceUserRole;
import org.springframework.stereotype.Component;

@Component("userAccess")
public class UserAccess {

    public boolean canReadUser(Integer userId) {
        return canAccessUser(userId);
    }

    public boolean canModifyUser(Integer userId) {
        return canAccessUser(userId);
    }

    public boolean canReadAllUsers() {
        return isAdminOrSuperAdmin();
    }

    private boolean canAccessUser(Integer userId) {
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

    private boolean isAdminOrSuperAdmin() {
        return SecurityUtils.hasAnyAuthority(IamServiceUserRole.ADMIN, IamServiceUserRole.SUPER_ADMIN);
    }
}
