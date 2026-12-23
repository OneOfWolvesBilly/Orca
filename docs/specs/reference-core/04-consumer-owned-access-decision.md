# Spec 04 - Consumer-owned Access Decision

Status: SDD / DDD complete; pure Java GREEN verified locally (2026-12-03);
Spring/HTTP and standalone development-artifact GREEN verified locally
(2026-12-22). Committed staged and published access proof remain pending.

## Intake and Authority

Planning path: select draft candidate. Observation baseline: local main
`309d7f0c5d08b3fc6d94e1b720f75aa12279dee9`.

The user selected consumer-owned organization and authorization rules, approved
the bounded interface proposal, clarified that API/document/consumer-test work
is part of this slice, and authorized SDD on 2026-11-29. This authorization does
not authorize DDD, implementation, commits, delivery or publication.

Workflow: embedded protected consumer command consumption. Primary actor: an
authenticated user invoking a consumer command. Supporting actor: the developer
supplying that application's access policy. The gap is an explicit reusable
enforcement boundary; auth-12 establishes identity but not product permission.

Single visible outcome: a protected consumer operation executes only after the
consumer's policy allows the authenticated actor to perform the named action
on the named resource in the named organization scope. Two independent hosts
can supply different rules without changing Orca or using its group model.

This is reference-core support behavior, not a new authorization bounded
context or a generic role-management platform. Organization rules stay with
their owning consumer. The AI and clinic examples motivate the boundary; no
AI, clinic, patient, project or other product model enters Orca.

Intake disposition:

| Item | Selected portion and retained remainder |
| --- | --- |
| ORCA-ACCESS-01 | include the single enforcement outcome |
| ORCA-ARCH-01 | include exact public dependency closure and consumer guards; defer broad package/cross-context refactoring |
| ORCA-DOC-01 | include affected contracts, maps and lifecycle alignment; defer unrelated reconciliation |
| ORCA-DELIVERY-01 | include API inventory and independent consumer proof for this outcome; publication/version selection remain separately gated |
| ORCA-OPS-01, ORCA-AUDIT-01 | defer: logging and audit adoption are separate outcomes, not dependencies; OPS remains a V1 release gate |
| ORCA-SECURITY-01, ORCA-AUTH-CREDENTIAL-01, ORCA-AUTH-LIFECYCLE-01, ORCA-AUTH-RENEWAL-01, ORCA-AUTH-EXTERNAL-01 | defer: no credential, account or session behavior changes; preserve recorded real-user deployment prerequisites |
| ORCA-DEPLOY-01, ORCA-DEPLOY-FUTURE-01, ORCA-OPS-02, ORCA-FRONTEND-OPS-01 | defer: no topology, health or diagnostic-reader dependency |

Decision: enter SDD. No missing domain predecessor is inferred from internal
code. The new public enforcement mechanism is defined by this spec itself.

## Dependency Ownership

| Mechanism | Owner and authoritative predecessor | Allowed boundary | Completion state |
| --- | --- | --- | --- |
| authenticated actor | auth, auth-12 and auth-08/09/11/13 | three approved auth API types; existing HTTP/session behavior | implemented, fixture and staged proof exist |
| stable HTTP failures | reference-core-01 | status/code/safe-message HTTP contract | implemented, existing web tests |
| organization, membership, resource association and permission rule | consuming application | consumer implementation of AccessPolicy below | consumer responsibility; two synthetic implementations required for proof |
| validation and conditional execution | reference-core, this spec | exact six types below | pure values, gate and Spring enablement verified locally |
| artifact and source guard | deployment-03 | exact versioned Maven dependency and approved type inventory | local consumer and inventory verified, committed staged proof pending |

Consumer code may not import internal auth resolvers, organization repositories,
role enums or persistence classes. A consumer does not query Orca tables to
decide product authorization. Existing organization-01 through organization-08
remain a separate implemented behavior; they are not a mandatory model for
consuming applications.

