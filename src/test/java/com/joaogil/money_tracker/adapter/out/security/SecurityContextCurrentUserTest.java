package com.joaogil.money_tracker.adapter.out.security;

import com.joaogil.money_tracker.domain.vo.UserId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityContextCurrentUserTest {
    private final SecurityContextCurrentUser currentUser = new SecurityContextCurrentUser();

    @AfterEach
    void clear() { SecurityContextHolder.clearContext(); }

    @Test
    void R8_readsTheUserIdFromTheJwtSubject() {
        var id = UUID.randomUUID();
        var jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject(id.toString()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        assertThat(currentUser.id()).isEqualTo(new UserId(id));
    }

    @Test
    void failsLoudlyWhenNobodyIsAuthenticated() {
        assertThatThrownBy(currentUser::id).isInstanceOf(IllegalStateException.class);
    }
}