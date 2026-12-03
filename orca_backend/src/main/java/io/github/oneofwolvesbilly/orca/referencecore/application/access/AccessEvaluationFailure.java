package io.github.oneofwolvesbilly.orca.referencecore.application.access;

/** Internal normalized policy failure; not a consumer API. */
public final class AccessEvaluationFailure extends RuntimeException {
    public AccessEvaluationFailure() {
        super("Access evaluation failed");
    }
}
