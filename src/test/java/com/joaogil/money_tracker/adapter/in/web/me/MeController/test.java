package com.joaogil.money_tracker.adapter.in.web.me;

import com.joaogil.money_tracker.adapter.in.web.auth.MeController;
import com.joaogil.money_tracker.application.port.in.auth.CurrentUserResult;
import com.joaogil.money_tracker.application.port.in.auth.GetCurrentUser;
import com.joaogil.money_tracker.config.JwtConfig;
import com.joaogil.money_tracker.config.SecurityConfig;
import com.joaogil.money_tracker.domain.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MeController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class MeControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean GetCurrentUser getCurrentUser;

    @Test
    void returns200WithTheCurrentUser() throws Exception {
        var id = UUID.randomUUID();
        given(getCurrentUser.me()).willReturn(
                new CurrentUserResult(id, "João", "joao@example.com", Instant.parse("2026-11-05T10:00:00Z")));

        mvc.perform(get("/api/me").with(jwt().jwt(j -> j.subject(id.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.email").value("joao@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void returns401WithoutToken() throws Exception {
        mvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", org.hamcrest.Matchers.startsWith("Bearer")));
    }

    @Test
    void returns404ProblemDetailWhenTheTokenUserNoLongerExists() throws Exception {
        given(getCurrentUser.me()).willThrow(new NotFoundException("user"));

        mvc.perform(get("/api/me").with(jwt()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }
}