package com.joaogil.money_tracker.adapter.in.web.auth;

import com.joaogil.money_tracker.application.port.in.auth.CurrentUserResult;
import com.joaogil.money_tracker.application.port.in.auth.GetCurrentUser;
import com.joaogil.money_tracker.application.port.in.auth.UpdateCurrentUser;
import com.joaogil.money_tracker.application.port.in.auth.UpdateCurrentUserCommand;
import com.joaogil.money_tracker.config.JwtConfig;
import com.joaogil.money_tracker.config.SecurityConfig;
import com.joaogil.money_tracker.domain.exception.ConflictException;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MeController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class MeControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean GetCurrentUser getCurrentUser;
    @MockitoBean
    UpdateCurrentUser updateCurrentUser;

    private static final String UPDATE = """
        {"name":"João Gil","email":"joao.gil@example.com"}""";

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

    @Test
    void putReturns200WithTheUpdatedUser() throws Exception {
        var id = UUID.randomUUID();
        given(updateCurrentUser.update(any())).willReturn(
                new CurrentUserResult(id, "João Gil", "joao.gil@example.com", Instant.parse("2026-11-05T10:00:00Z")));

        mvc.perform(put("/api/me").with(jwt().jwt(j -> j.subject(id.toString())))
                        .contentType(MediaType.APPLICATION_JSON).content(UPDATE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("João Gil"))
                .andExpect(jsonPath("$.email").value("joao.gil@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void R8_putNeverPassesAnIdFromTheBodyToTheUseCase() throws Exception {
        given(updateCurrentUser.update(any())).willReturn(
                new CurrentUserResult(UUID.randomUUID(), "João", "joao@example.com", Instant.now()));

        mvc.perform(put("/api/me").with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"id":"%s","name":"João","email":"joao@example.com"}""".formatted(UUID.randomUUID())))
                .andExpect(status().isOk());

        then(updateCurrentUser).should().update(new UpdateCurrentUserCommand("João", "joao@example.com"));
    }

    @Test
    void R11_putWithTakenEmailReturns409ProblemDetail() throws Exception {
        given(updateCurrentUser.update(any())).willThrow(new ConflictException("email already registered"));

        mvc.perform(put("/api/me").with(jwt()).contentType(MediaType.APPLICATION_JSON).content(UPDATE))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("email already registered"));
    }

    @Test
    void putWithInvalidBodyReturns400WithErrorsMap() throws Exception {
        mvc.perform(put("/api/me").with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name":"","email":"not-an-email"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void putWithoutTokenReturns401() throws Exception {
        mvc.perform(put("/api/me").contentType(MediaType.APPLICATION_JSON).content(UPDATE))
                .andExpect(status().isUnauthorized());
    }
}