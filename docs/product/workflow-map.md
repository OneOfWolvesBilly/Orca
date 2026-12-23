# Orca Workflow Map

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


This document maps currently known end-to-end workflows to existing slices,
planned gaps, and unknowns.

It is a product / SA document. It does not introduce behavior. Authoritative
behavior remains in `docs/specs/<bounded-context>/*`.

---

## Status Legend

- Already supported: supported by completed authoritative specs.
- Planned / gap: suitable future work, but not implemented or not yet specified.
- Unknown / to be discovered: cannot be invented without product decision or
  future discovery.

---

## Workflow: User Provisioning / Identity Preparation

Status: partially supported.

Primary actor:

- IT Admin for admin-managed provisioning
- Target Person for provisioning verification

Supporting actor:

- Auth

Goal:

Prepare a person to become or be recognized as an Orca registered user without
mixing identity readiness with login, organization membership, or profile
behavior.

Preconditions:

- A bootstrap IT admin already exists.
- For verification, a provisioning verification request already exists and the
  target person has received the request id and verification code outside the
  slice.

Main success flow:

1. Auth owns registered user identity state.
2. An authenticated IT Admin provisions a regular registered user identity.
3. A target person confirms a provisioning verification request with an opaque
   request id and verification code.
4. Registered identity state becomes available to auth current-user-context
   checks and organization registered-user checks where specified.

Alternative / failure flows:

- Non-admin actor cannot provision users.
- Duplicate requested user id is rejected.
- Missing, blank, unknown, expired, already verified, or mismatched
  verification data is rejected without exposing which condition failed.
- Verification does not create login state, session state, or registered user
  identity by itself.

Currently supported slices:

- `auth-05` registered user identity integration
- `auth-06` admin-managed user provisioning
- `auth-07` provisioning identity verification

Known gaps:

- bootstrap IT admin lifecycle
- provisioning verification request initiation
- relationship between verified request and final identity provisioning
- credential setup after provisioning
- account disable / reactivate lifecycle

Explicit unknowns:

- personnel system source
- email, SMS, or other verification delivery channel
- approval workflow
- bulk import
- IT department or helpdesk model

---

## Workflow: Authentication and Session

Status: partially supported.

Primary actor:

- Registered User

Supporting actor:

- Auth
- HTTP auth boundary

Goal:

Allow a registered user to log in and allow protected commands to resolve one
authenticated actor from server-side session state.

Preconditions:

- A registered user identity exists.
- Auth-owned credential state can verify a login identifier and password.

Main success flow:

1. User submits login identifier and password to `POST /api/auth/login`.
2. Auth verifies credentials against auth-owned credential state.
3. Auth creates server-side session state for exactly one registered user.
4. Auth returns an opaque `ORCA_SESSION` cookie and the auth-owned session
   expiry coordination value.
5. A protected command request presents the cookie.
6. Auth resolves current user context from server-side session state.
7. Downstream protected command behavior receives the authenticated actor id.

Alternative / failure flows:

- Invalid login attempts return one indistinguishable failure response.
- Failed login creates no session and issues no cookie.
- Missing, blank, unknown, expired, invalid, or revoked session values reject
  protected commands as unauthenticated without revealing which condition failed.
- `X-User-Id` no longer establishes protected command context after `auth-09`.

Currently supported slices:

- `auth-01` establish authenticated user context
- `auth-02` HTTP current user context integration
- `auth-03` HTTP request current user context access
- `auth-04` protected HTTP command boundary mapping
- `auth-05` registered user identity integration
- `auth-08` password login with server-side session
- `auth-09` protected HTTP session context
- `auth-10` login failure audit
- `auth-11` logout and session revocation
- `auth-13` client session expiry coordination

Known gaps:

- credential setup and password reset / recovery
- account disable checks during login and session use
- current-user endpoint if required by frontend workflow
- Google / OAuth login
- SSO / OIDC login
- MFA

Explicit unknowns:

- production identity provider strategy
- MFA requirement
- session revocation retention and propagation rules
- login audit retention and access policy
- frontend session UX

---

## Workflow: Embedded Core Authentication Consumption

