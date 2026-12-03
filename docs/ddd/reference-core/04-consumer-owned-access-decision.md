# DDD Derivation - 04 Consumer-owned Access Decision

Status: SDD / DDD complete; pure Java GREEN verified locally (2026-12-03);
Spring/HTTP integration and artifact proof pending.

Derived from [reference-core-04](../../specs/reference-core/04-consumer-owned-access-decision.md),
the access amendment to [reference-core-01](../../specs/reference-core/01-stable-api-error-contract.md)
and the matching [deployment-03](../../specs/deployment/03-versioned-backend-artifact-delivery.md)
increment. DDD was authorized on 2026-12-02. This note adds no behavior or
authorization to commit, implement or publish.

## Scope and Model

Reference-core is a support scope, not a new domain bounded context. There is
no aggregate, repository, organization hierarchy, persisted permission or role
model. The consumer owns those domain concepts and their rules. Orca owns only
the validated request envelope and conditional invocation protocol.

The six public names and signatures remain exactly as specified:

| Public type in referencecore.api.access | Responsibility |
| --- | --- |
| AccessTarget | immutable organizationId, resourceType, resourceId and action strings |
| AccessRequest | immutable actorId and AccessTarget supplied to the consumer policy |
| AccessDecision | closed result set ALLOW / DENY |
| AccessPolicy | consumer-implemented decision port |
| AccessGate | application entry port accepting AuthenticatedActor, AccessTarget and Runnable |
| EnableOrcaAccessControl | explicit Spring composition entry point |

Value constructors enforce the SDD's null/blank invariants and preserve exact
values. There is no normalization, identifier catalog, policy reason, implicit
membership lookup or extra factory. Value equality is supplied by records;
their toString output must not be used as safe diagnostics. Pure API types do
not depend on Spring, persistence or HTTP. The annotation is the explicitly
framework-specific entry point; AccessGate additionally depends only on the
public auth actor value and JDK types.

## Component and Dependency Placement

Names below for internal classes are design names, not additional public API.

| Component | Placement | Dependencies / restriction |
| --- | --- | --- |
| six public types | referencecore.api.access | exact owner-approved type closure |
| DefaultAccessGate | referencecore.application.access | public API, public AuthenticatedActor, JDK; no Spring/JDBC/HTTP |
| AccessDeniedFailure, AccessEvaluationFailure | referencecore.application.access | internal typed failure meaning, not supported consumer imports |
| access enablement configuration and wiring validator | referencecore.infrastructure.spring | Spring composition, public auth enablement metadata, policy beans |
| error translation | existing referencecore.web boundary | internal failure types to existing ApiErrorResponse |
| typed selector parsing and callback composition | consumer controller/application adapter | public auth/access API and consumer-owned data only |
| policy implementation | consuming application | its own membership, resource association and permission authority |

Dependency direction is web/composition -> application gate -> public policy
port. The consumer implements the policy port; reference-core never imports
consumer classes or organization internals. Existing auth actor resolution is
reused without exposing request attributes or session repositories. No new auth
adapter or actor-source port is required: auth-12 already supplies the handler's
AuthenticatedActor.

## Gate Algorithm and Exception Boundary

The gate holds one policy dependency and no request or decision state.

1. Validate actor, target and operation references with the SDD's null behavior.
2. Construct one AccessRequest from actor.actorId() and the immutable target.
3. Enclose only policy.decide(request) in the policy-failure catch boundary.
4. Convert a policy RuntimeException into AccessEvaluationFailure, regardless
   of its original category. A null result uses the same internal failure.
5. Translate DENY into AccessDeniedFailure outside that catch boundary.
6. Invoke operation.run() once only for ALLOW, outside the policy catch.

This placement prevents a callback exception from being treated as a policy
failure, and prevents a consumer policy from choosing an HTTP classification
by throwing a familiar auth/validation exception. There is no retry, cached
ALLOW, exception-message inspection or automatic recovery. Any retained cause
is internal only; exception text or the entire request is never serialized or
logged by this design.

