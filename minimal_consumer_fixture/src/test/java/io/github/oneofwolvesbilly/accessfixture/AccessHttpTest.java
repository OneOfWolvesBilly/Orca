package io.github.oneofwolvesbilly.accessfixture;

import io.github.oneofwolvesbilly.orca.auth.api.AuthenticatedActor;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessGate;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessRequest;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessTarget;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.stream.Stream;

import static io.github.oneofwolvesbilly.accessfixture.AccessHosts.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AccessHttpTest {
    private static final String PATH = "/api/fixture/access-check";
    private static final String COOKIE = "ORCA_SESSION=active-secret";
    private static final String VALID = body("north", "one");
    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();
    private ConfigurableApplicationContext a;
    private ConfigurableApplicationContext b;
    private Recorder policy;

    @BeforeAll
    void start() {
        a = boot(HostA.class);
        b = boot(HostB.class);
        for (var host : List.of(a, b)) {
            var db = host.getBean(JdbcTemplate.class);
            db.update("INSERT INTO auth_registered_users (user_id) VALUES ('member-secret'), ('outsider')");
            db.update("""
                    INSERT INTO auth_authenticated_sessions
                        (session_id, user_id, created_at, expires_at, revoked_at) VALUES
                    ('active-secret','member-secret','1999-01-01','2999-01-01',NULL),
                    ('other-secret','outsider','1999-01-01','2999-01-01',NULL),
                    ('expired-secret','member-secret','1999-01-01','2000-01-01',NULL),
                    ('revoked-secret','member-secret','1999-01-01','2999-01-01','2001-01-01')
                    """);
        }
        policy = a.getBean(Recorder.class);
        assertThat(policy).isNotSameAs(b.getBean(Recorder.class));
    }

    @AfterAll
    void stop() {
        if (b != null) {
            b.close();
        }
        if (a != null) {
            a.close();
        }
    }

    @BeforeEach
    void reset() {
        policy.fault = Fault.NONE;
        policy.policyFailure = null;
        policy.member = true;
        policy.events.clear();
        b.getBean(Recorder.class).events.clear();
    }

    @Test
    void independentHostsRequireMembershipOrAdditionalGrant() throws Exception {
        success(post(a, VALID));
        allowed(policy, "one");
        Recorder stricter = b.getBean(Recorder.class);
        assertThat(stricter.events).isEmpty();
        error(post(b, VALID), 403);
        denied(stricter, "member-secret", "north", "one");
        allowed(policy, "one");
        stricter.events.clear();
        success(post(b, body("north", "two")));
        allowed(stricter, "two");
    }

    @Test
    void sameRequestReevaluatesAfterMembershipLoss() throws Exception {
        success(post(a, VALID));
        allowed(policy, "one");
        policy.member = false;
        error(post(a, VALID), 403);
        assertThat(policy.events).extracting(Event::step).containsExactly("policy", "callback", "policy");
        assertThat(policy.events.getLast().request()).isEqualTo(policy.events.getFirst().request());
    }

    @ParameterizedTest
    @ValueSource(strings = {"north/three", "south/three", "unknown/one", "north/unknown", "north/ one "})
    void rejectsMismatchedIneligibleOrUnknownTarget(String pair) throws Exception {
        String[] ids = pair.split("/");
        for (var host : List.of(a, b)) {
            error(post(host, body(ids[0], ids[1])), 403);
            denied(host.getBean(Recorder.class), "member-secret", ids[0], ids[1]);
        }
    }

    @Test
    void queryAndHeadersCannotReplaceActorOrTarget() throws Exception {
        String path = PATH + "?actorId=member-secret&action=read&resourceType=other&resourceId=two&organizationId=south";
        error(send(a, path, VALID, "ORCA_SESSION=other-secret"), 403);
        denied(policy, "outsider", "north", "one");
        policy.events.clear();
        success(send(a, PATH + "?actorId=outsider&action=read", VALID, COOKIE));
        allowed(policy, "one");
    }

    @Test
    void pathCannotSupplyAnActorOrAction() throws Exception {
        var response = send(a, PATH + "/outsider/read", VALID, COOKIE);
        assertThat(response.statusCode()).isBetween(400, 499);
        assertThat(policy.events).isEmpty();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"ORCA_SESSION=", "ORCA_SESSION=%%%bad%%%", "ORCA_SESSION=unknown-secret",
            "ORCA_SESSION=expired-secret", "ORCA_SESSION=revoked-secret",
            COOKIE + "; ORCA_SESSION=other-secret", COOKIE + "; " + COOKIE})
    void authenticationPrecedesBindingAndPolicy(String cookie) throws Exception {
        for (String payload : List.of(VALID, "{")) {
            error(send(a, PATH + "?actorId=member-secret&action=read", payload, cookie), 401);
            assertThat(policy.events).isEmpty();
        }
    }

    static Stream<String> invalidBodies() {
        var roots = Stream.of("", " ", "null", "[]", "true", "42", "\"text\"", "{", "{}", VALID + "{}",
                VALID.replace("{", "{\"resourceId\":\"one\","), VALID.replace("{", "{\"organizationId\":\"north\","),
                "{\"resourceId\":\"one\"}", "{\"organizationId\":\"north\"}");
        var extras = Stream.of("organizationId", "resourceId", "unknown", "actorId", "action", "resourceType")
                .map(key -> VALID.substring(0, VALID.length() - 1) + ",\"" + key + "\":\"attacker-secret\"}");
        var values = Stream.of("null", "\"\"", "\"  \"", "1", "true", "[]", "{}")
                .flatMap(value -> Stream.of(VALID.replace("\"north\"", value), VALID.replace("\"one\"", value)));
        return Stream.concat(Stream.concat(roots, extras), values);
    }

    @ParameterizedTest
    @NullSource
    @MethodSource("invalidBodies")
    void invalidSelectorsNeverInvokePolicyOrCallback(String payload) throws Exception {
        error(post(a, payload), 400);
        assertThat(policy.events).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(value = Fault.class, names = {"NULL_ACTOR", "NULL_TARGET", "NULL_OPERATION"})
    void programmingErrorsAreInternal(Fault fault) throws Exception {
        policy.fault = fault;
        error(post(a, VALID), 500);
        assertThat(policy.events).isEmpty();
    }

    static Stream<RuntimeException> failures() {
        return Stream.of(new IllegalStateException("policy-secret"),
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "session-secret"),
                new ResponseStatusException(HttpStatus.FORBIDDEN, "membership-secret"),
                new HttpMessageNotReadableException("validation-secret", new MockHttpInputMessage(new byte[0])));
    }

    @ParameterizedTest
    @NullSource
    @MethodSource("failures")
    void policyFaultCannotSelectResponseOrRetry(RuntimeException failure) throws Exception {
        if (failure == null) {
            policy.fault = Fault.NULL_DECISION;
        }
        policy.policyFailure = failure;
        error(post(a, VALID), 500);
        denied(policy, "member-secret", "north", "one");
    }

    @Test
    void callbackFailureIsInternalAndNeverRetried() throws Exception {
        policy.fault = Fault.CALLBACK;
        error(post(a, VALID), 500);
        allowed(policy, "one");
    }

    @Test
    void mappedCallbackFailureKeepsExistingClassification() throws Exception {
        policy.fault = Fault.CALLBACK_VALIDATION;
        error(post(a, VALID), 400);
        allowed(policy, "one");
    }

    @Test
    void unsupportedActionIsDeniedAtTheGate() {
        var target = new AccessTarget("north", "fixture-resource", "one", "read");
        var actor = new AuthenticatedActor("member-secret");
        var request = new AccessRequest(actor.actorId(), target);
        var gate = a.getBean(AccessGate.class);
        assertThrows(RuntimeException.class, () -> gate.execute(actor, target,
                () -> policy.events.add(new Event("callback", request, Thread.currentThread()))));
        assertThat(policy.events).containsExactly(new Event("policy", request, Thread.currentThread()));
    }

    private static String body(String scope, String id) {
        return "{\"organizationId\":\"" + scope + "\",\"resourceId\":\"" + id + "\"}";
    }

    private HttpResponse<String> post(ConfigurableApplicationContext host, String payload) throws Exception {
        return send(host, PATH, payload, COOKIE);
    }

    private HttpResponse<String> send(ConfigurableApplicationContext host, String path, String payload,
                                      String cookie) throws Exception {
        String port = host.getEnvironment().getRequiredProperty("local.server.port");
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", "application/json")
                .header("X-User-Id", "member-secret").header("X-Action", "read")
                .POST(payload == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(payload));
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void allowed(Recorder recorder, String resource) {
        var request = new AccessRequest("member-secret",
                new AccessTarget("north", "fixture-resource", resource, "fixture.execute"));
        assertThat(recorder.events).hasSize(2);
        Thread thread = recorder.events.getFirst().thread();
        assertThat(recorder.events).containsExactly(new Event("policy", request, thread),
                new Event("callback", request, thread));
    }

    private static void denied(Recorder recorder, String actor, String scope, String resource) {
        var request = new AccessRequest(actor, new AccessTarget(scope, "fixture-resource", resource, "fixture.execute"));
        assertThat(recorder.events).hasSize(1);
        assertThat(recorder.events.getFirst().step()).isEqualTo("policy");
        assertThat(recorder.events.getFirst().request()).isEqualTo(request);
    }

    private static void success(HttpResponse<String> response) {
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(response.body()).isEmpty();
    }

    private void error(HttpResponse<String> response, int status) {
        assertThat(response.statusCode()).isEqualTo(status);
        String code = switch (status) {
            case 400 -> "VALIDATION_ERROR";
            case 401 -> "UNAUTHENTICATED";
            case 403 -> "FORBIDDEN";
            case 500 -> "INTERNAL_ERROR";
            default -> throw new AssertionError(status);
        };
        assertThat(response.headers().firstValue("Content-Type").orElse("")).startsWith("application/json");
        var result = json.readTree(response.body());
        assertThat(result.propertyNames()).containsExactlyInAnyOrder("status", "code", "message");
        assertThat(result.get("status")).isEqualTo(json.valueToTree(status));
        assertThat(result.get("code").stringValue()).isEqualTo(code);
        assertThat(result.get("message").stringValue()).isNotBlank()
                .doesNotContainIgnoringCase("secret", "exception", "stack", "java.", "north", "outsider",
                        "membership", "policy", "fixture.", "resource", "ORCA_SESSION", "%%%bad%%%");
    }
}
