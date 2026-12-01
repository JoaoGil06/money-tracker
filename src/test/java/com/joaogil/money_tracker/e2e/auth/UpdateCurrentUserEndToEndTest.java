package com.joaogil.money_tracker.e2e.auth;

import com.joaogil.money_tracker.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class UpdateCurrentUserEndToEndTest {
    private static final Pattern TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");

    @Value("${local.server.port}") int port;
    private final HttpClient http = HttpClient.newHttpClient();

    private URI uri(String path) { return URI.create("http://localhost:" + port + path); }
    private static String uniqueEmail() { return "user-" + UUID.randomUUID() + "@example.com"; }

    private HttpResponse<String> postJson(String path, String body) throws Exception {
        return http.send(HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private void register(String name, String email) throws Exception {
        assertThat(postJson("/api/auth/register", """
                {"name":"%s","email":"%s","password":"s3cret-pass"}""".formatted(name, email)).statusCode()).isEqualTo(201);
    }

    private HttpResponse<String> login(String email) throws Exception {
        return postJson("/api/auth/login", """
                {"email":"%s","password":"s3cret-pass"}""".formatted(email));
    }

    private String loginToken(String email) throws Exception {
        var response = login(email);
        assertThat(response.statusCode()).isEqualTo(200);
        var m = TOKEN.matcher(response.body());
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    private HttpResponse<String> me(String token) throws Exception {
        return http.send(HttpRequest.newBuilder(uri("/api/me")).header("Authorization", "Bearer " + token).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> updateMe(String token, String name, String email) throws Exception {
        return http.send(HttpRequest.newBuilder(uri("/api/me"))
                        .header("Authorization", "Bearer " + token)
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString("""
                                {"name":"%s","email":"%s"}""".formatted(name, email)))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void R8_updateChangesOnlyTheUserOfTheToken() throws Exception {
        var a = uniqueEmail();
        var b = uniqueEmail();
        register("Ana", a);
        register("Bruno", b);
        var newA = uniqueEmail();

        var response = updateMe(loginToken(a), "Ana Maria", newA);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"name\":\"Ana Maria\"", "\"email\":\"" + newA + "\"");
        assertThat(me(loginToken(b)).body()).contains("\"name\":\"Bruno\"", "\"email\":\"" + b + "\"");
    }

    @Test
    void R11_updateToAnotherUsersEmailReturns409() throws Exception {
        var a = uniqueEmail();
        var b = uniqueEmail();
        register("Ana", a);
        register("Bruno", b);

        var response = updateMe(loginToken(a), "Ana", b.toUpperCase());

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(response.headers().firstValue("Content-Type"))
                .hasValueSatisfying(ct -> assertThat(ct).contains("application/problem+json"));
    }

    @Test
    void afterChangingTheEmailLoginUsesTheNewOneAndTheOldTokenStillWorks() throws Exception {
        var oldEmail = uniqueEmail();
        register("João", oldEmail);
        var token = loginToken(oldEmail);
        var newEmail = uniqueEmail();

        assertThat(updateMe(token, "João", newEmail).statusCode()).isEqualTo(200);

        assertThat(login(newEmail).statusCode()).isEqualTo(200);
        assertThat(login(oldEmail).statusCode()).isEqualTo(401);
        assertThat(me(token).body()).contains("\"email\":\"" + newEmail + "\"");   // sub = id, not email
    }
}