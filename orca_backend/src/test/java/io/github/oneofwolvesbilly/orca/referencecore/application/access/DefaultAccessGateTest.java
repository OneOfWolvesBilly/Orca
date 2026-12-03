package io.github.oneofwolvesbilly.orca.referencecore.application.access;

import io.github.oneofwolvesbilly.orca.auth.api.AuthenticatedActor;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessDecision;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessPolicy;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessRequest;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessTarget;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Pure gate behavior from AC1/AC2/AC5/AC6/AC7; HTTP and wiring are later layers. */
class DefaultAccessGateTest {
    private static final AuthenticatedActor ACTOR = AuthenticatedActor.of("member-a");
    private static final AccessTarget TARGET =
            new AccessTarget("scope-a", "fixture-resource", "resource-a", "fixture.execute");

    @Test
    void evaluates_exact_actor_and_target_before_running_once_on_the_same_thread() {
        var events = new ArrayList<String>();
        var requests = new ArrayList<AccessRequest>();
        Thread caller = Thread.currentThread();
        var gate = new DefaultAccessGate(request -> {
            requests.add(request);
            events.add("policy");
            assertSame(caller, Thread.currentThread());
            return AccessDecision.ALLOW;
        });

        gate.execute(ACTOR, TARGET, () -> {
            assertSame(caller, Thread.currentThread());
            events.add("operation");
        });

        assertEquals(List.of(new AccessRequest("member-a", TARGET)), requests);
        assertEquals(List.of("policy", "operation"), events);
    }

