package com.example.shop.common;

import java.util.Arrays;

/**
 * Пользователь, от имени которого пришёл запрос. API Gateway проверяет JWT и передаёт
 * данные пользователя в заголовках X-User-Id / X-User-Name / X-User-Role.
 */
public record CurrentUser(int id, String username, String role) {
    public static final String HEADER_ID = "X-User-Id";
    public static final String HEADER_NAME = "X-User-Name";
    public static final String HEADER_ROLE = "X-User-Role";

    public boolean hasRole(String... roles) {
        return Arrays.asList(roles).contains(role);
    }

    public boolean isAdmin() { return "admin".equals(role); }

    public void requireRole(String... roles) {
        if (!hasRole(roles)) {
            throw ApiException.forbidden("Access denied: required role " + String.join(" or ", roles));
        }
    }
}