## Exact Public Contract

The following six types are the direct consumer API under
`io.github.oneofwolvesbilly.orca.referencecore.api.access`. No sibling or
package-wide permission is implied. They are verified in a local development assembly only.

| Type | Contract |
| --- | --- |
| AccessTarget | immutable Java record: String organizationId, String resourceType, String resourceId, String action, in that order |
| AccessRequest | immutable Java record: String actorId, AccessTarget target, in that order |
| AccessDecision | enum containing exactly ALLOW and DENY |
| AccessPolicy | functional interface: AccessDecision decide(AccessRequest request) |
| AccessGate | interface: void execute(AuthenticatedActor actor, AccessTarget target, Runnable operation) |
| EnableOrcaAccessControl | type-level runtime Spring enablement annotation |

Record canonical constructors are supported; no factory methods are required.
All record components are required. Null rejects with NullPointerException;
empty or whitespace-only strings reject with IllegalArgumentException. Values
are preserved exactly, without trimming, case folding or implicit hierarchy.
Identifiers are opaque: Orca adds no product naming grammar or catalog.
Exception messages and record string rendering are not safe logging contracts.

The four value/policy types require only JDK types. AccessGate additionally
uses auth-12's public AuthenticatedActor. The enablement annotation is the only
Spring-specific public type in this set. Consumers inject the gate; they do
not instantiate its internal implementation. There is no public factory,
provider registry or runtime choice based on an incoming application ID.

## Host Wiring and Trust Boundary

A host opts in with EnableOrcaAccessControl together with
EnableOrcaEmbeddedAuth. It explicitly supplies exactly one AccessPolicy bean.
Missing embedded-auth enablement, missing policy, or multiple policy candidates
MUST fail startup. A primary/default candidate must not hide ambiguity. No
allow-all fallback or default policy is supplied. Without opt-in, existing
auth-only consumers retain their behavior and need no policy bean.

A consumer handler uses auth-12's OrcaProtectedCommand and receives the
AuthenticatedActor supplied by Orca. The handler passes that actor to the gate.
It MUST NOT create the actor from a body, path, query, header or a cached value.
Constructing an AuthenticatedActor manually is not proof of authentication.
The gate is an in-process trusted-code API, not a new HTTP authentication API;
it cannot defend against a host deliberately bypassing it or forging its input.

The handler binds organization and resource selectors from its own typed
transport contract. The action is selected by server-side command code, never
by a caller asking for a weaker check. Resource type is likewise code-owned.
The policy verifies actor eligibility in the selected scope AND the resource's
actual association with that scope using consumer-owned authority. A supplied
organization ID alone grants nothing. Orca has no organization database or
membership rules behind this interface.

The operation is a synchronous callback containing the protected business work.
Validation and target resolution may precede the gate, but no protected effect
may occur before ALLOW. The callback MUST operate on the same actor, scope,
resource and action that were checked. Consumer code must not swap targets
after authorization or perform the work outside the callback.

This is explicit application integration, not automatic protection of arbitrary
handlers. Existing auth-only OrcaProtectedCommand declarations are not silently
converted into permission checks. Async jobs, retained callbacks and reactive
execution are outside this contract.

## Execution and Failure Semantics

For one execute invocation:

1. Reject null actor, target or callback before policy or callback invocation.
2. Construct the request from the supplied authenticated actor and target.
3. Call the configured policy exactly once.
4. ALLOW invokes the callback exactly once, synchronously.
5. DENY invokes it zero times and yields a safe forbidden failure.
6. A null decision or policy RuntimeException invokes it zero times and yields
   a safe internal failure. No policy retry, fallback or synthetic allow occurs.
7. A callback failure is not a permission denial. It is propagated to the
   existing failure boundary, with no retry or second execution.

No decision cache is added. Each invocation evaluates policy anew. Repeated
HTTP requests are separate operations; this contract does not provide
idempotency, atomic check-and-write, rollback or exactly-once persistence.
Consumers own transactional consistency between checking and executing. A
policy changing concurrently after ALLOW is not covered by a new guarantee.

