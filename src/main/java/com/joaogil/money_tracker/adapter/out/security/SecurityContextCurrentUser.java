package com.joaogil.money_tracker.adapter.out.security;

import com.joaogil.money_tracker.application.port.out.auth.CurrentUser;
import com.joaogil.money_tracker.domain.vo.UserId;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** R8: the user id comes only from the validated JWT's `sub` claim. */
@Component
public class SecurityContextCurrentUser implements CurrentUser {
    @Override
    public UserId id() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) {
            return new UserId(UUID.fromString(jwt.getToken().getSubject()));
        }
        throw new IllegalStateException("no authenticated user in the security context");
    }
}