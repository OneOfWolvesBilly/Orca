# Orca Product / SA Baseline

## Current Staged Verification (2026-12-23)

[Private candidate 0.2.0](../../deploy/backend-artifact/evidence/2026-12-23-staged-access-proof/README.md) was built from `b68b963`.
Both policy hosts passed on Java 21 and MariaDB 11.8.10. Each of two fresh
consumer builds passed 41 tests. The first applied V1–V8 to an empty schema.
The second found V8 and left the migration history unchanged. Publication
and authenticated retrieval remain open under deployment-03.

## Earlier Audit Verification (2026-11-09)

Committed source `f60772e357ac5086ecd40d7b8bf3b2c194e445a8` now has private
staged artifact proof for `io.github.oneofwolvesbilly:orca:0.1.0` on Temurin
21.0.10+7, Spring Boot 4.0.1 and MariaDB 11.8.3. Two fresh-repository consumers
prove empty/current-schema startup; the expanded guarded consumer passes 21
tests, including A1-A5 and actual configuration failure cases. The report gate
repair passes 47 Python tests and 84 shell checks after two observed RED tests.
[Complete mapping, provenance, checksums and remaining gates](../../deploy/backend-artifact/evidence/2026-11-09-staged-audit-proof/README.md).

This supersedes earlier pending-staged/runtime statements. Older dated
checkpoints remain historical evidence. The candidate bytes come from the
committed source above; the user authorized the joint consumer-test, verifier
and evidence commit after verification. Local-main delivery remains separately gated. Published retrieval and ORCA-OPS-01 remain open;
Core V1 is not released. `0.1.0` is private staging, not a public version decision.


## Historical Runtime Verification Checkpoint (2026-10-16)

The committed-source Java 21 run at `0a88d1d` exposed an auth-13 persisted-expiry
precision regression. A deterministic RED test precedes the tested repair,
which passes 232 backend and 15 reactor fixture tests on Temurin 21.0.10+7,
plus 9 focused tests on MariaDB 11.8.3. These are repository-local runtime
results. No committed staged candidate or new standalone artifact proof was
produced. On 2026-10-17 the user authorized the joint repair/tests/evidence
commit; local-main delivery remains separately gated before staging resumes. [Evidence and complete verification mapping](../../deploy/backend-artifact/evidence/2026-10-16-runtime-checkpoint/README.md)
record the exact source, runtime, remaining negative-proof gaps and reproducible
commands. Published retrieval and ORCA-OPS-01 remain open; Core V1 is not released.
This checkpoint supersedes earlier next-action statements, not their historical
results or evidence-level limits.


This document defines the current product and solution-architecture baseline
for Orca.

It is an upstream guide for SDD slice discovery. It is not a final product
requirements document, and it must not introduce behavior that is not supported
by authoritative specs.

The purpose of this baseline is to keep future slices traceable to a user or
operational workflow gap instead of deriving slices from technical ideas alone.

---

## Product Positioning

Orca is a portfolio-grade full-stack architecture showcase built around a
reusable authentication, session, audit, and logging core.

It demonstrates how a product foundation can be developed through disciplined
SDD, DDD, and TDD across backend behavior, frontend clients, database
migrations, local runtime support, and future cloud-oriented deployment
boundaries:

- auth-owned registered user identity
- password login and server-side sessions
- session-backed protected command actor context
- admin-managed user provisioning
- organization membership and invitation workflows
- persistence and HTTP delivery integration
- React frontend login, client failure observability, reusable consumer
  composition, and product-neutral protected session lifecycle
- local MariaDB runtime support for login-facing workflows
- safe diagnostic and audit/log support boundaries

Orca is not currently a CRM product, a project-management product, or a generic
SaaS platform. It may supply reusable development patterns for those products,
but product-domain workflows for CRM, project management, or other domains must
be defined in their own project baselines.

