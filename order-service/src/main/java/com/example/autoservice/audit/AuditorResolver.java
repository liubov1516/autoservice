package com.example.autoservice.audit;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

// Лаба №11: єдине місце, де визначається "хто зараз діє". Користувач беремо із SecurityContext:
//  * REST (JWT)            -> claim preferred_username (а якщо його немає - ім'я з Authentication);
//  * UI (OIDC-логін)       -> ім'я користувача з Authentication;
//  * імпорт (Spring Batch) -> власний identity, який ставить ImportIdentityJobListener;
//  * ВІДСУТНІЙ користувач (Quartz, слухачі подій, будь-який фоновий потік без контексту, анонім)
//    -> службовий користувач "system". Так audit-поля й ревізії ніколи не лишаються порожніми,
//    і в історії видно, що зміну зробила система, а не людина.
public final class AuditorResolver {

    public static final String SYSTEM_USER = "system";
    private static final int MAX_LENGTH = 100;   // довжина колонок created_by / updated_by / username

    private AuditorResolver() {
    }

    public static String currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || authentication instanceof AnonymousAuthenticationToken) {
            return SYSTEM_USER;
        }

        if (!authentication.isAuthenticated()
                && !(authentication instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken)) {
            return SYSTEM_USER;
        }

        String name = null;

        if (authentication.getPrincipal() instanceof Jwt jwt) {
            name = jwt.getClaimAsString("preferred_username");
        }

        if (name == null || name.isBlank()) {
            name = authentication.getName();
        }

        if (name == null || name.isBlank()) {
            return SYSTEM_USER;
        }

        return name.length() > MAX_LENGTH
                ? name.substring(0, MAX_LENGTH)
                : name;
    }
}