Null gate arguments remain programming errors (NullPointerException), not HTTP
transport validation errors. The existing safe unexpected-failure mapping
produces 500. Constructor rejection of invalid transport selectors must be
handled by the consumer adapter before gate invocation, producing the specified
400 instead of confusing programmer errors with user input.

## Spring Composition

EnableOrcaAccessControl imports a dedicated internal configuration. It does not
activate through global package scanning or change auth-only consumers.

The wiring validator runs after policy bean definitions are available and before
the application is ready to accept traffic. It verifies explicit embedded-auth
enablement and counts every eligible AccessPolicy definition before selecting
an instance. Use enumeration, not single-bean injection resolution: @Primary
must not conceal two candidates. Zero or more than one policy aborts startup
with a bounded configuration error that does not include request/secret data.
Only a validated single provider can compose the gate.

Enablement discovery follows Spring configuration metadata, including imported
configuration, without asking consumers to name internal auth configurations.
Validate the actual public enablement declaration rather than infer it from an
arbitrary actor bean or the presence of an auth class on the classpath.

The gate may be a singleton because it retains no actor, target, callback or
last decision. Policies are host-owned dependencies; consumer policies must
handle their host's concurrency. Two test hosts must have separate contexts and
policy instances. No global/static provider selector or caller-supplied app ID
is introduced. Gate use is explicit; no method aspect or automatic scan of
all protected handlers is derived.

## HTTP Composition and Failure Mapping

Auth's existing interceptor establishes identity before the protected handler
and before the consumer's policy is called. The handler uses the injected actor,
validates its typed selectors, fixes action/resourceType in code, and passes a
callback capturing the same immutable checked tuple into the gate. The callback
does not reread a mutable request to choose another resource.

The existing global error boundary gains exact handlers for the two internal
access failures. AccessDeniedFailure maps to 403 FORBIDDEN and
AccessEvaluationFailure to 500 INTERNAL_ERROR. Register root-type mappings so
a nested cause cannot select a different status through Spring exception
resolution. A generic catch-all advice with competing order is unnecessary.
Those failure types are produced by the opted-in gate; existing auth-only and
organization behavior remains unchanged.

Maintain reference-core-01's existing status/code/message body and safe message
selection. Do not add policy reasons or existence distinctions. Tests inspect
the actual HTTP composition, not just a unit mapper. Callback exceptions leave
the gate unchanged and use existing mappings; an unexpected callback exception
is 500 after exactly one invocation, not evidence of rollback.

For the verification command, parse the exact two-field JSON contract locally
to the new consumer route. A route-specific reader must detect duplicate keys
before conversion to a map/record loses them, reject unknown fields and disable
scalar-to-string coercion. Root arrays/null/scalars, malformed JSON, missing or
blank values are rejected without calling policy. Translate these parser
failures through Spring's supported unreadable-message boundary, not an import
of Orca's internal RequestValidationException. Do not globally change JSON
binding behavior for existing login or actor-only fixture routes.

## Trust and Consistency Limits

The gate is not a security sandbox for hostile consumer code. Public actor
construction does not establish authentication; the supported composition uses
only the actor resolved by auth-12. Tests prove caller-controlled actor/action
data cannot replace it in that composition. The consumer owns scope/resource
association checks; successful identifier validation alone grants no access.

The callback is synchronous and not retained. Each execute invocation obtains
a fresh decision, including after a preceding ALLOW. This does not establish
transactional atomicity across a consumer's policy read and resource write.
No distributed consistency, automatic compensation, duplicate-request
deduplication or revocation of already-running operations is derived.

## Test Placement and Acceptance Traceability

These are planned test responsibilities, not claims that tests exist or pass.
Begin with pure value/gate RED tests before application/web infrastructure.
There is no invented domain aggregate to satisfy the layer sequence.