    @Test
    void deny_calls_policy_once_and_never_executes_operation() {
        var policyCalls = new AtomicInteger();
        var operationCalls = new AtomicInteger();
        var gate = new DefaultAccessGate(request -> {
            policyCalls.incrementAndGet();
            return AccessDecision.DENY;
        });

        assertThrows(AccessDeniedFailure.class,
                () -> gate.execute(ACTOR, TARGET, operationCalls::incrementAndGet));
        assertEquals(1, policyCalls.get());
        assertEquals(0, operationCalls.get());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void null_gate_arguments_fail_before_policy_or_operation(int missing) {
        var policyCalls = new AtomicInteger();
        var operationCalls = new AtomicInteger();
        var gate = new DefaultAccessGate(request -> {
            policyCalls.incrementAndGet();
            return AccessDecision.ALLOW;
        });

        assertThrows(NullPointerException.class, () -> gate.execute(
                missing == 0 ? null : ACTOR,
                missing == 1 ? null : TARGET,
                missing == 2 ? null : operationCalls::incrementAndGet));
        assertEquals(0, policyCalls.get());
        assertEquals(0, operationCalls.get());
    }

    @Test
    void null_decision_is_evaluation_failure_not_allow_or_deny() {
        var policyCalls = new AtomicInteger();
        var operationCalls = new AtomicInteger();
        var gate = new DefaultAccessGate(request -> {
            policyCalls.incrementAndGet();
            return null;
        });

        assertThrows(AccessEvaluationFailure.class,
                () -> gate.execute(ACTOR, TARGET, operationCalls::incrementAndGet));
        assertEquals(1, policyCalls.get());
        assertEquals(0, operationCalls.get());
    }

    @Test
    void policy_runtime_failures_are_normalized_without_retry_or_execution() {
        for (RuntimeException failure : List.of(
                new IllegalArgumentException("synthetic validation detail"),
                new NullPointerException("synthetic null detail"),
                new IllegalStateException("synthetic provider detail"))) {
            var policyCalls = new AtomicInteger();
            var operationCalls = new AtomicInteger();
            var gate = new DefaultAccessGate(request -> {
                policyCalls.incrementAndGet();
                throw failure;
            });

            assertThrows(AccessEvaluationFailure.class,
                    () -> gate.execute(ACTOR, TARGET, operationCalls::incrementAndGet));
            assertEquals(1, policyCalls.get());
            assertEquals(0, operationCalls.get());
        }
    }

    @Test
    void callback_failure_propagates_unchanged_and_is_not_retried() {
        var policyCalls = new AtomicInteger();
        var operationCalls = new AtomicInteger();
        var failure = new IllegalArgumentException("synthetic operation failure");
        var gate = new DefaultAccessGate(request -> {
            policyCalls.incrementAndGet();
            return AccessDecision.ALLOW;
        });

        assertSame(failure, assertThrows(IllegalArgumentException.class,
                () -> gate.execute(ACTOR, TARGET, () -> {
                    operationCalls.incrementAndGet();
                    throw failure;
                })));
        assertEquals(1, policyCalls.get());
        assertEquals(1, operationCalls.get());
    }

    @Test
    void reevaluates_each_call_and_never_reuses_a_previous_allow() {
        var decision = new AtomicReference<>(AccessDecision.ALLOW);
        var policyCalls = new AtomicInteger();
        var operationCalls = new AtomicInteger();
        var gate = new DefaultAccessGate(request -> {
            policyCalls.incrementAndGet();
            return decision.get();
        });

        gate.execute(ACTOR, TARGET, operationCalls::incrementAndGet);
        gate.execute(ACTOR, TARGET, operationCalls::incrementAndGet);
        decision.set(AccessDecision.DENY);
        assertThrows(AccessDeniedFailure.class,
                () -> gate.execute(ACTOR, TARGET, operationCalls::incrementAndGet));
        assertEquals(3, policyCalls.get());
        assertEquals(2, operationCalls.get());
    }

    @Test
    void separate_consumer_policies_can_disagree_without_changing_the_target() {
        AccessPolicy membershipPolicy = request -> request.actorId().equals("member-a")
                && request.target().equals(TARGET) ? AccessDecision.ALLOW : AccessDecision.DENY;
        var hasGrant = new AtomicBoolean(false);
        AccessPolicy grantPolicy = request -> membershipPolicy.decide(request) == AccessDecision.ALLOW
                && hasGrant.get() ? AccessDecision.ALLOW : AccessDecision.DENY;
        var operations = new AtomicInteger();

        new DefaultAccessGate(membershipPolicy).execute(ACTOR, TARGET, operations::incrementAndGet);
        assertThrows(AccessDeniedFailure.class,
                () -> new DefaultAccessGate(grantPolicy).execute(ACTOR, TARGET, operations::incrementAndGet));
        var wrongScope = new AccessTarget("scope-b", "fixture-resource", "resource-a", "fixture.execute");
        assertThrows(AccessDeniedFailure.class,
                () -> new DefaultAccessGate(membershipPolicy).execute(ACTOR, wrongScope, operations::incrementAndGet));
        assertEquals(1, operations.get());
        hasGrant.set(true);
        new DefaultAccessGate(grantPolicy).execute(ACTOR, TARGET, operations::incrementAndGet);
        assertEquals(2, operations.get());
    }

    @Test
    void consumer_policy_rejects_unknown_actor_resource_and_action_without_effects() {
        var operations = new AtomicInteger();
        AccessPolicy policy = request -> request.equals(new AccessRequest(ACTOR.actorId(), TARGET))
                ? AccessDecision.ALLOW : AccessDecision.DENY;
        var gate = new DefaultAccessGate(policy);
        assertThrows(AccessDeniedFailure.class, () -> gate.execute(
                AuthenticatedActor.of("unknown-member"), TARGET, operations::incrementAndGet));
        for (AccessTarget unsupported : List.of(
                new AccessTarget("scope-a", "fixture-resource", "unknown-resource", "fixture.execute"),
                new AccessTarget("scope-a", "unknown-type", "resource-a", "fixture.execute"),
                new AccessTarget("scope-a", "fixture-resource", "resource-a", "unknown-action"))) {
            assertThrows(AccessDeniedFailure.class,
                    () -> gate.execute(ACTOR, unsupported, operations::incrementAndGet));
        }
        assertEquals(0, operations.get());
    }

    @Test
    void each_call_uses_its_own_actor_target_and_callback() {
        var seen = new ArrayList<AccessRequest>();
        var completed = new ArrayList<String>();
        var gate = new DefaultAccessGate(request -> {
            seen.add(request);
            return AccessDecision.ALLOW;
        });
        var secondActor = AuthenticatedActor.of("member-b");
        var secondTarget = new AccessTarget("scope-b", "other-type", "resource-b", "other-action");
        gate.execute(ACTOR, TARGET, () -> completed.add("first"));
        gate.execute(secondActor, secondTarget, () -> completed.add("second"));
        assertEquals(List.of(new AccessRequest(ACTOR.actorId(), TARGET),
                new AccessRequest(secondActor.actorId(), secondTarget)), seen);
        assertEquals(List.of("first", "second"), completed);
    }
}