Status: embedded behavior and release tooling baseline implemented / public
audit artifact repair locally implemented and verified; committed staged/runtime proof passed; publication proof pending / Core V1
not released. Audit consumer proof, safe structured logging, GitHub Packages
publication and authenticated clean-consumer retrieval remain open gates.

Primary actor:

- Registered User

Supporting actors:

- Auth
- HTTP auth boundary
- Application developer embedding Orca Core
- Minimal Consumer Fixture

Goal:

Allow a same-process consuming application to reuse Orca login and server-side
session behavior and receive exactly one authenticated actor id for a
product-neutral protected command through an explicit public boundary.

Preconditions:

- Password login and server-side session behavior from `auth-08` exists.
- Protected session context from `auth-09` exists.
- Logout and session revocation from `auth-11` exists.
- Stable unauthenticated error behavior from `reference-core-01` exists.

Main success flow:

1. A registered user completes the existing Orca password login.
2. The browser presents the opaque `ORCA_SESSION` cookie to a protected
   consumer command.
3. Orca resolves the authenticated user only from auth-owned server-side
   session state.
4. Orca supplies one product-neutral authenticated actor id through the public
   embedded boundary.
5. The consumer command executes without reading the cookie or auth-owned
   persistence.

Alternative / failure flows:

- Missing, blank, malformed, unknown, expired, invalid, revoked, or multiple
  session cookies reject the command as unauthenticated without identifying the
  failed condition.
- `X-User-Id` cannot establish actor context.
- Rejection occurs before consumer behavior executes.
- Logout prevents the same session from executing the protected consumer
  command again.

Supported slice:

- `auth-12` embedded auth and actor-context integration.

Approved delivery support:

- `deployment-03` versioned backend artifact delivery specifies the Orca GitHub
  Packages Maven registry, the stable `io.github.oneofwolvesbilly:orca`
  coordinate family, compatibility evidence, and independent cross-project
  verification.

Core MVP / V1 alignment:

- `auth-12`, `reference-core-01`, `frontend-03`, and `frontend-04` provide
  implemented public-boundary and fixture outcomes.
- `reference-core-03` has an implemented audit envelope/port baseline; its
  owner-approved public artifact amendment is locally implemented and verified;
  committed staged verification passes; published verification remains pending.
- `deployment-03` verified auth, migrations, audit and reference-core-04
  access behavior in private staging. Published retrieval remains pending.
- `ORCA-OPS-01` safe structured logging and correlation remains a separate
  behavior gate requiring intake and sequencing before the final V1 candidate.
- Explicitly authorized GitHub Packages publication and authenticated retrieval
  by a clean standalone consumer are the remaining external release gates.
- CogniRig is an intended consumer, but its product-specific integration is not
  an Orca Core V1 completion dependency.

Known gaps:

- published proof of the staged-verified public
  audit contract in reference-core-03 / deployment-03;
- separately authorized GitHub Packages publication and exact authenticated
  package retrieval proof;
- safe structured logging and correlation through an authoritative slice.

Completed delivery support:

- `frontend-03` reusable React consumer login composition and branding
- `frontend-04` React fixture protected session lifecycle

Explicit unknowns:

- first unused public release version and the combinations that its release
  verification matrix can support
- non-Spring consumer integration
- separately deployed Core integration
- cross-product authentication, which is not part of the embedded MVP

---

## Workflow: Consumer-owned Access Decision

Status: reference-core-04 Approved / Implemented. Both policy hosts passed
on the private staged candidate.

An authenticated consumer user invokes a protected operation. The host obtains
the actor through auth-12, supplies its own AccessPolicy, and executes the
operation through the opt-in access gate. Only ALLOW executes the operation;
DENY, invalid inputs and policy failure never do. The consumer owns scope,
membership, resource association and action meaning. Two synthetic hosts prove
different rules without importing Orca organization internals. No organization
CRUD, policy storage, audit or logging is added. Existing auth-only handlers
retain their behavior. See
[reference-core-04](../specs/reference-core/04-consumer-owned-access-decision.md)
for the exact failure set and public API.

