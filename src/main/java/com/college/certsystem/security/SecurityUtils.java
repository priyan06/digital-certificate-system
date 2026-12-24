package com.college.certsystem.security;

import com.college.certsystem.exception.ForbiddenActionException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static AuthUserPrincipal getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthUserPrincipal principal) {
            return principal;
        }
        throw new ForbiddenActionException("Authentication required");
    }

    public static Long requireStudentId() {
        AuthUserPrincipal user = getCurrentUser();
        if (user.getStudentId() == null) {
            throw new ForbiddenActionException("Student access required");
        }
        return user.getStudentId();
    }
}
