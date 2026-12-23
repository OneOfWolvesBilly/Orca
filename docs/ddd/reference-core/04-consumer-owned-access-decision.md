# DDD Derivation - 04 Consumer-owned Access Decision

Status: Approved / Implemented.

[Private staged verification, 2026-12-23](../../../deploy/backend-artifact/evidence/2026-12-23-staged-access-proof/README.md)
completed the reference-core-04 behavior and consumer proof for `b68b963`.
Publication and authenticated retrieval remain separate deployment-03 work.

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

The table maps the required layers to the tests. The dated checkpoints
below preserve the order of execution. The final staged checkpoint
supersedes their earlier progress and next-step statements.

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

## Historical DDD Closeout and Next Layer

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

## Spring/HTTP integration RED (2026-12-22)

Base: local main `64a38d4`, temporary branch `codex/reference-core-04-http-red`.
The tests live in `minimal_consumer_fixture/src/test/java/io/github/oneofwolvesbilly/accessfixture`.
AccessHosts supplies test-only hosts, synthetic policies and a recording
protected command. The handler uses the auth-12 argument and server constants.
It deliberately uses ordinary request binding at RED. Strict selector reading,
enablement, gate wiring and web translation remain unimplemented. The original
actor command is unchanged. No application endpoint or project-wide scope is
defined here.

### Assertion coverage

The HTTP tests use the real server and two independent Spring contexts with
separate H2 data. Synthetic session rows are test setup only. Neither policy
queries Orca storage. In AccessHttpTest, `allowed` requires exactly policy then
callback on the same thread with equal expected actor, organization, type,
resource and action. `denied` requires exactly one policy event with that tuple
and no callback. An empty event list forbids both. All are assertions awaiting
execution.

| ID | Test and observation |
| --- | --- |
| AC1 | DefaultAccessGateTest checks the caller thread and exact order. independentHostsRequireMembershipOrAdditionalGrant requires 204, empty body and allowed for A, 403 and denied for B. sameRequestReevaluatesAfterMembershipLoss requires exactly policy/callback/policy on repeat. |
| AC2 | AccessValueContractTest checks every string component for null/empty/blank, null target, preserved opaque values and exact decisions. DefaultAccessGateTest checks NPE and zero calls for each null gate argument. programmingErrorsAreInternal expects 500 and no events for null actor, target and operation separately. |
| AC3 | invalidSelectorsNeverInvokePolicyOrCallback expects 400 and no events for absent, empty, whitespace, malformed, trailing JSON, null/scalar/array roots, missing fields, either field null/empty/blank/number/boolean/array/object, identical and conflicting duplicates, unknown and forged actor/action/type fields. |
| AC4 | AccessStartupTest checks runtime type metadata, zero gates without opt-in with and without a provider, one policy and one gate with auth. requiresEmbeddedAuth, requiresPolicy, rejectsTwoPolicies and primaryCannotHideSecondPolicy require startup failure without a dependent controller. HostA/B exercise imported configuration. |
| AC5 | queryAndHeadersCannotReplaceActorOrTarget requires outsider denial and actual member success with the exact server tuple. pathCannotSupplyAnActorOrAction requires rejection without events. AC3 covers body injection. rejectsMismatchedIneligibleOrUnknownTarget checks both hosts for wrong association, ineligible scope, unknown scope/resource and preserved spaces. unsupportedActionIsDeniedAtTheGate requires one policy event and no execution outside HTTP. |
| AC6 | authenticationPrecedesBindingAndPolicy expects 401 and no events with valid and broken JSON for missing, empty, malformed, unknown, expired, revoked and duplicate cookies (same and different values). Membership removal between identical requests must change 204 to 403 without a second callback. |
| AC7 | policyFaultCannotSelectResponseOrRetry requires 500 and denied counts on null, unexpected, 401/403-shaped and unreadable-message exceptions. callbackFailureIsInternalAndNeverRetried and mappedCallbackFailureKeepsExistingClassification require allowed counts and respectively 500 and the existing 400 mapping. Pure tests check exception identity. |
| AC8 | error checks HTTP status, JSON content type, only status/code/message, matching numeric status and VALIDATION_ERROR, UNAUTHENTICATED, FORBIDDEN or INTERNAL_ERROR respectively for 400/401/403/500. Message must be nonblank and exclude sensitive markers and exception details. success requires empty 204. |
| AC9 | independentHostsRequireMembershipOrAdditionalGrant checks distinct policy instances, isolated event lists, opposing results for the same eligible member and successful explicit grant on resource two. Consumer imports are limited to public auth/access types. |
| AC10 | Deferred to independent deployment-03 proof: compile allowed and invalid signatures, reject ordinary/static/FQN/wildcard forbidden references, inventory binary/source/Javadoc and verify exact candidate provenance with both hosts. No reactor result establishes this. |
| AC11 | Pre-change reactor includes auth/session, error, organization, audit and unchanged auth-only fixture. Rerun after integration and retain standalone auth/audit/migration regression for the independent proof. |

