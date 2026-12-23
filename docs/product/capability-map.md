# Orca Capability Map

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


This document derives capability groups from product workflows and current
development state.

It is not a feature checklist and must not invent capabilities from technology
categories alone. A capability belongs here only when it supports a known
workflow, planned workflow gap, or existing workflow protection need.

---

## How To Read This Map

This map is organized by Orca's development posture, not by a generic enterprise
capability dependency list.

Current posture:

1. Orca is a full-stack architecture showcase built around a reusable
   authentication, session, audit, and logging core.
2. Organization membership is a completed backend workflow baseline.
3. Auth is the active backend development track.
4. Frontend, deployment, and cross-cutting reference-core capabilities
   demonstrate full-stack product engineering around those workflows.
5. Cross-cutting reference-core capabilities come after those baselines and
   protect or expose existing workflows.

This ordering keeps future work clear:

- organization slices are completed and should not be reopened unless a new
  workflow gap explicitly changes organization behavior
- auth is implemented through `auth-13` and may continue only from another
  workflow gap that passes slice intake
- logging, audit, exception handling, cache, API documentation, frontend shell,
  and deployment support are support capabilities, not organization or auth
  domain behavior

---

## Core MVP / V1 Release Milestone

Development status: defined / not released.

The first release milestone is the product-agnostic embedded Core proof. It
collects existing capabilities without turning every planned capability into a
V1 requirement.

Implemented milestone baselines:

- `auth-12` embedded auth and authenticated actor API;
- `reference-core-01` stable public error contract;
- `reference-core-03` product-neutral audit envelope and recording port
  (local implementation and standalone development-artifact proof pass; staged proof passed; published proof pending);
- `frontend-03` reusable React login composition and branding;
- `frontend-04` product-neutral protected-session fixture lifecycle; and
- `deployment-03` release tooling, artifact assembly and isolated staged
  auth/migration verification; final release compatibility evidence remains
  pending.

Open milestone capabilities and release proof:

- the coordinated reference-core-03 / deployment-03 public audit repair:
  implementation and TDD locally verified; committed staged/runtime proof passes; published standalone proof remains pending;
- one intake-approved `ORCA-OPS-01` outcome for safe structured logging and
  correlation in the Minimal Consumer Fixture flow;
- one explicitly authorized GitHub Packages publication of an unused exact
  release version; and
- authenticated retrieval and verification by a clean standalone consumer.

Broader audit adoption, cross-context architecture hardening, runtime health,
credential and account lifecycle, external identity, session renewal,
Vue/Angular parity, production cloud deployment, and CogniRig-specific
integration remain outside this milestone.

---

## Track 1: Completed Organization Baseline

Development status: completed baseline / currently stable.

This track records what Orca already supports for organization membership. It is
listed first because organization was the first completed workflow area.

### Capability Group: Group Membership Lifecycle

Related workflow:

- Organization Membership

Existing slices:

- `organization-01`
- `organization-02`
- `organization-03`
- `organization-04`
- `organization-05`
- `organization-06`
- `organization-07`
- `organization-08`

Existing capabilities:

- create group
- invite registered user
- accept invitation
- reject invitation
- revoke invitation
- persist group and invitation state
- expose the completed commands through HTTP

Missing capabilities / possible future slices:

- list groups
- list group members
- list pending invitations
- invitation notification delivery
- invitation expiration
- reinvite policy
- membership role changes

Sequencing notes:

- These missing items should not be treated as automatic next work.
- A new organization slice should enter SDD only when a concrete organization
  workflow gap is selected.
- Query/read slices should identify the user workflow that needs the read model.

### Capability Group: Organization Role Boundary

Related workflow:

- Organization Membership

Existing slices:

- `organization-01` through `organization-08`

Existing capabilities:

- group-scoped `GroupAdmin` role
- member role from group creation and invitation acceptance
- permission checks for invite, accept, reject, and revoke invitation commands
- separation between organization group roles and auth system roles

Missing capabilities / possible future slices:

- organization role change after membership creation
- group role listing
- role delegation policy

Sequencing notes:

- Do not add generic role management from this gap alone.
- Future role work must name the actor, resource, and operation it protects.

---

## Track 2: Active Auth Development

Development status: active / expected to continue.

