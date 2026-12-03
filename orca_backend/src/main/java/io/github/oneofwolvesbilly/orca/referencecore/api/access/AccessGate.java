package io.github.oneofwolvesbilly.orca.referencecore.api.access;

import io.github.oneofwolvesbilly.orca.auth.api.AuthenticatedActor;

/**
 * Executes synchronous protected work only after the host policy allows it.
 * The host must supply the auth-resolved actor and operate on the checked target.
 * This boundary provides neither authentication nor transactional atomicity.
 */
public interface AccessGate {
    void execute(AuthenticatedActor actor, AccessTarget target, Runnable operation);
}
