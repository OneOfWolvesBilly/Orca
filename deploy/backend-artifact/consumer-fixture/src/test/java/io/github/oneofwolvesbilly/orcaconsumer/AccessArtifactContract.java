package io.github.oneofwolvesbilly.orcaconsumer;

import io.github.oneofwolvesbilly.orca.auth.api.AuthenticatedActor;
import io.github.oneofwolvesbilly.orca.auth.api.EnableOrcaEmbeddedAuth;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessDecision;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessGate;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessPolicy;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessRequest;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessTarget;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.EnableOrcaAccessControl;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class AccessArtifactContract {
    static final String PATH = "/api/fixture/access-check";
    static final String SESSION = "ORCA_SESSION=artifact-secret";
    static final String VALID = selectors("east", "file");
    static final String MEMBER = "artifact-member";
    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();
    ConfigurableApplicationContext host;
    Probe probe;
    AccessGate gate;
    private boolean seeded;

    @TestConfiguration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class Base {}

    @TestConfiguration(proxyBeanMethods = false)
    @EnableOrcaEmbeddedAuth
    static class Auth {}

    @TestConfiguration(proxyBeanMethods = false)
    @EnableOrcaAccessControl
    static class OptIn {}

    @TestConfiguration(proxyBeanMethods = false)
    static class Membership {
        @Bean Probe membership() { return new Probe(false); }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Grant {
        @Bean Probe grant() { return new Probe(true); }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class PrimaryPolicy {
        @Bean @Primary AccessPolicy preferred() { return ignored -> AccessDecision.ALLOW; }
    }

    enum Fault { NONE, ACTOR, TARGET, OPERATION, NULL_RESULT, THROW, CALLBACK, CALLBACK_VALIDATION }
    record Call(String phase, AccessRequest request, Thread thread) {}

    // A fresh policy and effect log per context.
    static final class Probe implements AccessPolicy {
        final List<Call> calls = new CopyOnWriteArrayList<>();
        final Map<String, String> resources = Map.of("file", "east", "granted", "east", "foreign", "west");
        final Set<String> grants = Set.of("granted");
        final boolean requiresGrant;
        volatile boolean eligible = true;
        volatile Fault fault = Fault.NONE;
        volatile RuntimeException failure;

        Probe(boolean requiresGrant) { this.requiresGrant = requiresGrant; }

        public AccessDecision decide(AccessRequest request) {
            calls.add(new Call("policy", request, Thread.currentThread()));
            if (fault == Fault.NULL_RESULT) return null;
            if (fault == Fault.THROW) throw failure;
            var key = request.target();
            boolean allowed = eligible && MEMBER.equals(request.actorId()) && "east".equals(key.organizationId())
                    && key.organizationId().equals(resources.get(key.resourceId()))
                    && "fixture-resource".equals(key.resourceType()) && "fixture.execute".equals(key.action())
                    && (!requiresGrant || grants.contains(key.resourceId()));
            return allowed ? AccessDecision.ALLOW : AccessDecision.DENY;
        }

        void record(AccessRequest actual) {
            calls.add(new Call("callback", actual, Thread.currentThread()));
            if (fault == Fault.CALLBACK_VALIDATION) {
                throw new HttpMessageNotReadableException("callback-secret", new MockHttpInputMessage(new byte[0]));
            }
            if (fault == Fault.CALLBACK) throw new IllegalStateException("callback-secret");
        }
    }

    static ConfigurableApplicationContext boot(Class<?>... sources) {
        return new SpringApplicationBuilder(Base.class).sources(sources).profiles("test")
                .run("--server.address=127.0.0.1", "--server.port=0");
    }

    Class<?> rule() { return Membership.class; }

    @BeforeAll
    void startHost() {
        host = boot(Auth.class, OptIn.class, rule(), ArtifactAccessCommand.class);
        probe = host.getBean(Probe.class);
        gate = host.getBean(AccessGate.class);
        var db = host.getBean(JdbcTemplate.class);
        db.update("INSERT INTO auth_registered_users (user_id) VALUES ('artifact-member'), ('artifact-other')");
        seeded = true;
        db.update("""
                INSERT INTO auth_authenticated_sessions (session_id,user_id,created_at,expires_at,revoked_at) VALUES
                ('artifact-secret','artifact-member','2000-01-01','2099-01-01',NULL),
                ('other-secret','artifact-other','2000-01-01','2099-01-01',NULL),
                ('expired-secret','artifact-member','2000-01-01','2001-01-01',NULL),
                ('revoked-secret','artifact-member','2000-01-01','2099-01-01','2001-01-01')
                """);
    }

    private void removeSyntheticUsers(JdbcTemplate db) {
        db.update("DELETE FROM auth_authenticated_sessions WHERE user_id IN ('artifact-member','artifact-other')");
        db.update("DELETE FROM auth_registered_users WHERE user_id IN ('artifact-member','artifact-other')");
    }

    @AfterAll
    void closeHost() {
        if (host != null) {
            try (var context = host) {
                if (seeded) removeSyntheticUsers(context.getBean(JdbcTemplate.class));
            }
        }
    }

    @BeforeEach
    void reset() {
        probe.calls.clear();
        probe.eligible = true;
        probe.fault = Fault.NONE;
        probe.failure = null;
    }

    static String selectors(String organization, String resource) {
        return "{\"organizationId\":\"" + organization + "\",\"resourceId\":\"" + resource + "\"}";
    }

    static AccessRequest expected(String actor, String scope, String id) {
        return new AccessRequest(actor, new AccessTarget(scope, "fixture-resource", id, "fixture.execute"));
    }

    HttpResponse<String> post(String path, String body, String cookie) throws Exception {
        var port = host.getEnvironment().getRequiredProperty("local.server.port");
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", "application/json").header("X-User-Id", MEMBER)
                .header("X-Action", "read").POST(body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (cookie != null) request.header("Cookie", cookie);
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    void check(String path, String body, String cookie, int status, AccessRequest checked, boolean executed)
            throws Exception {
        int start = probe.calls.size();
        var response = post(path, body, cookie);
        assertAll(() -> assertEquals(status, response.statusCode()), () -> {
            var actual = probe.calls.subList(start, probe.calls.size());
            if (checked == null) {
                assertThat(actual).isEmpty();
                return;
            }
            assertEquals(executed ? 2 : 1, actual.size());
            var thread = actual.getFirst().thread();
            assertEquals(new Call("policy", checked, thread), actual.getFirst());
            if (executed) assertEquals(new Call("callback", checked, thread), actual.getLast());
        });
        if (status == 204) {
            assertEquals("", response.body());
            return;
        }
        var result = json.readTree(response.body());
        assertThat(result.propertyNames()).containsExactlyInAnyOrder("status", "code", "message");
        assertEquals(json.valueToTree(status), result.get("status"));
        assertEquals(Map.of(400, "VALIDATION_ERROR", 401, "UNAUTHENTICATED",
                403, "FORBIDDEN", 500, "INTERNAL_ERROR").get(status), result.get("code").stringValue());
        assertThat(result.get("message").stringValue()).isNotBlank().doesNotContainIgnoringCase(
                "secret", "artifact-", "exception", "stack", "policy", "resource", "east", "ORCA_SESSION");
    }

    @Test
    void associationAndActorCannotBeForged() throws Exception {
        for (String[] pair : List.of(new String[]{"east","foreign"}, new String[]{"west","foreign"},
                new String[]{"absent","file"}, new String[]{"east","absent"}, new String[]{"east"," file "})) {
            check(PATH, selectors(pair[0], pair[1]), SESSION, 403, expected(MEMBER, pair[0], pair[1]), false);
        }
        check(PATH + "?actorId=artifact-member&action=read", selectors("east","granted"),
                "ORCA_SESSION=other-secret", 403, expected("artifact-other","east","granted"), false);
    }

    @Test
    void unsupportedActionNeverRuns() {
        var target = new AccessTarget("east", "fixture-resource", "granted", "read");
        var actor = new AuthenticatedActor(MEMBER);
        var request = new AccessRequest(MEMBER, target);
        assertThrows(RuntimeException.class, () -> gate.execute(actor, target, () -> probe.record(request)));
        assertThat(probe.calls).containsExactly(new Call("policy", request, Thread.currentThread()));
    }
}

class AccessHostATest extends AccessArtifactContract {
    @Test
    void memberAllowedUntilEligibilityChanges() throws Exception {
        var tuple = expected(MEMBER, "east", "file");
        check(PATH, VALID, SESSION, 204, tuple, true);
        check(PATH + "?actorId=other&action=read&resourceType=item&resourceId=foreign", VALID, SESSION, 204, tuple, true);
        probe.eligible = false;
        check(PATH, VALID, SESSION, 403, tuple, false);
        assertThat(probe.calls).extracting(Call::phase).containsExactly("policy","callback","policy","callback","policy");
    }
}

class AccessHostBTest extends AccessArtifactContract {
    @Override Class<?> rule() { return Grant.class; }

    @Test
    void sameMemberNeedsExplicitGrant() throws Exception {
        check(PATH, VALID, SESSION, 403, expected(MEMBER,"east","file"), false);
        check(PATH, selectors("east","granted"), SESSION, 204, expected(MEMBER,"east","granted"), true);
    }
}

class AccessFailureMatrixTest extends AccessArtifactContract {
    @Test
    void startupRejectsMissingOrAmbiguousBindings() {
        try (var authOnly = boot(Auth.class)) {
            assertTrue(authOnly.getBeansOfType(AccessGate.class).isEmpty());
            assertTrue(authOnly.getBeansOfType(AccessPolicy.class).isEmpty());
        }
        for (var config : List.of(new Class<?>[]{OptIn.class, Membership.class},
                new Class<?>[]{Auth.class, OptIn.class},
                new Class<?>[]{Auth.class, OptIn.class, Membership.class, Grant.class},
                new Class<?>[]{Auth.class, OptIn.class, Membership.class, PrimaryPolicy.class})) {
            var thrown = assertThrows(RuntimeException.class, () -> {
                try (var ignored = boot(config)) { fail("Invalid configuration started"); }
            });
            Throwable root = thrown;
            while (root.getCause() != null) root = root.getCause();
            assertThat(root.getMessage()).containsPattern("(?i)access|embedded.?auth|policy|policies");
        }
    }

    @Test
    void sessionMustPrecedeValidation() throws Exception {
        for (String cookie : java.util.Arrays.asList(null, "ORCA_SESSION=", "ORCA_SESSION=%%%bad%%%",
                "ORCA_SESSION=missing-secret", "ORCA_SESSION=expired-secret", "ORCA_SESSION=revoked-secret",
                SESSION + "; ORCA_SESSION=other-secret", SESSION + "; " + SESSION)) {
            for (String body : List.of(VALID, "{")) check(PATH, body, cookie, 401, null, false);
        }
    }

    @Test
    void exactBodyAndNoSelectorInjection() throws Exception {
        var bodies = new java.util.ArrayList<>(java.util.Arrays.asList(null, "", " ", "{", "null", "[]", "{}",
                "false", "2", "\"scope\"", VALID + "{}", "{\"resourceId\":\"file\"}", "{\"organizationId\":\"east\"}"));
        bodies.add(VALID.replace("{", "{\"organizationId\":\"east\","));
        bodies.add(VALID.replace("{", "{\"resourceId\":\"file\","));
        for (String field : List.of("organizationId","resourceId","other","actorId","resourceType","action")) {
            bodies.add(VALID.replace("{", "{\"" + field + "\":\"injected-secret\","));
        }
        for (String value : List.of("null","true","4","{}","[]","\"\"","\"  \"")) {
            bodies.add(VALID.replace("\"east\"", value));
            bodies.add(VALID.replace("\"file\"", value));
        }
        for (String body : bodies) check(PATH, body, SESSION, 400, null, false);
        assertThat(post(PATH + "/other/read", VALID, SESSION).statusCode()).isBetween(400, 499);
        assertThat(probe.calls).isEmpty();
    }

    @Test
    void nullGateArgumentsStopBeforePolicy() throws Exception {
        for (var fault : List.of(Fault.ACTOR, Fault.TARGET, Fault.OPERATION)) {
            probe.fault = fault;
            check(PATH, VALID, SESSION, 500, null, false);
        }
    }

    @Test
    void policyCannotChooseErrorOrRetry() throws Exception {
        var request = expected(MEMBER,"east","file");
        probe.fault = Fault.NULL_RESULT;
        check(PATH, VALID, SESSION, 500, request, false);
        probe.fault = Fault.THROW;
        for (var failure : List.of(new IllegalArgumentException("policy-secret"),
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "user-secret"),
                new ResponseStatusException(HttpStatus.FORBIDDEN, "grant-secret"),
                new HttpMessageNotReadableException("selector-secret", new MockHttpInputMessage(new byte[0])))) {
            probe.failure = failure;
            check(PATH, VALID, SESSION, 500, request, false);
        }
    }

    @Test
    void gateRejectsNullArgumentsWithoutEffects() {
        var actor = new AuthenticatedActor(MEMBER);
        var request = expected(MEMBER, "east", "file");
        Runnable callback = () -> probe.record(request);
        assertThrows(NullPointerException.class, () -> gate.execute(null, request.target(), callback));
        assertThrows(NullPointerException.class, () -> gate.execute(actor, null, callback));
        assertThrows(NullPointerException.class, () -> gate.execute(actor, request.target(), null));
        assertTrue(probe.calls.isEmpty());
    }

    @Test
    void existingCallbackClassificationSurvives() throws Exception {
        probe.fault = Fault.CALLBACK_VALIDATION;
        check(PATH, VALID, SESSION, 400, expected(MEMBER,"east","file"), true);
    }

    @Test
    void callbackFailureRunsExactlyOnce() throws Exception {
        probe.fault = Fault.CALLBACK;
        check(PATH, VALID, SESSION, 500, expected(MEMBER,"east","file"), true);
    }
}
