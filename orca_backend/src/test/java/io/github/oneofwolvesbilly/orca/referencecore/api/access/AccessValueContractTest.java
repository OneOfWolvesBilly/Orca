package io.github.oneofwolvesbilly.orca.referencecore.api.access;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/** Pure value contract from reference-core-04 AC2; no Spring or persistence. */
class AccessValueContractTest {

    @Test
    void preserves_opaque_values_without_trimming_case_folding_or_catalog_lookup() {
        var target = new AccessTarget(" Org-A ", "Consumer.Type", " resource/1 ", "Custom.Action");
        var request = new AccessRequest(" Actor-A ", target);

        assertEquals(" Org-A ", target.organizationId());
        assertEquals("Consumer.Type", target.resourceType());
        assertEquals(" resource/1 ", target.resourceId());
        assertEquals("Custom.Action", target.action());
        assertEquals(" Actor-A ", request.actorId());
        assertSame(target, request.target());
        assertEquals(new AccessRequest(" Actor-A ", target), request);
        assertNotEquals(new AccessRequest("actor-a", target), request);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "\t\n", "\u2003"})
    void rejects_each_missing_or_blank_target_component(String invalid) {
        Class<? extends Throwable> expected = invalid == null
                ? NullPointerException.class : IllegalArgumentException.class;

        assertAll(
                () -> assertThrows(expected, () -> new AccessTarget(invalid, "type", "resource", "action")),
                () -> assertThrows(expected, () -> new AccessTarget("org", invalid, "resource", "action")),
                () -> assertThrows(expected, () -> new AccessTarget("org", "type", invalid, "action")),
                () -> assertThrows(expected, () -> new AccessTarget("org", "type", "resource", invalid))
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "\t\n", "\u2003"})
    void rejects_missing_or_blank_request_actor(String invalid) {
        var target = new AccessTarget("org", "type", "resource", "action");
        Class<? extends Throwable> expected = invalid == null
                ? NullPointerException.class : IllegalArgumentException.class;
        assertThrows(expected, () -> new AccessRequest(invalid, target));
    }

    @Test
    void rejects_missing_request_target() {
        assertThrows(NullPointerException.class, () -> new AccessRequest("actor", null));
    }

    @Test
    void decision_has_only_explicit_allow_and_deny() {
        assertArrayEquals(new AccessDecision[]{AccessDecision.ALLOW, AccessDecision.DENY},
                AccessDecision.values());
    }
}
