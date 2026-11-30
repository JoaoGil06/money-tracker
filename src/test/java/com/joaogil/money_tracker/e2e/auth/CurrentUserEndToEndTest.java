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
class CurrentUserEndToEndTest {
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

    private String loginToken(String email) throws Exception {
        var response = postJson("/api/auth/login", """
                {"email":"%s","password":"s3cret-pass"}""".formatted(email));
        assertThat(response.statusCode()).isEqualTo(200);
        var m = TOKEN.matcher(response.body());
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    private HttpResponse<String> me(String token) throws Exception {
        var builder = HttpRequest.newBuilder(uri("/api/me")).GET();
        if (token != null) builder.header("Authorization", "Bearer " + token);
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void R8_meReturnsTheUserOfTheToken_neverAnotherUser() throws Exception {
        var a = uniqueEmail();
        var b = uniqueEmail();
        register("Ana", a);
        register("Bruno", b);

        var meA = me(loginToken(a));

        assertThat(meA.statusCode()).isEqualTo(200);
        assertThat(meA.body()).contains("\"email\":\"" + a + "\"").doesNotContain(b).doesNotContain("password");
    }

    @Test
    void meWithoutTokenReturns401() throws Exception {
        var response = me(null);
        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("WWW-Authenticate")).hasValueSatisfying(h -> assertThat(h).startsWith("Bearer"));
    }

    @Test
    void meWithTamperedTokenReturns401() throws Exception {
        var email = uniqueEmail();
        register("João", email);
        var parts = loginToken(email).split("\\.");
        var sig = parts[2];
        var tampered = parts[0] + "." + parts[1] + "." + (sig.charAt(0) == 'A' ? 'B' : 'A') + sig.substring(1);

        assertThat(me(tampered).statusCode()).isEqualTo(401);
    }
}