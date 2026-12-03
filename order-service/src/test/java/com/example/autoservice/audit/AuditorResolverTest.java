package com.example.autoservice.audit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;

class AuditorResolverTest {

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void usernameComesFromSecurityContext() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", "n/a", AuthorityUtils.createAuthorityList("ROLE_USER")));

        assertThat(AuditorResolver.currentUser()).isEqualTo("alice");
    }

    @Test
    void jwtPrincipalUsesPreferredUsernameClaimInsteadOfOpaqueSubject() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .subject("3f1c9a52-0000-0000-0000-000000000001")
                .claim("preferred_username", "olena")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        assertThat(AuditorResolver.currentUser()).isEqualTo("olena");
    }

    @Test
    void jwtWithoutPreferredUsernameFallsBackToAuthenticationName() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("subject-id").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        assertThat(AuditorResolver.currentUser()).isEqualTo("subject-id");
    }

    // Сценарій "користувач відсутній": немає автентифікації (Quartz, слухачі подій, фонові потоки)
    @Test
    void missingAuthenticationResolvesToSystemUser() {
        SecurityContextHolder.clearContext();

        assertThat(AuditorResolver.currentUser()).isEqualTo(AuditorResolver.SYSTEM_USER);
    }

    @Test
    void anonymousAuthenticationResolvesToSystemUser() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        assertThat(AuditorResolver.currentUser()).isEqualTo(AuditorResolver.SYSTEM_USER);
    }

    @Test
    void notAuthenticatedTokenResolvesToSystemUser() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("mallory", "pwd")); // 2-арг. конструктор: authenticated=false

        assertThat(AuditorResolver.currentUser()).isEqualTo(AuditorResolver.SYSTEM_USER);
    }

    @Test
    void veryLongNamesAreTruncatedToColumnLength() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "x".repeat(300), "n/a", AuthorityUtils.createAuthorityList("ROLE_USER")));

        assertThat(AuditorResolver.currentUser()).hasSize(100);
    }
}