| Condition in the supported HTTP composition | Result | Policy / protected operation calls |
| --- | --- | --- |
| invalid, missing, expired, revoked or ambiguous session | existing 401 UNAUTHENTICATED | 0 / 0 |
| invalid transport selectors | 400 VALIDATION_ERROR | 0 / 0 |
| policy DENY, including unknown resource/scope or unsupported action in the fixture | 403 FORBIDDEN | 1 / 0 |
| policy null result or RuntimeException | 500 INTERNAL_ERROR | 1 / 0 |
| programming error such as a null gate argument after authentication | 500 INTERNAL_ERROR | 0 / 0 |
| ALLOW and successful fixture callback | 204 No Content | 1 / 1 |
| callback RuntimeException | existing safe error mapping; unexpected failure is 500 INTERNAL_ERROR | 1 / 1 |

Policy failures are normalized at the policy boundary even if their exception
resembles an auth or application exception. They must not be misclassified as
401, 403 or validation failure by incidental exception type/message. The public
API does not expose a new exception type for consumer branching. Gate null
arguments reject with NullPointerException; DENY and policy failure use internal
failure representations translated by the opt-in HTTP integration.

Reference-core-01 owns the unchanged status/code/message body. No role,
membership detail, policy reason, resource existence detail, stack trace, raw
exception, credential, session value or extra response field is exposed. No
audit record or application log is added by this slice.

## Product-neutral Consumer Proof

Add a separate verification command; preserve auth-12's existing actor-only
fixture and its empty-body contract:

`POST /api/fixture/access-check`

Body: exactly the string fields organizationId and resourceId. Absent body,
null/non-object JSON, missing/null/blank/non-string fields, duplicate keys,
unknown fields and malformed JSON yield 400 before policy execution after
authentication. No query/body/header actor or action selects the checked actor
or action. The code-owned resource type is `fixture-resource`; action is
`fixture.execute`. Successful callback records the exact checked tuple for
test assertions and returns 204 without identity or permission details.

Two separately configured hosts use the same Orca artifact and public API:

- Host A allows a synthetic member only for a resource actually belonging to
  that member's selected synthetic scope.
- Host B additionally requires a consumer-owned explicit grant for that
  resource. The same otherwise eligible member without that grant is denied.

These are test-only policies, not Orca defaults. Each host supplies its own data
and policy. Neither imports organization internals. Tests prove different
decisions, scope/resource mismatch denial, unknown selectors, authenticated
actor provenance, and zero protected effects on every rejection. Unsupported
actions are tested at the policy/gate fixture boundary, since HTTP action is
code-owned. There is no shared cross-product identity or database assumption.

## Acceptance and Verification Mapping

Every row requires automated proof. The DDD records 25 pure tests and 71
Spring/HTTP tests passing locally for AC1–AC9, plus reactor regression for
AC11. The local standalone consumer passed 41 tests covering both hosts,
AC10 and the standalone AC11 regressions. Guard and component negatives
pass locally. Committed staged/runtime and published proof remain pending.

