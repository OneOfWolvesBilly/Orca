package io.github.oneofwolvesbilly.orca.auth.web;

import io.github.oneofwolvesbilly.orca.OrcaApplication;
import io.github.oneofwolvesbilly.orca.auth.application.AuthenticatedSessionRepository;
import io.github.oneofwolvesbilly.orca.auth.application.LoginFailureAuditRecordRepository;
import io.github.oneofwolvesbilly.orca.auth.application.LogoutSessionUseCase;
import io.github.oneofwolvesbilly.orca.auth.application.PasswordLoginUseCase;
import io.github.oneofwolvesbilly.orca.auth.domain.AuthenticatedSessionId;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atMostOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest(classes = OrcaApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class LogoutSessionWebIntegrationTest {

    private static final String ACTIVE_SESSION_ID = "active-session";
    private static final String EXPIRED_SESSION_ID = "expired-session";
    private static final String REVOKED_SESSION_ID = "revoked-session";

    // Decoding this different opaque value would select ACTIVE_SESSION_ID.
    private static final String ENCODED_ALIAS = "%61ctive-session";
    private static final String MALFORMED = "%%%bad%%%";
    private static final String UNKNOWN = "unknown-private";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @MockitoSpyBean LogoutSessionUseCase logout;
    @MockitoSpyBean AuthenticatedSessionRepository sessions;
    @MockitoSpyBean PasswordLoginUseCase login;
    @MockitoSpyBean LoginFailureAuditRecordRepository audits;

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM auth_authenticated_sessions");
        jdbcTemplate.update("DELETE FROM auth_login_credentials");
        jdbcTemplate.update("DELETE FROM auth_system_role_assignments");
        jdbcTemplate.update("DELETE FROM auth_registered_users");

        jdbcTemplate.update("INSERT INTO auth_registered_users (user_id) VALUES (?)", "user-1");
        createSession(ACTIVE_SESSION_ID, "2026-05-29 00:00:00", "2999-01-01 00:00:00", null);
        createSession(EXPIRED_SESSION_ID, "1999-01-01 00:00:00", "2000-01-01 00:00:00", null);
        createSession(REVOKED_SESSION_ID, "2026-05-29 00:00:00", "2999-01-01 00:00:00", "2026-05-29 01:00:00");
    }

    @Test
    void logout_revokes_only_the_presented_active_session_and_protected_commands_reject_it() throws Exception {
        createSession("other-active", "2026-05-29 00:00:00", "2999-01-01 00:00:00", null);
        var expected = sessionRows();
        HttpResponse<String> logoutResponse = postLogout(ACTIVE_SESSION_ID);

        assertSafeLogoutResponse(logoutResponse);
        Timestamp revokedAt = jdbcTemplate.queryForObject(
                "SELECT revoked_at FROM auth_authenticated_sessions WHERE session_id = ?",
                Timestamp.class,
                ACTIVE_SESSION_ID
        );
        assertNotNull(revokedAt);
        expected.stream().filter(row -> ACTIVE_SESSION_ID.equals(row.get("session_id")))
                .findFirst().orElseThrow().put("revoked_at", revokedAt);
        assertEquals(expected, sessionRows());
        var order = inOrder(logout, sessions);
        order.verify(logout).handle(any());
        order.verify(sessions).findBySessionId(AuthenticatedSessionId.of(ACTIVE_SESSION_ID));
        order.verify(sessions).saveRevocation(any());
        verifyNoMoreInteractions(logout, sessions);
        verifyNoInteractions(login, audits);

        HttpResponse<String> protectedCommandResponse = postProtectedCommand(ACTIVE_SESSION_ID);

        assertError(protectedCommandResponse, 401, "UNAUTHENTICATED");
        assertFalse(protectedCommandResponse.body().contains(ACTIVE_SESSION_ID));
        assertFalse(protectedCommandResponse.body().contains("revoked"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {UNKNOWN, MALFORMED, "active-session-tampered", ENCODED_ALIAS,
            EXPIRED_SESSION_ID, REVOKED_SESSION_ID})
    void inactive_logout_preserves_all_sessions(String value) throws Exception {
        var before = sessionRows();
        var response = postLogout(value);

        assertAll(
                () -> assertSafeLogoutResponse(response),
                () -> assertEquals(before, sessionRows()),
                () -> assertInactiveCalls(value)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {UNKNOWN, MALFORMED})
    void mvc_logout_treats_malformed_and_unknown_cookies_alike(
            String value, @Autowired WebApplicationContext context) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        var result = mvc.perform(post("/api/auth/logout")
                .cookie(new Cookie("ORCA_SESSION", value))
                .contentType("application/json").content("{}")).andReturn();
        var response = result.getResponse();
        var failure = result.getResolvedException();
        assertAll(
                () -> assertInactiveCalls(value),
                () -> assertEquals(204, response.getStatus(), () -> failure == null ? "MVC logout" :
                        failure.getClass().getSimpleName() + " " + Arrays.stream(failure.getStackTrace())
                                .limit(6).map(frame -> frame.getClassName() + "." + frame.getMethodName()).toList()
                                + " logout=" + mockingDetails(logout).getInvocations().size()
                                + " sessions=" + mockingDetails(sessions).getInvocations().size()
                                + " code=" + JSON.readTree(response.getContentAsByteArray()).path("code").asString()),
                () -> assertEquals(0, response.getContentAsByteArray().length),
                () -> assertTrue(response.getHeaders("Set-Cookie").isEmpty()),
                () -> assertTrue(response.getHeaders("Orca-Session-Expires-At").isEmpty())
        );
    }

    private void assertInactiveCalls(String value) {
        verifyNoInteractions(login, audits);
        verify(sessions, never()).create(any());
        verify(sessions, never()).saveRevocation(any());
        verify(sessions, never()).findAuthenticatedUserIdBySessionId(any(), any());
        if (value == null || value.isBlank() || MALFORMED.equals(value) || ENCODED_ALIAS.equals(value)) {
            verify(logout, atMostOnce()).handle(any());
            verify(sessions, atMostOnce()).findBySessionId(any());
        } else {
            verify(logout).handle(any());
            verify(sessions).findBySessionId(AuthenticatedSessionId.of(value));
        }
        verifyNoMoreInteractions(logout, sessions);
    }

    private List<Map<String, Object>> sessionRows() {
        return jdbcTemplate.queryForList("SELECT * FROM auth_authenticated_sessions ORDER BY session_id");
    }

    @Test
    void only_the_session_cookie_can_select_an_active_session() throws Exception {
        var before = sessionRows();
        var request = HttpRequest.newBuilder(URI.create(logoutUri() + "?sessionId=" + ACTIVE_SESSION_ID))
                .header("Content-Type", "application/json")
                .header("Cookie", "OTHER=" + ACTIVE_SESSION_ID)
                .header("ORCA_SESSION", ACTIVE_SESSION_ID)
                .POST(HttpRequest.BodyPublishers.ofString("{}"))
                .build();

        assertSafeLogoutResponse(client.send(request, HttpResponse.BodyHandlers.ofString()));
        assertEquals(before, sessionRows());
        assertInactiveCalls(null);
        verifyNoInteractions(sessions);
    }

    @Test
    void logout_is_not_exposed_as_get() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(logoutUri())
                .header("Cookie", "ORCA_SESSION=" + ACTIVE_SESSION_ID)
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        verifyNoInteractions(logout, sessions, login, audits);
        assertError(response, 405, "METHOD_NOT_ALLOWED");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {ACTIVE_SESSION_ID, MALFORMED})
    void non_empty_body_cannot_select_a_session(String value) throws Exception {
        assertInvalidBody(value, "{\"sessionId\":\"active-session\"}");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{", "[]", "true", "{\"unexpected\":null}"})
    void invalid_body_cannot_select_a_session(String body) throws Exception {
        assertInvalidBody(ACTIVE_SESSION_ID, body);
    }

    private void assertInvalidBody(String value, String body) throws Exception {
        var before = sessionRows();
        var response = postLogout(value, body);
        verifyNoInteractions(logout, sessions, login, audits);
        assertEquals(before, sessionRows());
        assertError(response, 400, "VALIDATION_ERROR");
    }

    private static void assertError(HttpResponse<String> response, int status, String code) {
        var error = JSON.readTree(response.body());
        assertAll(
                () -> assertEquals(status, response.statusCode()),
                () -> assertEquals(status, error.path("status").intValue()),
                () -> assertEquals(code, error.path("code").asString()),
                () -> assertEquals(3, error.size()),
                () -> assertFalse(error.path("message").asString("").isBlank()),
                () -> assertFalse(response.body().contains(ACTIVE_SESSION_ID)),
                () -> assertFalse(response.body().contains(MALFORMED)),
                () -> assertTrue(response.headers().allValues("Set-Cookie").isEmpty()),
                () -> assertTrue(response.headers().allValues("Orca-Session-Expires-At").isEmpty())
        );
    }

    private void createSession(String sessionId, String createdAt, String expiresAt, String revokedAt) {
        jdbcTemplate.update(
                """
                INSERT INTO auth_authenticated_sessions (session_id, user_id, created_at, expires_at, revoked_at)
                VALUES (?, ?, ?, ?, ?)
                """,
                sessionId,
                "user-1",
                Timestamp.valueOf(createdAt),
                Timestamp.valueOf(expiresAt),
                revokedAt == null ? null : Timestamp.valueOf(revokedAt)
        );
    }

    private HttpResponse<String> postLogout(String sessionId) throws Exception {
        return postLogout(sessionId, "{}");
    }

    private HttpResponse<String> postLogout(String sessionId, String body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(logoutUri())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (sessionId != null) {
            request.header("Cookie", "ORCA_SESSION=" + sessionId);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> postProtectedCommand(String sessionId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:%d/api/groups".formatted(port)))
                .header("Content-Type", "application/json")
                .header("Cookie", "ORCA_SESSION=" + sessionId)
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {
                          "name": "Core Team"
                        }
                        """))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI logoutUri() {
        return URI.create("http://localhost:%d/api/auth/logout".formatted(port));
    }

    private static void assertSafeLogoutResponse(HttpResponse<String> response) {
        assertAll(
                () -> assertEquals(204, response.statusCode()),
                () -> assertEquals("", response.body()),
                () -> assertTrue(response.headers().allValues("Set-Cookie").isEmpty()),
                () -> assertTrue(response.headers().allValues("Orca-Session-Expires-At").isEmpty())
        );
    }
}