Frontend work is part of the showcase only where an authoritative frontend
delivery slice exists. The current implemented frontend baseline includes the
React login result shell, client failure observability, reusable consumer login
composition and branding, replaceable login errors, and the product-neutral React fixture protected
session lifecycle. Vue and Angular ports remain planned unless their
implementation slices are completed.

Reusable audit and logging support are product-neutral boundaries. Orca may
provide shared interfaces, record envelopes, diagnostics, and safety rules, but
consuming products own their product-specific events, metadata, storage choices,
and audit decisions.

---

## Core MVP / V1 Release Milestone

Status: defined / not released.

This milestone promotes the historical Product-Agnostic Orca Core MVP planning
objective into the current product baseline. It does not create a second
product direction. It groups the objective's authoritative successor slices
and remaining release gates into one bounded completion decision.

### Release Outcome

An application developer can configure one same-process Spring Boot consumer to
retrieve one exact, immutable Orca backend version from GitHub Packages and use
the documented public Core boundaries for:

- reusable browser login;
- authentication and server-side session context;
- authenticated actor resolution for one product-neutral protected command;
- stable public error handling;
- product-neutral audit recording;
- safe structured logging and correlation; and
- the bounded React login and protected-session reference proof.

The standalone consumer must not use an Orca checkout, repository-local install,
copied source or JAR, internal-package import, direct Orca-table query, or
product-specific shortcut.

### Implemented Baseline Components

- `auth-12` supplies the implemented embedded-auth entry point, protected
  command declaration, and authenticated actor boundary.
- `reference-core-01` supplies the implemented stable API error contract.
- `reference-core-03` supplies the implemented product-neutral audit envelope
  and replaceable recording port. Its public artifact amendment SDD and DDD are complete;
  implementation and a real independent development-artifact consumer are locally verified; committed staged proof passes; published proof remains pending.
- `frontend-03` supplies the implemented reusable React login composition and
  bounded branding contract.
- `frontend-04` supplies the implemented product-neutral React fixture login,
  protected-command, expiry-coordination, and logout proof.
- `deployment-03` supplies implemented release tooling, component assembly,
  and isolated staged auth/migration verification. Its audit delivery repair
  public audit implementation is locally verified; committed staged audit proof passes; published release evidence remains pending. Test-only staging is not published-version evidence.

### Open V1 Release Gates

1. The coordinated `reference-core-03` public-boundary amendment and
   `deployment-03` delivery repair has passed local implementation/TDD and
   development-artifact consumer verification. Committed staged artifact verification with exact Java 21/MariaDB evidence
   now passes; published artifact verification remains required. This is the
   existing Core audit consumption outcome, not broader workflow audit adoption.
2. `ORCA-OPS-01` must be split through slice intake and complete the smallest
   authoritative outcome that proves safe structured application logging and
   correlation across the Minimal Consumer Fixture flow. A production logging
   backend, metrics, tracing, dashboards, and alerting are not required.
3. `deployment-03` must complete an explicitly authorized publication of one
   unused, exact, non-SNAPSHOT version to the Orca GitHub Packages Maven
   registry.
4. A clean standalone consumer must retrieve that exact published version with
   external Maven credentials and pass the release verification matrix without
   an Orca checkout, repository-local install, copied source, or copied JAR.
5. README, workflow, capability, specification status, verification evidence,
   and planning continuity must agree before the milestone is marked released.

Logging/correlation requires a later intake and sequencing decision before the
final V1 candidate, including whether it changes the public artifact or consumer
matrix. It is not a predecessor to the audit recording repair.

The release version remains undecided until the authorized publication step.
The Core V1 milestone name does not by itself select `1.0.0`, authorize package
publication, or authorize a tag, commit, merge, or push.

### Active Items That Do Not Block Core V1

- `ORCA-AUDIT-01`: concrete workflow adoption, storage, lookup, retention,
  export and transactional delivery remain later workflow-specific outcomes.
  The implemented envelope/port alone does not prove standalone artifact audit
  consumption; that narrow repair is an open gate above.