This track records the identity and access capabilities already implemented by
auth and the auth gaps that are reasonable candidates for future `auth-*`
slices.

### Capability Group: Identity Registry and Provisioning

Related workflow:

- User Provisioning / Identity Preparation

Existing slices:

- `auth-05`
- `auth-06`
- `auth-07`

Existing capabilities:

- auth-owned registered user identity source
- registered-user existence checks for auth and organization
- IT admin-managed regular user provisioning
- provisioning verification confirmation
- separation between `IT_ADMIN` auth system role and organization group roles

Missing capabilities / possible future slices:

- bootstrap IT admin lifecycle
- provisioning verification request initiation
- verified request completion into identity provisioning
- credential setup after provisioning
- account disable / reactivation lifecycle

Sequencing notes:

- Credential setup should not be derived until the provisioning workflow decides
  how a newly provisioned user receives or creates credentials.
- Account disable should define how disabled accounts affect login, sessions,
  and organization operations.

### Capability Group: Authentication and Session

Related workflow:

- Authentication and Session

Existing slices:

- `auth-01`
- `auth-02`
- `auth-03`
- `auth-04`
- `auth-05`
- `auth-08`
- `auth-09`
- `auth-10`
- `auth-11`
- `auth-13`

Embedded integration slice:

- `auth-12` embedded auth and actor-context integration

Existing capabilities:

- current user context
- protected HTTP command boundary
- password login
- opaque server-side session
- session-backed actor context for protected commands
- login failure audit and opaque troubleshooting reference
- logout and session revocation
- auth-owned client session expiry coordination value

Embedded integration capabilities:

- explicit embedded auth entry point for a same-process consumer
- product-neutral protected consumer command declaration
- public authenticated actor value resolved from Orca session state
- Minimal Consumer Fixture contract proof through a normal build dependency

Missing capabilities / possible future slices:

- credential setup
- password reset / credential recovery
- current-user endpoint, if needed by frontend workflow
- Google / OAuth login
- SSO / OIDC login
- MFA, if explicitly adopted

Sequencing notes:

- `auth-10` covers login failure audit/reference without defining support
  lookup, retention, or audit-reader access policy.
- `auth-11` defines logout and session revocation semantics that any future
  session cache must preserve.
- External login should come after internal auth/session semantics are stable.
- `auth-12` must reuse auth-08, auth-09, and auth-11 behavior without exposing
  session persistence or introducing product authorization rules.
- `auth-13` exposes the existing session expiry only as a client coordination
  upper bound and does not change session validity.
- The fixture must remain product-neutral and must not rely on Orca internal
  infrastructure packages.

### Capability Group: Auth System Role Boundary

Related workflow:

- User Provisioning / Identity Preparation
- Authentication and Session

Existing slices:

- `auth-06`

Existing capabilities:

- `IT_ADMIN` as an auth-owned system role
- `IT_ADMIN` authorizes auth user provisioning only
- regular provisioned users do not receive system roles by default

Missing capabilities / possible future slices:

- auth system role assignment
- auth system role revocation
- auth system role listing
- disabled/suspended user policy

Sequencing notes:

- Do not introduce a generic RBAC framework before a workflow needs it.
- Future auth role slices should start from a concrete protected operation and
  explain which actor is allowed to do it.

---

## Track 3: Cross-Cutting Reference Core

Development status: implemented baselines / specified and planned gaps.

### Selected Slice: Consumer-owned Access Decision

`reference-core-04` is implemented and verified in private staging.

Its single outcome is conditional execution of a
protected consumer operation using that host's policy. Auth owns actor
identity; each consumer owns organization membership, resource association
and action rules. No shared group model, policy store or role builder is
introduced. The exact new access API and independent consumer proof are
verified against the same four components in two clean builds. Existing
organization and auth-only behavior remain unchanged. This work does not close OPS or the
publication gates.

These capabilities are not organization or auth domain behavior. They are
shared reference-core capabilities that make existing and future workflows
stable, supportable, observable, and frontend-consumable.

They should be developed after the relevant predecessor workflow exists.

### Capability Group: Error and Exception Contract

Related workflows:

- Error and Exception Handling
- Frontend Reference Shell
- all HTTP workflows

Existing slices:

- `reference-core-01` stable API error contract is implemented.
- Existing web specs contain endpoint-specific error expectations.

