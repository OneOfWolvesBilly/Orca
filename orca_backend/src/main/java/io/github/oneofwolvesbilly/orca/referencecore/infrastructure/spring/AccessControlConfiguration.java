package io.github.oneofwolvesbilly.orca.referencecore.infrastructure.spring;

import io.github.oneofwolvesbilly.orca.auth.api.EnableOrcaEmbeddedAuth;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessGate;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessPolicy;
import io.github.oneofwolvesbilly.orca.referencecore.application.access.DefaultAccessGate;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Lazy;

/** Imported only by explicit enablement. Keep this class out of component scanning. */
public final class AccessControlConfiguration {
    @Bean
    @Lazy(false)
    AccessGate orcaAccessGate(ListableBeanFactory beans) {
        if (beans.getBeanNamesForAnnotation(EnableOrcaEmbeddedAuth.class).length == 0) {
            throw new IllegalStateException("Access control requires @EnableOrcaEmbeddedAuth");
        }
        // Count before resolving so a primary candidate cannot hide another policy.
        String[] policies = beans.getBeanNamesForType(AccessPolicy.class);
        if (policies.length != 1) {
            throw new IllegalStateException("Access control requires exactly one AccessPolicy");
        }
        return new DefaultAccessGate(beans.getBean(policies[0], AccessPolicy.class));
    }
}
