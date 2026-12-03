package io.github.oneofwolvesbilly.orca.referencecore.api.access;

/** Consumer-owned rules for membership, resource association and permission. */
@FunctionalInterface
public interface AccessPolicy {
    AccessDecision decide(AccessRequest request);
}