Existing capabilities:

- limited endpoint-level error mapping in current specs
- authoritative stable API error response shape and safety boundary
- global HTTP exception boundary for current auth, organization, and framework
  failure categories
- organization-owned typed application failure meaning translated by
  reference-core without exception-message classification

Missing capabilities / possible future slices:

- correlation id exposure in error responses
- future conflict mappings only when an authoritative endpoint spec requires
  them

Sequencing notes:

- `reference-core-01` is complete and available as a predecessor for serious
  frontend shell work.
- It must not expose sensitive auth/session failure details.
- It should preserve existing endpoint behavior unless a spec changes it.

### Capability Group: Logging, Audit, and Observability

Related workflows:

- Login Failure Support / Audit
- Logging, Observability, and Operations
- all protected command workflows

Existing slices:

- `auth-10` for login failure audit/reference.
- `reference-core-02` client diagnostics foundation is implemented.
- `reference-core-03` reusable audit baseline is implemented; public artifact
  amendment implementation and TDD are locally verified; committed staged proof passes; published proof remains pending.
- No dedicated general application logging or observability slice.

Existing capabilities:

- auth-owned login failure audit records
- opaque login failure troubleshooting references
- login failure audit safety rules that forbid password, raw credential secret,
  and raw session cookie value storage

Implemented foundation:

- database-backed allowlisted client diagnostic records
- opaque client failure references returned only after persistence
- exact-reference diagnostic lookup restricted to `IT_ADMIN`
- separation between auth-owned login failure references and reference-core
  client failure references
- product-neutral audit recording port and envelope
- common structural constraints for immutable string audit metadata
- consuming-workflow ownership of event definitions, metadata allowlists,
  sensitive-data exclusions, and typed mapper tests
- no centralized Orca audit database requirement

Missing capabilities / possible future slices:

- structured application logging
- correlation / request id propagation
- diagnostic retention and cleanup
- safe logging policy for auth inputs, cookies, and credentials
- workflow-specific audit emission for provisioning and organization membership
  commands
- audit storage adapters and event-specific failure policies
- health, readiness, liveness, and metrics

Sequencing notes:

- Login failure audit is covered by the active auth track.
- `reference-core-02` is available before frontend behavior displays a
  queryable client failure reference.
- `reference-core-03` establishes the reusable audit baseline before auth or
  organization workflows are migrated to it. The public artifact repair is
  separate from that deferred workflow adoption.
- Logging/correlation needs a separate intake and sequencing decision before
  the final V1 candidate; it is not an audit repair predecessor.
- General logging and observability are cross-cutting support capabilities.
- Logs and audit must not store passwords, raw session cookie values, or
  credential secrets.
- A logging slice should not reopen organization behavior just because
  organization commands are audit/log sources.
- Orca must not define consuming-product event catalogs such as alarm,
  entitlement, or evidence events.

### Capability Group: Performance and Cache

Related workflows:

- Performance Cache for Existing Lookups
- Organization Membership
- User Provisioning / Identity Preparation

Existing slices:

- No dedicated cache slice.

Existing capabilities:

- repeated registered-user existence lookup path exists through auth and
  organization integration

Missing capabilities / possible future slices:

- positive registered-user existence lookup cache
- cache invalidation/update after user provisioning
- provider-neutral cache boundary
- cache safety documentation for local versus shared cache

Sequencing notes:

- Do not cache passwords, credentials, profile details, role details, or raw
  session values.
- Any future session lookup cache must preserve the logout and revocation
  semantics defined by `auth-11`.
- Positive registered-user existence cache is a safer first cache slice than
  session cache.
- Cache work is an infrastructure optimization and must preserve existing
  workflow behavior.

### Capability Group: API Contract and Documentation

Related workflows:

- Error and Exception Handling
- Frontend Reference Shell
- all HTTP workflows

Existing slices:

- Current specs document endpoint behavior, but no OpenAPI contract exists.

Existing capabilities:

- human-readable HTTP contracts in specs

Missing capabilities / possible future slices:

- OpenAPI generation or maintained API docs
- API versioning policy, if needed
- frontend-consumable error schema docs

Sequencing notes:

- API docs should follow stable behavior and error contracts.
- API docs must not become the source of behavior truth ahead of specs.

### Capability Group: Frontend Reference Shell