## Workflow: Organization Membership

The existing organization workflow retains its own group rules. It is not the
organization model required of every embedded consumer.

Status: partially supported.

Primary actors:

- Registered User
- Authenticated User
- GroupAdmin
- Invitee

Supporting actors:

- Organization
- Auth registered-user source
- HTTP auth boundary

Goal:

Allow authenticated users to create groups and manage membership through
registered-user invitations.

Preconditions:

- Actor is authenticated for protected HTTP commands.
- Invitee is a registered user where invitation behavior requires it.
- Group exists for invitation lifecycle operations after group creation.

Main success flow:

1. A registered authenticated user creates a group and becomes GroupAdmin.
2. GroupAdmin invites a registered user with an intended group role.
3. Invitee accepts the invitation and becomes a GroupMember, or rejects it.
4. GroupAdmin may revoke a pending invitation.
5. Organization persists group and invitation state consistently.
6. HTTP endpoints expose the existing commands without adding new domain rules.

Alternative / failure flows:

- Unauthenticated protected command is rejected.
- Non-GroupAdmin cannot invite or revoke.
- Non-invitee cannot accept or reject an invitation.
- Unknown group or invitation is rejected or not found.
- Duplicate pending invitations and invitations for existing members are
  rejected.

Currently supported slices:

- `organization-01` create group
- `organization-02` invite member
- `organization-03` accept invitation
- `organization-04` reject invitation
- `organization-05` revoke invitation
- `organization-06` application integration
- `organization-07` persistence integration
- `organization-08` web API integration
- `auth-05` registered user identity integration
- `auth-09` protected HTTP session context

Known gaps:

- list groups, members, or invitations
- invitation notification delivery
- invitation expiration
- reinvite policy
- role changes after membership creation
- frontend organization command surface

Explicit unknowns:

- group hierarchy
- tenant model
- cross-group transfer
- non-registered user invitation by email
- membership reporting

---

## Workflow: Login Failure Support / Audit

Status: partially supported.

Primary actor:

- Login user whose failed attempt receives a safe reference
- Unknown support or operator actor, if a future audit lookup workflow is
  specified

Supporting actor:

- Auth
- Auth-owned login failure audit state

Goal:

Support secure troubleshooting of login failures without exposing credential,
registered-user, personnel, role, organization, or failure-reason details to the
client.

Preconditions:

- Password login behavior from `auth-08` exists.
- Login failure responses remain indistinguishable to the client.

Main success flow:

1. Login user submits a login identifier and password to
   `POST /api/auth/login`.
2. Auth rejects the login attempt without creating a session or issuing an
   `ORCA_SESSION` cookie.
3. Auth creates an auth-owned server-side login failure audit record.
4. Auth returns an indistinguishable failed login response containing an opaque
   login failure reference id.
5. Audit details beyond the opaque reference remain server-side.

Alternative / failure flows:

- Missing input, blank input, unknown identifier, wrong password, invalid
  credential state, invalid registered-user state, invalid account state, no
  authenticated user result, and ambiguous authenticated user results all remain
  indistinguishable to the client.
- Successful login creates no login failure audit record and returns no login
  failure reference.
- Login failure audit does not define support lookup, query, retention, or
  access-policy behavior.

Currently supported slices:

- `auth-10` login failure audit
- `auth-08` password login with server-side session
- `auth-09` protected HTTP session context

Known gaps:

- support lookup workflow
- audit retention and access rules
- broader log/audit safety rules beyond login failure audit

Explicit unknowns:

- who can inspect login audit
- retention period
- whether audit is stored with application logs or a separate audit store
- privacy and security policy

---

## Workflow: Error and Exception Handling

Status: partially supported.

Primary actor:

- API client
- Developer or operator consuming logs and diagnostics

Supporting actor:

- Web adapter
- Application exception mapper

Goal:

Provide stable error responses to clients and safe diagnostic information to
operators without leaking sensitive data.

Preconditions:

- Existing HTTP endpoints and application errors exist.

Main success flow:

