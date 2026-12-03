package io.github.oneofwolvesbilly.orca.referencecore.api.access;

import java.util.Objects;

/** The actor and exact target supplied to a consumer-owned policy. */
public record AccessRequest(String actorId, AccessTarget target) {
    public AccessRequest {
        Objects.requireNonNull(actorId, "actorId");
        if (actorId.isBlank()) {
            throw new IllegalArgumentException("actorId must not be blank");
        }
        Objects.requireNonNull(target, "target");
    }
}
