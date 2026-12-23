package io.github.oneofwolvesbilly.accessfixture;

import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessGate;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessPolicy;
import org.junit.jupiter.api.Test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;
import java.util.ArrayList;

import static io.github.oneofwolvesbilly.accessfixture.AccessHosts.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccessStartupTest {
    @Test
    void optInIsARuntimeTypeAnnotation() {
        var optIn = java.util.Arrays.stream(Access.class.getDeclaredAnnotations())
                .map(annotation -> annotation.annotationType())
                .filter(type -> type.getSimpleName().equals("EnableOrcaAccessControl"))
                .findFirst().orElseThrow();
        assertThat(optIn.getAnnotation(Target.class).value()).containsExactly(ElementType.TYPE);
    }

    @Test
    void authOnlyNeedsNoPolicyAndDoesNotInstallGate() {
        try (var host = boot(Auth.class)) {
            assertThat(host.getBeansOfType(AccessPolicy.class)).isEmpty();
            assertThat(host.getBeansOfType(AccessGate.class)).isEmpty();
        }
    }

    @Test
    void policyAloneDoesNotOptIn() {
        try (var host = boot(Auth.class, MemberPolicy.class)) {
            assertThat(host.getBeansOfType(AccessPolicy.class)).hasSize(1);
            assertThat(host.getBeansOfType(AccessGate.class)).isEmpty();
        }
    }

    @Test
    void importedAuthAndSinglePolicyInstallOneGate() {
        try (var host = boot(Auth.class, Access.class, MemberPolicy.class)) {
            assertThat(host.getBeansOfType(AccessPolicy.class)).hasSize(1);
            assertThat(host.getBeansOfType(AccessGate.class)).hasSize(1);
        }
    }

    @Test
    void requiresEmbeddedAuth() {
        rejects(Access.class, MemberPolicy.class);
    }

    @Test
    void requiresPolicy() {
        rejects(Auth.class, Access.class);
    }

    @Test
    void rejectsTwoPolicies() {
        rejects(Auth.class, Access.class, MemberPolicy.class, GrantPolicy.class);
    }

    @Test
    void primaryCannotHideSecondPolicy() {
        rejects(Auth.class, Access.class, MemberPolicy.class, PreferredPolicy.class);
    }

    private void rejects(Class<?>... sources) {
        // No controller depends on a gate here. A missing injection cannot fake validation.
        assertThatThrownBy(() -> {
            try (var ignored = boot(sources)) {
                // Close an unexpectedly successful context.
            }
        }).isInstanceOf(RuntimeException.class).satisfies(failure -> {
            var messages = new ArrayList<String>();
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                messages.add(String.valueOf(cause.getMessage()));
            }
            assertThat(String.join(" ", messages)).containsPattern("(?i)access|embedded.?auth|policy|policies");
        });
    }
}