| SDD proof | Test layer and evidence |
| --- | --- |
| AC1 | pure gate tests: one policy call; ALLOW one callback, DENY zero; two explicit calls remain two evaluations |
| AC2 | plain constructor and gate tests for every required null/empty/whitespace value, exact value preservation; zero policy/callback counts on rejection |
| AC3 | real fixture HTTP tests for absent/null/non-object/malformed JSON, non-string values, duplicate keys and unknown fields; zero effects |
| AC4 | Spring startup tests for absent auth enablement, zero/one/two policies, two with @Primary, and existing non-opt-in auth host |
| AC5 | HTTP composition tests with synthetic caller-controlled actor/action in path/query/header/body; resolved actor and checked callback tuple agree; cross-scope resource denied |
| AC6 | expired/revoked/missing/ambiguous session regression, plus policy change between calls without cached decision |
| AC7 | pure gate plus HTTP tests: null result, RuntimeException (including auth/validation-shaped causes), and callback exception; count executions, prove no retry |
| AC8 | HTTP exact field/status checks using synthetic sensitive sentinel input and exception causes; no reason, credentials, stack or new fields |
| AC9 | separately booted Host A and Host B, independent membership/resource/grant data, same artifact and contrasting decisions |
| AC10 | independent compilation, exact source guard negative controls, binary/source/Javadoc inventory and candidate provenance |
| AC11 | existing reactor auth/session/error/audit/organization tests and standalone auth/audit/migration proof |

All ten SDD failure classes remain represented: absent/null/blank (AC2-4),
malformed/untyped (AC3/10), duplicate (AC3/4), unsupported (AC4/5 and policy
unit cases), stale (AC6), unauthorized (AC5/8/10), unexpected (AC7).
No manual-only behavior exception is introduced. Compiler failure is accepted
only after a positive compilation control proves the harness can resolve the
artifact; it does not replace runtime HTTP failure tests.

## Consumer and Artifact Proof Placement

Keep auth-12's existing actor-only fixture unchanged. The additional access
command is test/fixture code, not a production Orca controller. Host A checks
membership and actual resource scope. Host B adds an explicit resource grant.
Test data is synthetic and local to each host; policy rules do not become an
Orca default. Both positive and negative requests assert policy/callback counts.

Extend the deployment standalone fixture outside the reactor with the same
two-host matrix. Each host selects its own policy configuration explicitly;
component scanning must not accidentally load both policies. The verifier must
require reports for both hosts and the access failure matrix, not accept an old
auth/audit-only report as success. Negative verifier tests omit or substitute
these reports to prove the gate is effective.

The exact allowlist becomes the existing three auth plus seven audit plus six
access types for this candidate. Align the parser-based source guard, allowed
signature closure, compatibility API inventory and component checks to that
same list. Include forbidden sibling, static, fully qualified and wildcard
negative controls. Internal failures/configuration remain unsupported even if
present in the JAR. No synthetic policy, fixture class or recorder is packaged.

Repository-local, staged and published proof remain distinct. Build a later
candidate from identified committed source; bind its exact coordinate, original
expected digests, API set, runtime and consumer results. Reuse neither old
passing reports nor the old audit artifact as access proof. Final verification
still requires fresh authenticated canonical retrieval after separate release
authorization; no local install or copied JAR substitutes for it.

## Closeout and Next Layer

Design closeout 2026-12-02: all six public types, owner boundaries, wiring,
failure normalization, consumer responsibilities and AC1-AC11 have placement.
No schema, credential, group rule, audit/logging or public behavior is added
beyond SDD. Reference-core-01 and deployment-03 matching notes derive the same
increment. Maps and private handoff record DDD complete, not implemented.

Next: authorized joint SDD/DDD documentation commit under the project cadence,
then separately authorized TDD RED and implementation. This DDD authorization
does not grant either step or any Git operation. The eventual tests and
implementation belong in their own joint commit. OPS and publication remain
independent gates; no Core V1 release is claimed.

