package io.github.oneofwolvesbilly.orca.referencecore.application.access;

/** Internal failure for an explicit policy denial; not a consumer API. */
public final class AccessDeniedFailure extends RuntimeException {
    public AccessDeniedFailure() {
        super("Access denied");
    }
}
