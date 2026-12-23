package io.github.oneofwolvesbilly.orcaconsumer;

import io.github.oneofwolvesbilly.orca.auth.api.AuthenticatedActor;
import io.github.oneofwolvesbilly.orca.auth.api.OrcaProtectedCommand;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessGate;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessRequest;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessTarget;
import io.github.oneofwolvesbilly.orcaconsumer.AccessArtifactContract.Fault;
import io.github.oneofwolvesbilly.orcaconsumer.AccessArtifactContract.Probe;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Explicitly registered only in the two access hosts. */
@TestComponent
@RestController
record ArtifactAccessCommand(AccessGate gate, Probe probe) {
    private static final JsonMapper SELECTORS = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    @OrcaProtectedCommand
    @PostMapping("/api/fixture/access-check")
    ResponseEntity<Void> execute(AuthenticatedActor actor, @RequestBody byte[] payload, HttpServletRequest request) {
        AccessTarget target = readTarget(payload, request);
        Runnable operation = () -> probe.record(new AccessRequest(actor.actorId(), target));

        // Only the test harness can select a programming fault.
        Fault fault = probe.fault;
        gate.execute(fault == Fault.ACTOR ? null : actor,
                fault == Fault.TARGET ? null : target,
                fault == Fault.OPERATION ? null : operation);
        return ResponseEntity.noContent().build();
    }

    private static AccessTarget readTarget(byte[] payload, HttpServletRequest request) {
        try {
            var node = SELECTORS.readTree(payload);
            if (node != null && node.isObject() && node.size() == 2
                    && node.path("organizationId").isString() && node.path("resourceId").isString()) {
                String organization = node.get("organizationId").stringValue();
                String resource = node.get("resourceId").stringValue();
                if (!organization.isBlank() && !resource.isBlank()) {
                    return new AccessTarget(organization, "fixture-resource", resource, "fixture.execute");
                }
            }
        } catch (JacksonException ignored) {
            // Never expose parser details or the input.
        }
        throw new HttpMessageNotReadableException("Invalid selectors", new ServletServerHttpRequest(request));
    }
}