## Initial Pure Java RED Checkpoint (2026-12-02)

The joint SDD/DDD commit is `68a4a50`. The user subsequently authorized RED
only. Tests are on `codex/reference-core-04-access-red`; production code and
local main remain unchanged. TDD is in progress, not complete.

- `AccessValueContractTest` specifies opaque values, required components and
  the explicit ALLOW/DENY result set (AC2).
- `DefaultAccessGateTest` specifies ordered synchronous execution, deny with
  no effects, null arguments, policy failure normalization, callback failure
  propagation, fresh evaluation, per-call inputs and differing host policies
  (pure portions of AC1/AC2/AC5/AC6/AC7/AC9).
- These tests use plain JUnit, without Spring, persistence or production stubs.
  Host-policy examples are not the independent consumer fixture proof.

Using installed Amazon Corretto 21 and Maven 3.10.2, before adding the tests:

```sh
mvn -o -f orca_backend/pom.xml -Dtest=AuditRecordTest test
```

Baseline: exit 0; 6 tests passed. With the new tests:

```sh
mvn -o -f orca_backend/pom.xml -Dtest=AccessValueContractTest,DefaultAccessGateTest test
```

RED: exit 1 at test compilation because the specified access values, policy,
gate and internal failures do not exist yet. No new JUnit assertions executed;
this is compilation RED, not runtime failure evidence. Local logs are under
`orca_backend/target/access-red-20261202/` (baseline.log and red.log).

Next: separately authorized pure Java GREEN. Spring wiring, HTTP failure-set,
independent fixture, artifact boundary and regression proofs remain pending
at their prescribed layers. No implementation, commit, delivery, push or
publication is authorized by this RED checkpoint.

## Pure Java GREEN Checkpoint (2026-12-03)

The user authorized the next pure Java GREEN step. Five public value/port
types, DefaultAccessGate and its two internal failures now implement the
existing tests without changing their expectations. EnableOrcaAccessControl,
Spring composition, HTTP translation and consumer/artifact work remain pending.

The gate retains only the host policy, validates arguments before evaluation,
and invokes the operation outside the policy exception boundary. Internal
failure messages contain no request or policy detail; policy causes are not
retained. No framework, organization repository, storage, cache or logging
dependency was added.

With installed Amazon Corretto 21 (no runtime or dependency upgrade):

```sh
mvn -o -f orca_backend/pom.xml -Dtest=AccessValueContractTest,DefaultAccessGateTest test
mvn -o test
```

- Focused GREEN: exit 0, 25 tests, no failures/errors/skips (13 value, 12 gate).
- Reactor regression: exit 0, 257 backend tests and 15 existing consumer
  fixture tests, no failures/errors/skips. This includes the new 25 tests.
- Local logs: `orca_backend/target/access-green-focused.log` and
  `orca_backend/target/access-green-reactor.log`. These are local source proofs,
  not standalone artifact, MariaDB release or published-version evidence.
- AC1/AC2 have pure proof; AC5/AC6/AC7/AC9 have only their pure portions.
  AC3/AC4/AC8/AC10 and full HTTP/independent-host AC5-AC9 remain pending.
  AC11 has reactor proof; standalone artifact regression remains pending.

README, product maps, slice map and owner SDD/DDD reflect partial implementation.
Document-map needs no change because no new document category was introduced.
Reference-core-01 and deployment-03 amendments remain pending at their own
integration layers; their behavior and evidence claims have not changed.
The ignored private handoff records the same progress and retained dispositions.

Next required layer: Spring/HTTP integration RED after authorization, followed
by its GREEN and independent consumer/artifact proof. The slice is not Done.
At this verification checkpoint no commit, delivery, push, tag or publication
had occurred; local main remains
`68a4a50`, with work on `codex/reference-core-04-access-red`.

The user subsequently authorized committing this verified pure Java increment
with its tests and aligned documentation. This is an intermediate slice commit;
it does not close integration or authorize local-main delivery or remote writes.