- `ORCA-ARCH-01`: broader cross-context dependency enforcement remains
  architecture hardening. Only the exact audit public type boundary and its
  standalone consumer guard are included in the current delivery repair;
  the earlier auth-only import proof cannot establish this audit outcome.
- `ORCA-OPS-02`: production-grade health, readiness, liveness, metrics, and
  operational platforms are outside the original embedded Core proof.
- Credential setup, account lifecycle, external identity, session renewal,
  organization expansion, Vue/Angular parity, cache, production cloud
  topology, and frontend package publication remain post-V1 candidates unless
  a later human product decision changes the milestone.

### Consumer Boundary

CogniRig is an intended future consumer of Orca Core, but Core V1 completion
does not depend on CogniRig implementation. Orca owns the product-neutral public
contract and generic standalone proof. CogniRig owns its product behavior,
configuration, UI, and adoption acceptance in the CogniRig repository.

No CogniRig-specific package, code, configuration, branding, role, route,
aggregate, database table, or shortcut may enter Orca to satisfy this
milestone.

### Completion Decision

Core V1 may be marked released only when every open release gate has concrete
evidence and no milestone document contradicts the authoritative specs. Each
new behavior needed by a gate still requires slice intake, SDD, DDD, TDD, and
implementation authorization. The milestone cannot authorize or collapse
those stages.

---

## Authority Relationship

Product / SA documents sit upstream of future SDD slice selection:

```text
Human SOP
  -> Project SOP
  -> Domain skills
  -> Project workflow
  -> SDD slice
  -> DDD / TDD / code
```

For Orca, this document and the related product maps define the project
workflow baseline. They do not replace specs.

- `docs/specs/<bounded-context>/*` remains authoritative for behavior.
- `docs/ddd/<bounded-context>/*` remains derived from specs.
- `docs/product/*` explains product direction, workflow gaps, and slice intake
  rules.
- If a product document and a spec conflict about implemented behavior, the
  spec wins until the product document is corrected.

---

## Baseline Actors

These actors are derived from completed auth and organization slices.

### Registered User

An auth-owned user identity that Orca recognizes as an existing user.

Supported by `auth-05` and `auth-06`.

### Authenticated User

A user identity accepted for one operation or HTTP request through the auth
boundary. After `auth-09`, protected HTTP command requests establish this
context from the `ORCA_SESSION` cookie and auth-owned server-side session state.

Supported by `auth-01` through `auth-05`, `auth-08`, and `auth-09`.

### IT Admin

A registered user identity with the auth-owned `IT_ADMIN` system role required
to provision regular registered user identities.

Supported by `auth-06`.

### Bootstrap IT Admin

The first IT admin identity that exists before normal admin-managed
provisioning can be used.

Known from `auth-06`, but its lifecycle is unknown / to be discovered.

### Target Person

The person who proves possession of a provisioning verification code before a
later provisioning step can use that verification result.

Supported by `auth-07`.

### GroupAdmin

A group-scoped organization role that can manage membership invitations for a
specific group.

Supported by organization slices.

### GroupMember

A registered user who belongs to a group with exactly one group role.

Supported by organization slices.

### Invitee

A registered user targeted by a group invitation.

Supported by `organization-02` through `organization-04`.

---

## Baseline Role Boundaries

Orca currently supports role separation, not full role management.

Already supported:

- auth system role boundary: `IT_ADMIN`
- organization group role boundary: `GroupAdmin` and member roles
- separation between auth system roles and organization group roles

Planned / gap:

- assigning, revoking, listing, or changing auth system roles
- assigning, revoking, listing, or changing organization roles outside the
  existing invitation lifecycle
- reusable permission decision boundaries
- resource-scoped access checks beyond the currently specified group behavior

Unknown / to be discovered:

- custom roles
- permission matrix shape
- role inheritance
- tenant-wide admin model

---

## Product Workflow Areas

The current product workflow areas are intentionally small because Orca is a
reference core, not a complete business application.

### Identity Readiness