### Execution evidence

Corretto 21, repository root, offline Maven. Logs under `orca_backend/target/`:

- Before adding tests, `mvn -o test` passed 257 backend (including 13 value
  and 12 gate) and 15 consumer tests without failures, errors or skips
  (`http-baseline.log`).
- Construction control before adding the enablement import, annotation and
  metadata test: both test classes compiled. Running AccessStartupTest alone
  passed both non-opt-in checks. Four invalid hosts started and the valid
  host had zero gates, yielding five expected assertion failures in seven
  tests, zero errors/skips (`http-control.log`). This control omits opt-in.
- Final RED (`http-red.log`), exit 1 at consumer testCompile. Two diagnostics
  for the same absent public EnableOrcaAccessControl (import and use).
  Zero tests executed, no HTTP observations or failed assertions in this run.

```sh
mvn -o -pl minimal_consumer_fixture -am -Dsurefire.failIfNoSpecifiedTests=false \
  -Dtest=AccessStartupTest,AccessHttpTest test
```

Stop at RED. After separate GREEN authorization, rerun as soon as the public
annotation compiles to observe the remaining startup and HTTP failures.
Investigate any unrelated error or uncovered obligation before continuing.
Independent artifact proof and slice completion remain pending.

## Spring/HTTP integration GREEN (2026-12-22)

The user authorized local integration and regression on the RED worktree
based on 64a38d4. This checkpoint supersedes the RED stop and earlier
integration-pending notes. The RED assertions were retained.

1. With only the runtime annotation added, the RED command above compiled.
   Three startup checks passed. Four invalid contexts started and one valid
   context had no gate. The HTTP class failed during setup because the gate
   could not be injected (9 reported, 5 failures, 1 error, 0 skipped).
2. Explicit import of AccessControlConfiguration installs an eager gate
   without a component-scan stereotype. The factory checks embedded-auth
   annotation metadata and counts policy names before resolving a bean.
   All 8 startup tests passed. Of 63 HTTP tests, 8 denials returned 500
   instead of 403 and 21 invalid selector cases missed 400 (5 returned
   204 and 16 returned 500).
3. GlobalApiExceptionHandler now maps both internal failures explicitly.
   The test consumer reads only the access command with a dedicated JSON
   mapper. It rejects duplicates, trailing input, unexpected fields and
   invalid values before gate invocation through the unreadable-message
   boundary. Login and actor-only binding are unchanged.

Corretto 21, root offline Maven, logs under orca_backend/target/:

- The RED command above produced http-annotation-red.log, http-wiring.log
  and http-green.log in sequence. Final result: 8 startup and 63 HTTP
  tests passed with zero failures, errors or skips.
- `mvn -o test` produced http-reactor.log. All 257 backend and 86 consumer
  tests passed with zero failures, errors or skips. The 86 include the 71
  integration tests and 15 existing embedded-auth tests.

AC1–AC9 have local proof. AC11 has reactor regression only. Next, after
separate authorization, complete independent two-host artifact verification,
AC10 and standalone AC11 under deployment-03. No candidate or release claim.

## Independent consumer and artifact RED (2026-12-22)

User-authorized RED only, uncommitted worktree based on local main 64a38d4.
The standalone test package is io.github.oneofwolvesbilly.orcaconsumer.
No reactor helper, internal Orca import, production controller or fixture
migration is used. The access command is deliberately absent at RED.

### Coverage and assertion map

