package io.github.oneofwolvesbilly.orca.referencecore.api.access;

import java.util.Objects;

/** Opaque consumer-owned scope, resource and action identifiers. */
public record AccessTarget(String organizationId, String resourceType, String resourceId, String action) {
    public AccessTarget {
        requireValue(organizationId, "organizationId");
        requireValue(resourceType, "resourceType");
        requireValue(resourceId, "resourceId");
        requireValue(action, "action");
    }

    private static void requireValue(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