Makes people recognizable to Orca as registered users and prepares them for
later authenticated work.

Already supported:

- auth-owned registered user identity
- IT admin-managed regular user provisioning
- provisioning identity verification

Planned / gap:

- bootstrap IT admin lifecycle
- verification request initiation
- credential setup after provisioning
- account disable / reactivate lifecycle

### Access Establishment

Allows a registered user to log in and allows protected operations to resolve a
single authenticated actor.

Already supported:

- password login with server-side session
- opaque session cookie
- auth-owned session expiry coordination value for browser presentation
- session-backed protected HTTP command actor context
- logout and session revocation

Planned / gap:

- credential setup and password reset / recovery
- account disabled checks during login and session use
- current-user endpoint, if needed by frontend workflow
- Google / OAuth login
- SSO / OIDC login
- MFA, if explicitly adopted

### Organization Membership

Allows authenticated users to create groups and manage membership through
invitations.

Already supported:

- create group
- invite registered user
- accept invitation
- reject invitation
- revoke invitation
- persistence and HTTP delivery for these commands

Planned / gap:

- list groups, members, or invitations
- invitation notification delivery
- invitation expiration / reinvite policy
- role changes after membership creation

---

## Reference Core Support Areas

These areas are not product workflows. They are cross-cutting support areas
that make Orca usable as an enterprise application core reference.

Support areas may justify future slices only when they protect, expose, or make
supportable an existing product workflow or an explicitly planned workflow gap.

### Operational Reliability

Makes the reference core observable, supportable, and stable under expected
enterprise application conditions.

Already supported:

- only limited endpoint-level error behavior from existing specs
- login failure audit and troubleshooting reference
- stable API error contract and global exception handling
- database-backed safe client diagnostic ingestion and exact-reference lookup
  by `IT_ADMIN`
- reusable product-neutral audit recording port and structurally validated
  envelope without centralized Orca audit storage

Planned / gap:

- structured application logging
- correlation / request id propagation
- audit storage adapters and workflow-specific audit emission
- health, readiness, liveness, and metrics
- OpenAPI / API contract publication

### Performance and Cache

Improves repeated lookup paths without changing product workflow behavior.

Already supported:

- no explicit cache behavior is currently specified

Planned / gap:

- positive registered-user existence lookup cache for existing invitation
  workflows

Not currently recommended:

- password, credential, profile, role-detail, or session-value caching
- negative registered-user cache unless the stale-data rule is explicitly
  specified

### Frontend Reference Shell

Shows how a frontend consumes the backend reference core.

Already supported:

- React frontend login result shell
- stable login result and error presentation in the React reference
- React client failure observability and safe diagnostic reference presentation
- reusable React login package with bounded consumer branding and optional
  consumer-defined error copy, rendering and placement
- product-neutral React fixture protected session lifecycle using the existing
  login, expiry, protected-command, and logout boundaries

Planned framework ports:

- Vue frontend login result shell
- Angular frontend login result shell

Planned / gap:

- protected product route and refresh-time session restoration
- organization command console
- stable error display beyond the login shell
- Vue and Angular parity for implemented frontend behaviors

Unknown / to be discovered:

- design system
- navigation model
- production frontend architecture

---

## Supporting Slice Types

These are implementation slice types, not product workflows. They may support a
workflow gap but must not create future slices by themselves.

- domain behavior slice
- application orchestration slice
- persistence integration slice
- HTTP delivery slice
- auth boundary integration slice
- logging / exception infrastructure slice
- cache infrastructure slice
- frontend delivery slice

Every future slice must identify which product workflow gap or reference-core
support gap it serves.

---

## Reference Core Capability Baseline

The reference-core direction is allowed to guide future planning. This section
lists the enterprise core capabilities discussed for Orca and records their
current status.

Each planned capability still needs SDD before implementation. The list below
does not create behavior by itself.

### Stable Error and Exception Management

Status: implemented baseline.

Purpose:

