package io.github.oneofwolvesbilly.orca.referencecore.application.access;

import io.github.oneofwolvesbilly.orca.auth.api.AuthenticatedActor;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessDecision;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessGate;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessPolicy;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessRequest;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessTarget;

import java.util.Objects;

/** Stateless conditional execution; host composition owns the policy. */
public final class DefaultAccessGate implements AccessGate {
    private final AccessPolicy policy;

    public DefaultAccessGate(AccessPolicy policy) {
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    @Override
    public void execute(AuthenticatedActor actor, AccessTarget target, Runnable operation) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(operation, "operation");
        var request = new AccessRequest(actor.actorId(), target);

        AccessDecision decision;
        try {
            decision = policy.decide(request);
        } catch (RuntimeException failure) {
            throw new AccessEvaluationFailure();
        }
        if (decision == null) {
            throw new AccessEvaluationFailure();
        }
        if (decision == AccessDecision.DENY) {
            throw new AccessDeniedFailure();
        }

        // Keep callback failures outside the policy normalization boundary.
        operation.run();
    }
}