| Obligation | Standalone tests and specific observations |
| --- | --- |
| AC1, AC5, AC9 | AccessHostATest and AccessHostBTest boot separate contexts and policies. For the same member and file, A requires empty 204 and B requires 403. B must allow the granted resource. AccessArtifactContract.check compares each new event against the exact actor, organization, type, id and action. Only ALLOW has a second event, on the policy thread and after policy. No event is allowed before authentication or on invalid transport. |
| AC2 | AccessPublicCompilationTest checks both record layouts, exact decision values, opaque strings and exception classes for each null/empty/blank component. AccessFailureMatrixTest requires NPE for each null gate argument with no events, and safe HTTP 500 with no events for each injected programming error. |
| AC3, AC5 | exactBodyAndNoSelectorInjection expects 400 for absent, blank, malformed, trailing, scalar, array, missing, null, wrong type, duplicate (same or different), extra or forged fields. Path substitution must fail without calls. Both hosts reject wrong association, unknown ids, ineligible scope and forged actor. A checks that query/header overrides cannot change the successful tuple. Unsupported action at the gate yields one policy event only. |
| AC4 | startupRejectsMissingOrAmbiguousBindings checks auth-only startup without gate/policy, and startup rejection for missing auth, zero policies, two and two with primary. Both valid hosts require an injectable single gate and their own probe. |
| AC6 | sessionMustPrecedeValidation expects 401 and zero calls for absent, blank, malformed, unknown, expired, revoked and duplicate cookies with both valid and malformed bodies. Host A repeats ALLOW then removes eligibility and requires a fresh DENY, exactly five ordered events across three requests. |
| AC7, AC8 | Null decision, ordinary, auth/forbidden-shaped and unreadable-message policy exceptions require 500 and one policy call only. Unexpected and mapped callback failures require 500 and 400 respectively, each with exactly one policy and callback. check requires only status/code/message, matched numeric status and code, nonblank safe message without sentinels. |
| AC10 compilation | AccessPublicCompilationTest requires a common JAR location with the actor, checks signature dependencies and compiles a valid Java 21 probe against that JAR before ten incompatible argument probes. Only type diagnostics qualify. Packaged compatibility must match the requested version, source format and six exact access names. |
| AC10 dependency guard | test_access_artifact.py checks all sixteen approved imports plus positive static/FQN controls. Both source trees reject ordinary/static/FQN siblings, package/static wildcards, internal configuration, gate implementation and organization imports. |
| AC10 inventory | Omit each access member separately in binary, sources and Javadoc. Reject fixture leakage and absent, blank, partial, duplicate or expanded/substituted API declarations even after matching synthetic hashes and metadata. Require the exact six in the release template. Existing inventory tests retain POM, source, digest, origin, version and compatibility negatives. |
| AC10/11 evidence | Require the original five suites plus AccessHostATest (3), AccessHostBTest (3), AccessFailureMatrixTest (10) and AccessPublicCompilationTest (4). For each new report reject missing, wrong suite, old version, short, skipped, errored or failed results. Legacy reports alone must fail. Complete synthetic reports must retain all counts, coordinate, base-only source role, digests and false releaseComplete. |
| AC11 regression | Retain all 21 existing standalone auth, migration, audit, compiler and runtime tests plus the full reactor. Exact candidate runs against empty/current schemas and the supported runtime remain outstanding. |

Test conventions follow deployment-03: access.public-api parallels audit.public-api.
Synthetic reports use the Maven orca.version property to detect stale versions.
Neither property alone establishes source or byte identity.

### Local RED evidence

Corretto 21, repository root. Logs and local diagnostic runner are under
`orca_backend/target/access-artifact-red/` (ignored). Run these suites individually:

```sh
python3 -m unittest discover -v -s deploy/backend-artifact/test -p 'test_*.py'
sh deploy/backend-artifact/test/validate-release-version.test.sh
sh deploy/backend-artifact/test/verify-release-contract.test.sh
sh deploy/backend-artifact/test/verify-release-candidate.test.sh
mvn -o test
mvn -o -f orca_backend/pom.xml -DskipTests package
sh orca_backend/target/access-artifact-red/local-diagnostic.sh
```

- Before the increment, 47 Python tests and 84 shell checks passed.
  Afterward, 58 Python methods ran. Nine methods produced 66 failed
  assertions including subtests: 8 approved source references rejected,
  1 missing template declaration, 18 missing members, 6 invalid declarations,
  3 fixture leaks and 30 report failures. All 47 previous methods passed.
- Shell checks: version 13/13, contract 52/53, candidate verifier 8/18.
  The ten-type guard rejects the expanded fixture before the Maven double.
  The ten downstream failures do not represent ten artifact resolution runs.
- Reactor: 257 backend and 86 consumer tests passed, zero skips or errors.
- Diagnostic only: javac compiled standalone sources against the ordinary
  development JAR and cached third-party dependencies listed by the reactor
  test classpath, excluding reactor class directories. JUnit Platform ran
  20 new tests (8 passed, 11 failed on HTTP 404, 1 missing compatibility
  resource) and 21 old tests (20 passed, 1 missing the same resource).
  The ordinary package omits release-profile metadata. Loops stop at their
  first failed assertion. No claim that later cases executed successfully.

Stop at RED. Independent Maven acceptance remains blocked at the source
guard. Local JAR diagnostics and synthetic doubles cannot replace fresh
resolution, a committed candidate, actual component verification or
MariaDB proof. No candidate version selected. No staging or publication.
Next layer requires separate independent consumer/artifact GREEN authorization.

## Independent consumer and artifact GREEN (2026-12-22)

This local checkpoint supersedes the RED stop. The access command is a
test-only controller explicitly registered in the two opt-in hosts. It uses
the authenticated actor and server-owned action/type, parses the two exact
selectors locally, then records the checked tuple inside the gate callback.
No access handler was added to the production package or auth-only host.