- provide a stable API error response shape
- centralize global exception handling
- map validation, unauthenticated, unauthorized, not found, conflict, and
  application/domain errors consistently
- support frontend error display without exposing internal exception details

Current support:

- existing web specs define some endpoint-level error expectations
- `reference-core-01` defines the authoritative stable API error contract
- `reference-core-01` implements the global HTTP error contract

Future change boundary:

- follow the `reference-core-01` API error contract
- preserve existing endpoint semantics unless an authoritative spec changes them

### Log Management and Correlation

Status: client diagnostics foundation implemented / broader logging remains a
gap.

Purpose:

- produce structured application logs
- propagate request / correlation id
- make backend behavior diagnosable without leaking secrets
- distinguish application logs from audit records

Current support:

- `reference-core-02` provides database-backed safe client diagnostic
  ingestion and exact-reference lookup by `IT_ADMIN`
- no general structured application logging slice exists yet

Required safety boundaries:

- do not log passwords
- do not log raw session cookie values
- do not log credential secrets
- do not log sensitive profile details unless a future policy explicitly allows
  it

### Audit and Operational Support

Status: reusable audit baseline implemented / public artifact amendment SDD/DDD
and local implementation complete; committed staged verification passed; published verification pending / broader workflow adoption remains a gap.

Purpose:

- record security-relevant and user-operation events where a support or audit
  workflow exists
- support login failure troubleshooting without exposing credential state
- support future audit of provisioning and organization membership commands

Current support:

- `auth-10` defines auth-owned login failure audit records and opaque
  troubleshooting references
- `reference-core-03` defines the product-neutral audit envelope, structural
  validation, and replaceable recording port
- `organization-01` mentions auditable creation, but there is no complete audit
  workflow or audit storage model

Completed first auth-related slice:

- `auth-10` login failure audit / troubleshooting reference

Implemented reference-core baseline:

- `reference-core-03` reusable audit recording boundary; its public artifact
  amendment has locally verified implementation and TDD, with committed staged and published evidence pending.

Unknown / to be discovered:

- audit retention
- audit reader actor
- access policy
- audit lookup workflow

### Complete Login and Session Management

Status: partially supported / active auth development.

Already supported:

- password login through auth-owned credential verification
- opaque server-side session
- `ORCA_SESSION` cookie
- auth-owned session expiry coordination through
  `Orca-Session-Expires-At`
- protected command context from server-side session state
- login failure audit / troubleshooting reference
- logout
- session revocation

Planned / gap:

- credential setup
- password reset / credential recovery
- account disabled / suspended login checks
- current-user endpoint, if required by frontend workflow

External login options, planned / gap only:

- email-based login identifier support
- employee-id login identifier support
- Google / OAuth login
- SSO / OIDC login
- MFA, if explicitly adopted

Required boundaries:

- login identifier types must not expose personnel, role, organization, or
  profile meaning unless a future spec defines that mapping
- external login must not replace existing auth/session semantics without a
  migration workflow
- SSO / OIDC provider rules are unknown / to be discovered

### Account Lifecycle Management

Status: planned / gap.

Purpose:

- disable, suspend, reactivate, or otherwise restrict registered users when an
  account lifecycle workflow exists
- define how account state affects login, session use, and protected commands

Current support:

- user provisioning exists
- disabling, deleting, suspending, or reactivating users is explicitly outside
  existing auth slices

Unknown / to be discovered:

- disable versus delete policy
- session revocation after disable
- audit requirements
- who can manage account lifecycle

### Authorization and Role Management

Status: role boundaries supported / full role management gap.

Consumer direction selected on 2026-11-29: different embedded products own
their organization structures, membership, resource associations and permission
rules. They need not adopt Orca's existing group model. Reference-core-04
implements opt-in access decisions and conditional execution. Both consumer
policies passed in private staging. Organization administration and a shared
permission model remain outside the slice. The Core V1 logging and publication
gates remain open.

Already supported:

