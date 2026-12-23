package io.github.oneofwolvesbilly.accessfixture;

import io.github.oneofwolvesbilly.orca.auth.api.AuthenticatedActor;
import io.github.oneofwolvesbilly.orca.auth.api.EnableOrcaEmbeddedAuth;
import io.github.oneofwolvesbilly.orca.auth.api.OrcaProtectedCommand;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessDecision;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessGate;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessPolicy;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessRequest;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessTarget;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.EnableOrcaAccessControl;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

final class AccessHosts {
    static ConfigurableApplicationContext boot(Class<?>... sources) {
        return new SpringApplicationBuilder(sources).profiles("test").run(
                "--server.port=0", "--server.address=127.0.0.1", "--spring.datasource.url=jdbc:h2:mem:" + sources[0].getSimpleName()
                        + ";MODE=MySQL;DATABASE_TO_UPPER=false;DB_CLOSE_DELAY=-1");
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class Base {}

    @Configuration(proxyBeanMethods = false)
    @EnableOrcaEmbeddedAuth
    @Import(Base.class)
    static class Auth {}

    @Configuration(proxyBeanMethods = false)
    @Import(Base.class)
    @EnableOrcaAccessControl
    static class Access {}

    @Configuration(proxyBeanMethods = false)
    static class MemberPolicy {
        @Bean
        Recorder member() {
            return new Recorder(false);
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class GrantPolicy {
        @Bean
        Recorder grant() {
            return new Recorder(true);
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class PreferredPolicy {
        @Bean
        @Primary
        AccessPolicy preferred() {
            return request -> AccessDecision.DENY;
        }
    }

    @Configuration(proxyBeanMethods = false)
    @Import({Auth.class, Access.class, MemberPolicy.class, Command.class})
    static class HostA {}

    @Configuration(proxyBeanMethods = false)
    @Import({Auth.class, Access.class, GrantPolicy.class, Command.class})
    static class HostB {}

    enum Fault { NONE, NULL_DECISION, NULL_ACTOR, NULL_TARGET, NULL_OPERATION, CALLBACK, CALLBACK_VALIDATION }

    record Event(String step, AccessRequest request, Thread thread) {}

    static final class Recorder implements AccessPolicy {
        final List<Event> events = new CopyOnWriteArrayList<>();
        final Map<String, String> owners = Map.of("one", "north", "two", "north", "three", "south");
        final Set<String> grants = Set.of("two");
        final boolean needsGrant;
        volatile boolean member = true;
        volatile Fault fault = Fault.NONE;
        volatile RuntimeException policyFailure;

        Recorder(boolean needsGrant) {
            this.needsGrant = needsGrant;
        }

        @Override
        public AccessDecision decide(AccessRequest request) {
            events.add(new Event("policy", request, Thread.currentThread()));
            if (policyFailure != null) {
                throw policyFailure;
            }
            if (fault == Fault.NULL_DECISION) {
                return null;
            }
            AccessTarget target = request.target();
            boolean eligible = member && request.actorId().equals("member-secret")
                    && target.organizationId().equals("north")
                    && target.organizationId().equals(owners.get(target.resourceId()))
                    && target.resourceType().equals("fixture-resource")
                    && target.action().equals("fixture.execute");
            return eligible && (!needsGrant || grants.contains(target.resourceId()))
                    ? AccessDecision.ALLOW : AccessDecision.DENY;
        }
    }

    record Selectors(String organizationId, String resourceId) {
        private static final JsonMapper JSON = JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .build();

        static Selectors read(byte[] payload, HttpServletRequest request) {
            try {
                var root = JSON.readTree(payload);
                if (root != null && root.isObject() && root.size() == 2) {
                    var scope = root.path("organizationId");
                    var resource = root.path("resourceId");
                    if (scope.isString() && resource.isString()
                            && !scope.stringValue().isBlank() && !resource.stringValue().isBlank()) {
                        return new Selectors(scope.stringValue(), resource.stringValue());
                    }
                }
            } catch (JacksonException ignored) {
                // Invalid JSON and invalid selectors share the same transport failure.
            }
            throw new HttpMessageNotReadableException("Invalid access selectors", new ServletServerHttpRequest(request));
        }
    }

    @RestController
    record Command(AccessGate gate, Recorder recorder) {
        @PostMapping("/api/fixture/access-check")
        @OrcaProtectedCommand
        ResponseEntity<Void> check(AuthenticatedActor actor, @RequestBody byte[] payload, HttpServletRequest request) {
            Selectors body = Selectors.read(payload, request);
            AccessTarget target = new AccessTarget(body.organizationId(), "fixture-resource",
                    body.resourceId(), "fixture.execute");
            Fault fault = recorder.fault;
            Runnable operation = () -> {
                recorder.events.add(new Event("callback", new AccessRequest(actor.actorId(), target),
                        Thread.currentThread()));
                if (fault == Fault.CALLBACK_VALIDATION) {
                    throw new HttpMessageNotReadableException("callback-secret", new MockHttpInputMessage(new byte[0]));
                }
                if (fault == Fault.CALLBACK) {
                    throw new IllegalStateException("callback-secret");
                }
            };
            gate.execute(fault == Fault.NULL_ACTOR ? null : actor,
                    fault == Fault.NULL_TARGET ? null : target,
                    fault == Fault.NULL_OPERATION ? null : operation);
            return ResponseEntity.noContent().build();
        }
    }
}
