package io.github.oneofwolvesbilly.orcaconsumer;

import io.github.oneofwolvesbilly.orca.referencecore.application.AuditActorId;
import io.github.oneofwolvesbilly.orca.referencecore.application.AuditEventType;
import io.github.oneofwolvesbilly.orca.referencecore.application.AuditMetadata;
import io.github.oneofwolvesbilly.orca.referencecore.application.AuditMetadataEntry;
import io.github.oneofwolvesbilly.orca.referencecore.application.AuditOutcome;
import io.github.oneofwolvesbilly.orca.referencecore.application.AuditRecord;
import io.github.oneofwolvesbilly.orca.referencecore.application.AuditRecorder;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.*;
import java.util.function.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class AuditArtifactFailureMatrixTest {
    private static final Instant WHEN = Instant.parse("2001-02-03T04:05:06Z");
    private AuditRecord record(Object[] a, boolean factory) {
        return factory ? AuditRecord.create((AuditEventType)a[0], (AuditActorId)a[1], (Instant)a[2],
                (AuditOutcome)a[3], (String)a[4], (String)a[5], (String)a[6], (AuditMetadata)a[7])
                : new AuditRecord((AuditEventType)a[0], (AuditActorId)a[1], (Instant)a[2],
                (AuditOutcome)a[3], (String)a[4], (String)a[5], (String)a[6], (AuditMetadata)a[7]);
    }
    private Object[] valid() {
        return new Object[]{AuditEventType.of("external.event"), AuditActorId.of("external.actor"), WHEN,
                AuditOutcome.of("external.outcome"), null, null, null, AuditMetadata.empty()};
    }
    private void rejected(Class<? extends Throwable> type, Supplier<AuditRecord> construction) {
        var calls = new AtomicInteger();
        AuditRecorder recorder = r -> calls.incrementAndGet();
        assertThrows(type, () -> recorder.record(construction.get()));
        assertEquals(0, calls.get());
    }
    @Test void required_and_optional_fields_reject_before_recording() {
        for (boolean factory : List.of(false,true)) {
            for (int i : new int[]{0,1,2,3,7}) {
                Object[] a=valid(); a[i]=null;
                rejected(NullPointerException.class, () -> record(a,factory));
            }
            for (int i : new int[]{4,5,6}) for (String blank : List.of("", " ", "\t\n")) {
                Object[] a=valid(); a[i]=blank;
                rejected(IllegalArgumentException.class, () -> record(a,factory));
            }
        }
        for (int i=0;i<4;i++) {
            Object[] a=valid(); a[i]=null;
            rejected(NullPointerException.class, () -> AuditRecord.create((AuditEventType)a[0],
                    (AuditActorId)a[1],(Instant)a[2],(AuditOutcome)a[3]));
        }
    }
    @Test void identifier_and_entry_constructor_factory_paths_match() {
        List<Function<String,?>> identifiers=List.of(AuditActorId::new,AuditActorId::of,
                AuditEventType::new,AuditEventType::of,AuditOutcome::new,AuditOutcome::of);
        for (var create : identifiers) {
            assertThrows(NullPointerException.class,()->create.apply(null));
            for (String blank : List.of(""," ","\t\n"))
                assertThrows(IllegalArgumentException.class,()->create.apply(blank));
        }
        List<BiFunction<String,String,AuditMetadataEntry>> entries=List.of(AuditMetadataEntry::new,AuditMetadataEntry::of);
        for (var create : entries) {
            assertThrows(NullPointerException.class,()->create.apply(null,"v"));
            assertThrows(NullPointerException.class,()->create.apply("k",null));
            for (String blank : List.of(""," ","\t\n")) {
                assertThrows(IllegalArgumentException.class,()->create.apply(blank,"v"));
                assertThrows(IllegalArgumentException.class,()->create.apply("k",blank));
            }
        }
    }
    @Test @SuppressWarnings({"unchecked","rawtypes"})
    void metadata_null_duplicate_and_erased_inputs_never_reach_recorder() {
        List<Function<List<AuditMetadataEntry>,AuditMetadata>> paths=List.of(AuditMetadata::new,AuditMetadata::of);
        for (var create : paths) {
            List<List<AuditMetadataEntry>> nullInputs=Arrays.asList(null,Arrays.asList((AuditMetadataEntry)null));
            for (var bad : nullInputs) rejected(NullPointerException.class,()->{
                Object[] a=valid(); a[7]=create.apply(bad); return record(a,true);
            });
            for (String value : List.of("one","two")) rejected(IllegalArgumentException.class,()->{
                Object[] a=valid(); a[7]=create.apply(List.of(AuditMetadataEntry.of("k","one"),AuditMetadataEntry.of("k",value)));
                return record(a,false);
            });
            for (Object bad : List.of("scalar",new byte[]{1},List.of("nested"),Map.of("k","v"),
                    new Exception("synthetic"),new Object())) rejected(RuntimeException.class,()->{
                Object[] a=valid(); a[7]=create.apply((List)List.of(bad)); return record(a,true);
            });
        }
    }
    @Test void both_metadata_paths_defensively_copy_and_preserve_record_values() {
        List<Function<List<AuditMetadataEntry>,AuditMetadata>> paths=List.of(AuditMetadata::new,AuditMetadata::of);
        for (var create : paths) {
            var input=new ArrayList<>(List.of(AuditMetadataEntry.of("key","value")));
            Object[] a=valid(); a[7]=create.apply(input); input.clear();
            AuditRecord first=record(a,false), second=record(a,true);
            assertEquals(first,second); assertEquals(first.hashCode(),second.hashCode());
            assertEquals(WHEN,first.occurredAt());
            assertEquals(List.of(AuditMetadataEntry.of("key","value")),first.metadata().entries());
            assertThrows(UnsupportedOperationException.class,()->first.metadata().entries().clear());
            assertThrows(UnsupportedOperationException.class,()->first.metadata().entries().set(0,AuditMetadataEntry.of("x","y")));
        }
    }
}