- `IT_ADMIN` auth system role for user provisioning
- `GroupAdmin` organization group role for membership invitation behavior
- separation between auth system roles and organization group roles

Planned / gap:

- auth system role assignment / revocation / listing
- organization role changes after membership creation
- resource-scoped permission decision boundary
- full permission model, if future workflows require it

Required boundary:

- do not introduce a generic RBAC framework before a concrete workflow requires
  it

### Cache and Performance

Status: planned / gap.

Purpose:

- optimize repeated lookup paths while preserving existing workflow behavior

Recommended first cache candidate:

- positive registered-user existence lookup cache for invitation workflows

Required safety boundaries:

- do not cache passwords
- do not cache credential secrets
- do not cache profile details
- do not cache role-detail payloads
- do not cache raw session cookie values
- require any future session lookup cache to preserve the logout and revocation
  behavior defined by `auth-11`
- avoid negative registered-user cache unless a stale-data rule is explicitly
  specified

### Observability and Runtime Health

Status: planned / gap.

Purpose:

- expose health, readiness, liveness, and metrics needed by a reference core
- support deployment and operational diagnostics

Current support:

- no explicit observability workflow is defined yet

Unknown / to be discovered:

- metrics backend
- deployment profile
- retention and alerting policy

### API Contract and Documentation

Status: planned / gap.

Purpose:

- publish API contracts that frontend and external clients can consume
- document stable error shapes after the error contract exists

Current support:

- specs document HTTP behavior in prose
- no OpenAPI contract exists yet

Required boundary:

- OpenAPI/API docs must follow specs and must not become the source of behavior
  truth ahead of SDD

### Frontend Reference Shell

Status: React reference implemented / Vue and Angular ports planned.

Purpose:

- show how a frontend consumes Orca's backend reference core
- demonstrate login and safe protected-session integration, with future
  protected product routes, organization commands, and broader stable error
  display

Current support:

- `frontend-01` specifies the login result shell behavior for React, Vue, and
  Angular.
- the React reference implementation is available under
  `orca_frontend/react/`
- `reference-core-02` provides the safe client diagnostic destination required
  by frontend-02
- `frontend-02` specifies client failure observability behavior for React, Vue,
  and Angular
- the React frontend-02 reference implementation is available under
  `orca_frontend/react/`
- `frontend-03` provides the reusable React login package, consumer composition,
  and bounded branding contract
- `auth-13` exposes the auth-owned session expiry coordination value consumed
  by the protected-session fixture lifecycle
- `frontend-04` provides the memory-only product-neutral React fixture
  protected session lifecycle
- `frontend-05` provides replaceable React login errors through the package root
- Vue and Angular ports remain planned

Planned / gap:

- protected product route
- refresh-time session restoration or inspection
- organization command console
- stable error display beyond the login shell
- Vue and Angular parity for the login result shell

Required boundary:

- frontend must not re-implement backend business rules
- frontend slices should live under the bounded context whose behavior they
  expose unless cross-context shell behavior is explicitly specified

Capabilities that should not be added unless a project workflow explicitly
adopts them:

- CRM domain workflows
- project management workflows
- notification center
- billing
- workflow engine
- approval engine
- custom role builder
- generic SaaS tenant platform

---

## Slice Derivation Rule

A future slice must be traceable to one of these:

- a user workflow gap
- an operational workflow gap
- an existing workflow protection need, such as reliability, auditability,
  performance, or supportability

A future slice must not be derived only from:

- a framework feature
- a database table idea
- an endpoint list
- a cache technology
- an AI-generated roadmap
- a generic enterprise checklist

If a slice cannot identify its workflow gap, it should not enter SDD.

---

## Unknown / To Be Discovered

The following must not be filled in by assumption:

- complete enterprise permission model
- production security framework choice
- first bootstrap IT admin creation
- full account lifecycle policy
- complete SSO / OIDC provider rules
- MFA requirement
- frontend application design
- CRM, project-management, or other business-domain workflows
- notification and delivery channels
- operational retention policies for logs and audit records