Related workflow:

- Frontend Reference Shell

Existing slices:

- `frontend-01` React frontend login result shell
- `frontend-02` React client failure observability
- `frontend-03` React consumer login composition and branding
- `frontend-04` React fixture protected session lifecycle
- [`frontend-05`](../specs/frontend/05-consumer-replaceable-react-login-error-presentation.md) consumer-replaceable React login errors
- `reference-core-02` client diagnostics foundation
- `auth-12` embedded protected actor-context integration
- `auth-13` client session expiry coordination

Existing capabilities:

- browser-operated React login shell
- stable login success and rejection display
- safe `loginFailureReferenceId` presentation
- reusable product presentation inputs
- framework-local client error catalog and unified error presentation
- safe client failure classification and diagnostic submission
- optional `clientFailureReferenceId` presentation after persistence
- supported React package-root login composition
- bounded consumer branding with mandatory Orca attribution
- optional login error copy, renderer and placement with safe fallback
  and unchanged classification and diagnostic rules
- memory-only product-neutral protected fixture session lifecycle
- explicit protected fixture command and logout presentation

Planned framework ports:

- `frontend-01` Vue implementation
- `frontend-01` Angular implementation

Missing capabilities / possible future slices:

- protected product route and refresh-time session restoration
- organization command console
- non-login error display beyond the login shell
- Vue and Angular frontend-02 ports
- possibly admin provisioning screens, if the workflow is adopted
- Vue and Angular parity for the login result shell

Sequencing notes:

- `reference-core-01` is an implemented predecessor for stable frontend error
  handling.
- Frontend must not re-implement business rules.
- Frontend slices should live under the bounded context whose behavior they
  expose unless cross-context shell behavior is explicitly specified.

### Capability Group: Backend Artifact Delivery

Related workflow:

- Embedded Core Authentication Consumption

Approved slice:

- `deployment-03` versioned backend artifact delivery

Existing predecessor capabilities:

- `auth-12` public embedded-auth entry point, protected-command declaration,
  and authenticated actor value
- repository-local Maven reactor dependency and Minimal Consumer Fixture proof
- `deployment-02` MariaDB and Flyway runtime proof

Approved delivery capability:

- GitHub Packages as the repository-associated Maven distribution boundary
- stable `io.github.oneofwolvesbilly:orca` coordinate family
- exact immutable release versions and version-specific compatibility evidence
- independent consumer verification without copied source or internal imports

Implementation gaps:

- public audit implementation and exact API/dependency guards now pass locally;
  committed staged/runtime A1-A5 proof passes; published artifact proof remains pending;
- separately authorized GitHub Packages publication
- exact authenticated package-coordinate retrieval from GitHub Packages
- exact Java 21 and resolved MariaDB 11 verification evidence for the first
  published compatibility claim

Implemented locally:

- release-profile POM metadata, flattened consumer POM, sources, Javadoc, and
  ordinary backend JAR assembly
- immutable semantic-version validation and required compatibility inputs
- explicit GitHub Packages Maven profile using external server id `github`
- clean-repository standalone consumer verification against a staged Maven
  repository, including embedded auth and packaged migration behavior

Sequencing notes:

- deployment owns delivery evidence but does not own packaged business rules.
- TDD preceded the baseline release implementation and is green. This is not
  the audit amendment proof. The repair now has separate GREEN tests and a
  real development-artifact consumer result; release evidence remains pending.
- GitHub package upload and publication require separate user authorization and
  are not implied by implementation approval.
- Frontend/npm delivery remains a separate outcome.

---

## Cross-Track Dependency Notes

- Organization is stable enough to serve as a workflow source for logging,
  audit, API docs, and frontend shell.
- Auth remains active and may produce predecessor slices for logging, audit,
  cache, frontend, and external login capabilities.
- Cross-cutting support slices should say which completed or active workflow
  they protect.
- A cross-cutting slice must not silently add domain behavior to organization
  or auth.
- Consuming products remain responsible for product-specific audit event
  meaning, metadata, and storage decisions.

---

## Excluded From Current Core Baseline

These are not current Orca capabilities and should not be added without a new
product decision:

- CRM customer workflows
- project management workflows
- billing
- notification center
- workflow engine
- approval engine
- custom role builder
- generic multi-tenant SaaS platform