1. An API client submits a request to an existing Orca HTTP workflow.
2. A validation, authentication, authorization, not-found, application,
   framework-level, or unexpected failure occurs.
3. The web boundary returns the `reference-core-01` stable API error response.
4. The client handles the failure by stable status and coarse error code without
   parsing exception messages.
5. Sensitive and internal failure details remain server-side.
6. Existing organization command failures carry organization-owned typed
   application meaning to the reference-core HTTP translator; reference-core
   does not inspect organization domain errors or exception messages.

Currently supported slices:

- `reference-core-01` specifies and implements the stable API error contract.
- Existing web specs define endpoint-level error expectations.
- `organization-06` and `organization-08` define the typed organization
  failure boundary and exact HTTP classification matrix for existing commands.

Known gaps:

- correlation id in error responses
- structured logging and operator diagnostics

Explicit unknowns:

- localization
- complete public error code taxonomy
- generic troubleshooting reference
- response timestamp and path fields
- frontend error display requirements

---

## Workflow: Logging, Observability, and Operations

Status: client diagnostics foundation implemented / broader workflow remains a
gap.

Primary actor:

- Developer or operator

Supporting actor:

- Application runtime
- Client application
- Backend client diagnostics store
- Logging / metrics backend, if adopted

Goal:

Make Orca supportable as an enterprise application reference core through safe
logs, correlation, health, readiness, liveness, and metrics.

Preconditions:

- Existing backend application runtime exists.
- `reference-core-01` stable API error contract exists.
- Authenticated `IT_ADMIN` role checks exist.

Main success flow:

1. A client submits one allowlisted client diagnostic record.
2. Reference-core assigns an opaque client failure reference and server
   timestamp.
3. The record is persisted before the reference is returned.
4. An authenticated `IT_ADMIN` looks up the safe record by exact reference.
5. A caller may submit a product-neutral audit record through the reusable
   audit boundary defined by `reference-core-03`.

Currently supported slices:

- `auth-10` supports auth-owned login failure audit.
- `frontend-02` supports client-side login failure classification and safe
  diagnostic submission.

Currently supported reference-core foundation:

- `reference-core-02` client diagnostics foundation.
- `reference-core-03` reusable audit recording boundary.

Known gaps:

- structured logs
- correlation / request id propagation
- diagnostic retention and cleanup
- safe logging rules for auth/session data
- audit storage adapters and workflow-specific audit emission
- health, readiness, and liveness endpoints
- metrics
- operational documentation

Explicit unknowns:

- general application logging backend
- audit retention and access policy
- audit reader actor
- audit storage adapter choice
- metrics backend
- retention policy
- deployment environment

---

## Workflow: Reusable Audit Recording Boundary

Status: reusable baseline and public artifact repair locally implemented and verified;
committed staged proof passed; published proof pending / workflow-specific emission not yet adopted.

Primary actor:

- Application developer integrating an Orca or consuming-product workflow with
  audit recording

Supporting actors:

- Reference-core audit boundary
- Consuming product audit mapper
- Audit recorder implementation, if supplied by an application

Goal:

Allow Orca workflows and consuming products to record product-neutral audit
records through a stable boundary without Orca owning consuming-product event
semantics or requiring centralized Orca audit storage.

Preconditions:

- Existing auth, organization, or consuming-product workflow decides that an
  action should be auditable.
- The workflow can map its own typed event or command result to the
  product-neutral audit envelope.

Main success flow:

1. The workflow produces a typed event or command result outside reference-core.
2. The workflow-owned mapper applies its event and outcome identifiers, actor
   representation, metadata allowlist, and sensitive-data exclusions.
3. The mapper creates a product-neutral audit record envelope.
4. Reference-core validates only the common structural rules of that envelope.
5. The configured recorder receives the structurally valid audit record.
6. The recorder implementation decides storage or transport outside the core
   API.

Alternative / failure flows:

- Missing required audit fields are rejected before recording.
- A workflow-owned typed mapper prevents fields or values that its workflow
  specification does not authorize from entering the common envelope.
- Recorder implementation failure remains observable to the calling workflow;
  policy selection belongs to a future workflow-specific audit-emission slice,
  not to one global rule in the core API.