| ID | Normative outcome / failure class | Verification |
| --- | --- | --- |
| AC1 | ALLOW once; DENY zero; repeated explicit calls remain distinct | pure gate tests with recording policy/callback counters |
| AC2 | absent/null/blank target/request fields; null gate arguments | parameterized pure constructor/gate tests for every component, assert zero downstream calls |
| AC3 | malformed/untyped HTTP JSON and duplicate/unknown fields | real consumer HTTP boundary tests, including arrays, numbers, booleans and duplicate keys |
| AC4 | absent/duplicate/unsupported host wiring | startup tests: no enablement, no policy, two policies including primary, exactly one policy, unchanged non-opt-in host |
| AC5 | unauthorized actor or scope/resource association | two independent policy fixtures; forged actor/action inputs cannot change authenticated identity or code-owned action; exact tuple assertions |
| AC6 | stale session and stale previous decision | auth rejection matrix plus policy changes between requests; no cached ALLOW; no concurrent-transaction guarantee claimed |
| AC7 | unexpected null/throwing policy and throwing callback | failure injection and exact invocation counts; policy exception categories/messages cannot alter 500 mapping; callback never retried |
| AC8 | response safety and preserved failure shape | sentinel exceptions/data, exact allowed response fields; no secrets or policy reasons; DENY remains 403 |
| AC9 | replaceable rules, no forced organization model | Host A/B independent boots and contrasting permission outcomes, no internal organization imports |
| AC10 | public API and artifact closure | independent allowed compilation, forbidden ordinary/static/FQN/wildcard references, binary/source/Javadoc inventory, exact artifact provenance |
| AC11 | unchanged baseline behavior | existing auth/session/error/audit/organization reactor regressions and existing standalone matrix |

Java compilation tests cover invalid scalar signatures, but do not replace
runtime untyped HTTP coverage. Unknown nonblank identifiers are structurally
valid: consumer policy decides eligibility. Consumer source guards and explicit
composition tests establish the integration boundary; they do not claim to
verify every arbitrary consumer's policy implementation.

## Artifact Delivery Amendment Boundary

Deployment-03's existing three auth and seven audit types remain supported.
For a candidate implementing this slice, its allowlist adds only the six exact
types above. The standalone proof MUST include both policy hosts, all AC rows
applicable to the artifact boundary, existing auth/audit/migration regressions,
and artifact API inventory. Guard expectations must be amended with tests,
not relaxed to an entire package. No test policy or fixture is packaged as an
Orca production component.

Repository-local, staged and published evidence stay distinct. Older audit
candidate proof does not establish this new API. Exact Java/Boot/database
compatibility remains deployment-03-owned; no runtime upgrade is selected.
Publication, version, commit, delivery, push and tag remain separately gated.

## Non-goals and Retained Unknowns

- Organization CRUD/tree/listing, member management, role administration,
  permission catalogs, custom role builders or a common product policy model.
- Replacing existing organization rules or exporting their internals.
- Policy storage, UI, remote policy service, cache, runtime provider routing,
  multi-tenant hosting platform or automatic cross-app identity federation.
- New login/session/credential behavior; authentication-only remains available.
- Audit adoption, logging, correlation, metrics, tracing or production topology.
- Transactional policy consistency, rollback and long-running/async operations.

Each real product must specify its own policy, storage, identity association and
transaction requirements before adoption. This slice proves the extension and
enforcement contract, not those products' security completeness.

## Affected Documents and SDD Closeout

README, product baseline, workflow/capability maps and slice map record this
locally verified consumer boundary. Deployment-03 records the
conditional API/proof amendment; reference-core-01 records the opt-in error
integration while preserving its existing response contract. Auth-12 and
organization behavior are not superseded. Document-map, constraints and intake
gate need no change: reference-core is already an approved support scope.

The matching [DDD note](../../ddd/reference-core/04-consumer-owned-access-decision.md)
was completed after separate user authorization on 2026-12-02. It derives the
existing contract without changing behavior. The matching error and delivery
notes are aligned. Pure Java and Spring/HTTP tests pass locally.
The DDD records local verification and outstanding artifact obligations.

SDD closeout (2026-11-29): the selected ACCESS/ARCH/DOC/DELIVERY portions map to
the contracts and AC1-AC11 above. All ten failure classes have planned automated
proof; non-goals preserve every deferred remainder. The private handoff records
promotion of this candidate only, with DDD next. No implemented/done marker,
passing runtime test, or Core V1 release claim is made. The 2026-12-02 DDD
closeout supersedes the historical DDD-next status above; the 2026-12-22
local GREEN checkpoint supersedes earlier TDD-next entries. The independent
development consumer passed locally. Committed candidate verification
and publication require separate authorization.