The guard accepts exactly 3 auth, 7 audit and 6 access types. The verifier
checks the matching binary, sources, Javadoc and compatibility declarations.
Supplemental RED exposed 12 unchecked cases: each of the three auth members
missing in each archive and three invalid auth declarations. All now fail
closed. Each of nine required reports must match the requested version,
suite identity and minimum count with zero skips, failures and errors.

### Results

- The Python and three shell commands from the RED checkpoint passed:
  59 Python methods and 13 version, 53 contract and 18 verifier checks.
- Root `mvn -o test` passed 257 backend and 86 reactor consumer tests.
- The independent Maven consumer passed all 41 tests. Hosts A and B each
  passed 3, the failure matrix 10 and public compilation/contract checks 4.
  The existing 21 auth, audit, migration and runtime checks also passed.
  AC1–AC11 have local evidence only. The assertions above remain in force.

### Evidence boundary

The base commit is 64a38d49194ab2240641c951cdc289ae70fb975f. The build used
uncommitted sources, test-only io.github.oneofwolvesbilly:orca:0.0.0,
Corretto 21.0.13.1, Boot 4.0.1 and H2. The database metadata explicitly says
NOT-VERIFIED-DEVELOPMENT-ASSEMBLY. No MariaDB or release claim follows.

The local backend build used an isolated copy of the backend POM and src,
offline Maven verify with the backend-artifact-release profile, revision
0.0.0, empty changelist, base commit and the runtime markers above. The 257
backend tests passed. Javadoc completed with documentation warnings.
The flattened POM and three archives populated a private file repository
with checksums. The manifest was created at repository-local level.
The standalone verifier used strict checksums and a fresh Maven repository.
A local Central mirror supplied third-party dependencies. All four Orca
components resolved from orca-under-test and matched the retained hashes.
Maven 3.10.2 suffixed origin IDs and failed the exact source check. The
project wrapper (3.9.12) passed without relaxing that check.

The ignored local evidence directory
`orca_backend/target/access-artifact-green/` contains final-manifest.json,
final-hashes.json and final-result.json. The input list covers build, backend,
consumer, verifier and test inputs. Its SHA-256 is
c3c448050093ab4aead242c20cfa885b7a0ec902e6d2f6842144029a75ea1d3a.
The result records base-only provenance and releaseComplete=false.

At local GREEN the work was uncommitted. Formal staged evidence required
a separately authorized committed source, an exact candidate with verified
runtime metadata, and fresh two-host and empty/current MariaDB verification.
Publication and authenticated retrieval remain separately gated.

## Staged Verification and Slice Completion

**Done on 2026-12-23.** The authorized sequence was SDD and DDD
(`68a4a50`), pure gate tests and implementation (`5a1d04a`), Spring/HTTP
and independent consumer tests and implementation (`b68b963`), then
[private staged verification](../../../deploy/backend-artifact/evidence/2026-12-23-staged-access-proof/README.md). The staged source is the
committed worktree version. This status makes no local-main delivery claim.

| Criteria | Observed proof |
| --- | --- |
| AC1–AC2 | The reactor passed 13 value and 12 gate tests. The standalone compiler and failure suites checked invalid arguments and zero effects. |
| AC3–AC4 | All 63 HTTP and 8 startup tests passed. The staged failure matrix repeated strict selector, session and wiring checks. |
| AC5–AC6, AC9 | Host A allowed the member then denied after eligibility changed. Host B required its own grant. Both rejected a forged actor, mismatched resource and unsupported action. |
| AC7–AC8 | Failure injection checked policy and callback counts, safe response fields and status codes, with no retries. |
| AC10 | The source guard and inventory covered 3 auth, 7 audit and 6 access types. Both builds matched the original JAR, POM, sources and Javadoc hashes. Sixteen altered copies were rejected. |
| AC11 | 257 backend and 86 fixture tests passed. Both clean consumers passed all 21 prior tests and 20 access tests. The second start preserved all eight migration records and the same 12 tables. |

The [empty run](../../../deploy/backend-artifact/evidence/2026-12-23-staged-access-proof/empty-suites.json)
and [current run](../../../deploy/backend-artifact/evidence/2026-12-23-staged-access-proof/current-suites.json)
each passed nine suites without failures, errors or skips. Flyway reported
a verified range through 11.7. The observed MariaDB result applies to
11.8.10 with Temurin 21.0.10+7 and Spring Boot 4.0.1.

The spec retains dependency owners and exact public boundaries. The
reference-core-01 and deployment-03 amendments, indexes and planning
dispositions reflect the staged result. No auth or organization rule
changed. Public delivery, broader dependency enforcement and project-wide
content authorization remain outside this behavior slice.