Implemented boundary baseline:

- `reference-core-03` reusable audit recording boundary.

Public artifact repair:

- An independent Spring Boot consumer uses the seven exact owner-approved
  audit types from a versioned artifact, a consumer-owned typed mapper and
  consumer-provided recorder without copied source or unsupported dependencies.
- Reference-core-03 owns the API and preserved validation/failure/safety rules;
  deployment-03 owns independent artifact proof. Local TDD/implementation and
  development-artifact verification pass; committed staged verification passes; published verification remains open.
- No auth/organization audit adoption or logging/correlation is included.

Known gaps:

- published public audit consumption; staged consumption now passes;
- storage adapters
- workflow-specific audit emission from auth or organization commands
- audit lookup, retention, and access policy

Explicit unknowns:

- audit reader actor
- retention period
- fail-open versus fail-closed policy per event
- production storage or transport choice

---

## Workflow: Performance Cache for Existing Lookups

Status: planned / gap.

Primary actor:

- GroupAdmin using invitation workflow
- Application operator concerned with repeated lookup load

Supporting actor:

- Auth registered-user source
- Organization invitation workflow

Goal:

Improve repeated registered-user existence checks without changing invitation
behavior or caching sensitive profile, credential, password, role, or session
details.

Preconditions:

- Auth owns registered user identity state.
- Organization asks auth whether an invitee user id is registered.

Main success flow:

Not yet specified.

Currently supported slices:

- No cache behavior.
- Existing lookup dependency is supported by `auth-05`, `organization-02`,
  `organization-06`, and `organization-08`.

Known gaps:

- positive registered-user existence lookup cache
- cache miss fallback to authoritative auth-owned source
- cache invalidation/update after provisioning
- explicit no-negative-cache or very-short-negative-cache rule

Explicit unknowns:

- local cache versus shared cache
- TTL
- cache provider
- multi-instance deployment needs

---

## Workflow: Frontend Reference Shell

Status: React reference implemented / Vue and Angular ports planned.

Primary actor:

- Registered User
- GroupAdmin
- Invitee

Supporting actor:

- Frontend application shell
- Backend API

Goal:

Demonstrate how a client consumes Orca's backend reference core without
re-implementing business rules.

Preconditions:

- Login/session and organization command APIs exist.
- Stable API error contract is implemented by `reference-core-01`.

Main success flow:

1. A registered user opens the frontend login shell.
2. The user submits a login identifier and password.
3. The frontend submits the existing backend password login request.
4. The frontend shows a safe login success result or a stable login rejection
   result.
5. Login rejection displays the opaque `loginFailureReferenceId`.
6. A React consumer may reuse the login behavior through the supported public
   package with bounded branding. On failure, Orca resolves safe copy
   after classification and presents one alert inline or at the consumer's
   target. Consumers may replace the copy and renderer independently.
   The code, eligible reference and attribution remain visible.
7. The product-neutral React fixture may coordinate a memory-only protected
   session presentation from the auth-owned expiry value, invoke the fixture
   command, and use the existing logout behavior.
8. Protected product routes, refresh restoration, and organization command UI
   remain outside the implemented frontend baseline.

Currently supported slices:

- `frontend-01` React frontend login result shell
- `frontend-02` React client failure observability
- `frontend-03` React consumer login composition and branding
- `frontend-04` React fixture protected session lifecycle
- [`frontend-05`](../specs/frontend/05-consumer-replaceable-react-login-error-presentation.md) consumer-replaceable React login errors
- `reference-core-02` client diagnostics foundation
- `auth-12` embedded protected actor-context integration
- `auth-13` client session expiry coordination

Planned framework ports:

- `frontend-01` Vue implementation
- `frontend-01` Angular implementation

Known gaps:

- protected product route and refresh-time session restoration
- organization command console
- non-login API error display beyond the login shell
- frontend terminology aligned with backend domain terms
- Vue and Angular parity for the login result shell

Explicit unknowns:

- design system
- route structure
- state management approach
- whether frontend should include admin provisioning screens
- Vue and Angular framework-specific tooling
