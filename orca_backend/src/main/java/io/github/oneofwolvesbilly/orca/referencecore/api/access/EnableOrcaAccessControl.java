package io.github.oneofwolvesbilly.orca.referencecore.api.access;

import io.github.oneofwolvesbilly.orca.referencecore.infrastructure.spring.AccessControlConfiguration;
import org.springframework.context.annotation.Import;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Enables the access gate alongside embedded auth and exactly one host policy. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Import(AccessControlConfiguration.class)
public @interface EnableOrcaAccessControl {
}
