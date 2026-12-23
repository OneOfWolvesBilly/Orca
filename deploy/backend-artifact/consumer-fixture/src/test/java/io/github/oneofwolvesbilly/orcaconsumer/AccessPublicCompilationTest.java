package io.github.oneofwolvesbilly.orcaconsumer;

import io.github.oneofwolvesbilly.orca.auth.api.AuthenticatedActor;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessDecision;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessGate;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessPolicy;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessRequest;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.AccessTarget;
import io.github.oneofwolvesbilly.orca.referencecore.api.access.EnableOrcaAccessControl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.ToolProvider;
import java.lang.annotation.ElementType;
import java.lang.annotation.Target;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class AccessPublicCompilationTest {
    private static final List<Class<?>> API = List.of(AccessTarget.class, AccessRequest.class,
            AccessDecision.class, AccessPolicy.class, AccessGate.class, EnableOrcaAccessControl.class);

    @TempDir Path scratch;

    @Test
    void oneArtifactSuppliesTheEntireContract() throws Exception {
        var location = AuthenticatedActor.class.getProtectionDomain().getCodeSource().getLocation();
        assertTrue(Files.isRegularFile(Path.of(location.toURI())));
        for (var type : API) {
            assertEquals(location, type.getProtectionDomain().getCodeSource().getLocation());
            for (var method : type.getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers())) continue;
                check(type, method.getReturnType());
                for (var param : method.getParameterTypes()) check(type, param);
                for (var error : method.getExceptionTypes()) check(type, error);
                assertEquals(method.getReturnType(), method.getGenericReturnType());
                assertArrayEquals(method.getParameterTypes(), method.getGenericParameterTypes());
            }
            for (var constructor : type.getConstructors()) {
                for (var param : constructor.getParameterTypes()) check(type, param);
                assertArrayEquals(constructor.getParameterTypes(), constructor.getGenericParameterTypes());
            }
            for (var field : type.getFields()) {
                check(type, field.getType());
                assertEquals(field.getType(), field.getGenericType());
            }
            for (var contract : type.getInterfaces()) check(type, contract);
            assertArrayEquals(type.getInterfaces(), type.getGenericInterfaces());
        }
        assertArrayEquals(new ElementType[]{ElementType.TYPE},
                EnableOrcaAccessControl.class.getAnnotation(Target.class).value());
        assertArrayEquals(new AccessDecision[]{AccessDecision.ALLOW, AccessDecision.DENY}, AccessDecision.values());
        assertEquals(List.of("organizationId", "resourceType", "resourceId", "action"),
                Arrays.stream(AccessTarget.class.getRecordComponents()).map(c -> c.getName()).toList());
        assertEquals(List.of("actorId", "target"),
                Arrays.stream(AccessRequest.class.getRecordComponents()).map(c -> c.getName()).toList());
    }

    private static void check(Class<?> owner, Class<?> type) {
        if (type.isArray()) type = type.getComponentType();
        assertTrue(type.isPrimitive() || type.getName().startsWith("java.") || API.contains(type)
                || (owner == AccessGate.class && type == AuthenticatedActor.class), type.getName());
    }

    @Test
    void resolvedCompatibilityNamesThePinnedVersionAndExactAccessTypes() throws Exception {
        var metadata = new Properties();
        try (var stream = AccessGate.class.getResourceAsStream(
                "/META-INF/orca/backend-artifact-compatibility.properties")) {
            assertNotNull(stream, "The consumer requires packaged compatibility evidence");
            metadata.load(stream);
        }
        String version = System.getProperty("orca.version");
        assertNotNull(version, "The standalone build must supply the requested version");
        assertEquals(version, metadata.getProperty("orca.version"));
        assertTrue(metadata.getProperty("orca.source-commit", "").matches("[a-f0-9]{40}"));
        var declaration = metadata.getProperty("access.public-api");
        assertNotNull(declaration);
        assertEquals(API.stream().map(Class::getName).sorted().toList(),
                Arrays.stream(declaration.split(",", -1)).map(String::strip).sorted().toList());
    }

    @Test
    void validUseCompilesBeforeInvalidArgumentsAreRejected() throws Exception {
        String use = """
                var target = new AccessTarget("scope", "kind", "id", "action");
                AccessPolicy policy = request -> AccessDecision.ALLOW;
                var request = new AccessRequest(actor.actorId(), target);
                AccessDecision result = policy.decide(request);
                gate.execute(actor, target, () -> {});
                """;
        compile(use, true);
        for (String bad : List.of("new AccessTarget(1,\"t\",\"r\",\"a\");",
                "new AccessTarget(\"o\",true,\"r\",\"a\");", "new AccessTarget(\"o\",\"t\",2,\"a\");",
                "new AccessTarget(\"o\",\"t\",\"r\",false);", "new AccessRequest(1,target);",
                "new AccessRequest(\"a\",true);", "policy.decide(target);", "gate.execute(\"a\", target, () -> {});",
                "gate.execute(actor, request, () -> {});", "gate.execute(actor, target, 1);")) {
            compile(use + bad, false);
        }
    }

    private void compile(String body, boolean valid) throws Exception {
        var jar = Path.of(AccessGate.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        assertTrue(Files.isRegularFile(jar));
        var compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler);
        var probe = scratch.resolve("Probe.java");
        StringBuilder source = new StringBuilder();
        for (var type : API) source.append("import ").append(type.getName()).append(";\n");
        source.append("import io.github.oneofwolvesbilly.orca.auth.api.AuthenticatedActor;\n");
        Files.writeString(probe, source + "@EnableOrcaAccessControl class Probe { "
                + "void use(AccessGate gate, AuthenticatedActor actor) {" + body + "}}");
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        try (var manager = compiler.getStandardFileManager(diagnostics, null, null)) {
            boolean passed = compiler.getTask(null, manager, diagnostics,
                    List.of("-proc:none", "--release", "21", "-classpath", jar.toString(), "-d", scratch.toString()),
                    null, manager.getJavaFileObjects(probe)).call();
            assertEquals(valid, passed, diagnostics.getDiagnostics().toString());
            if (!valid) {
                var errors = diagnostics.getDiagnostics().stream().filter(d -> d.getKind() == Diagnostic.Kind.ERROR).toList();
                assertFalse(errors.isEmpty());
                assertTrue(errors.stream().allMatch(d -> d.getCode().contains("cant.apply")
                        || d.getCode().contains("prob.found.req")), errors.toString());
            }
        }
    }

    @Test
    void rejectsEveryInvalidComponentAndPreservesOpaqueValues() {
        var target = new AccessTarget(" A ", " B ", " C ", " D ");
        assertEquals(List.of(" A ", " B ", " C ", " D "), List.of(target.organizationId(),
                target.resourceType(), target.resourceId(), target.action()));
        assertEquals(" U ", new AccessRequest(" U ", target).actorId());
        assertThrows(NullPointerException.class, () -> new AccessRequest("u", null));
        for (String bad : Arrays.asList(null, "", " \t")) {
            Class<? extends RuntimeException> error = bad == null ? NullPointerException.class : IllegalArgumentException.class;
            assertThrows(error, () -> new AccessRequest(bad, target));
            assertThrows(error, () -> new AccessTarget(bad,"t","r","a"));
            assertThrows(error, () -> new AccessTarget("o",bad,"r","a"));
            assertThrows(error, () -> new AccessTarget("o","t",bad,"a"));
            assertThrows(error, () -> new AccessTarget("o","t","r",bad));
        }
    }
}
