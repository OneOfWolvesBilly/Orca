# Orca

## Consumer-owned Access Decision (2026-11-29)

[reference-core-04](docs/specs/reference-core/04-consumer-owned-access-decision.md)
specifies an opt-in boundary through which each embedded application supplies
its own organization/resource permission policy. Orca retains authentication
ownership and conditionally executes the checked operation. Existing group
rules remain unchanged and are not imposed on consuming products. SDD
and DDD are complete; pure Java value/gate tests and implementation pass locally.
Spring/HTTP and standalone development-artifact tests pass locally.
Committed staged and published access proof remain pending. This
is not a supported API in the existing staged artifact or a release claim.

## Current Staged Verification (2026-11-09)

Committed source `f60772e357ac5086ecd40d7b8bf3b2c194e445a8` now has private
staged artifact proof for `io.github.oneofwolvesbilly:orca:0.1.0` on Temurin
21.0.10+7, Spring Boot 4.0.1 and MariaDB 11.8.3. Two fresh-repository consumers
prove empty/current-schema startup; the expanded guarded consumer passes 21
tests, including A1-A5 and actual configuration failure cases. The report gate
repair passes 47 Python tests and 84 shell checks after two observed RED tests.
[Complete mapping, provenance, checksums and remaining gates](deploy/backend-artifact/evidence/2026-11-09-staged-audit-proof/README.md).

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
commit; local-main delivery remains separately gated before staging resumes. [Evidence and complete verification mapping](deploy/backend-artifact/evidence/2026-10-16-runtime-checkpoint/README.md)
record the exact source, runtime, remaining negative-proof gaps and reproducible
commands. Published retrieval and ORCA-OPS-01 remain open; Core V1 is not released.
This checkpoint supersedes earlier next-action statements, not their historical
results or evidence-level limits.


Orca is a portfolio-grade full-stack architecture showcase built around a
reusable authentication, session, audit, and logging core.

The project demonstrates how a product foundation can be specified, modeled,
tested, implemented, exposed through backend APIs, consumed by frontend clients,
backed by database migrations, and prepared for local and future cloud runtime
support.

Orca is not positioned as a production-ready identity platform. It is a
verifiable reference project: capabilities exist only when they are described by
authoritative specifications, reflected in derived design notes, covered by
tests, and implemented in the correct layer.

---

## What It Demonstrates

Orca is designed to show end-to-end engineering capability across:

* frontend UI and client behavior
* backend architecture across domain, application, infrastructure, and web
  layers
* authentication and server-side session workflows
* API error handling and safe client diagnostics
* audit and logging interface boundaries for future consuming products
* database schema ownership through migrations
* local runtime support with Docker and MariaDB direction
* cloud-oriented deployment boundaries without premature cloud coupling
* specification-first development with DDD and TDD discipline

The goal is not to collect framework features. The goal is to show how a
serious product core can grow from explicit behavior, tested boundaries, and
reviewable architectural decisions.

---

## Current Status

Orca is under active development. The current focus is not feature completeness,
but building a foundation where every behavior has an explicit specification,
every invariant is enforced in the correct layer, and every change can be
reasoned about without guessing.

Already supported by authoritative slices:

* auth-owned registered user identity
* password login with server-side sessions
* protected command actor context from the `ORCA_SESSION` cookie
* auth-owned login failure audit with an opaque troubleshooting reference
* logout and session revocation
* auth-owned client session expiry coordination for browser presentation
* embedded consumer auth and actor-context integration through a public Orca
  boundary
* organization group creation and invitation lifecycle commands
* stable API error contract for backend HTTP APIs
* safe client diagnostic ingestion and protected lookup
* reusable product-neutral audit recording boundary
* reusable React login composition with bounded consumer branding and
  [replaceable login errors](docs/specs/frontend/05-consumer-replaceable-react-login-error-presentation.md)
* React frontend login, client failure observability, and product-neutral
  protected session lifecycle reference
* local Docker Compose and MariaDB login runtime support

Planned or gap areas:

* account lifecycle checks
* credential setup, password reset, and recovery flows
* MFA, including future TOTP or QR-based authentication slices if specified
* future Passkey / WebAuthn support if specified
* structured application logging and correlation support
* broader frontend protected workflows
* production-oriented cloud deployment work

Planned capabilities are not implied to exist. They must enter through the same
SDD -> DDD -> TDD workflow before implementation.

### Current Release Milestone

Orca's first release milestone is the product-agnostic embedded Core MVP, also
named the Core V1 milestone. Its goal is to prove that a same-process Spring
Boot consumer can obtain a versioned Orca backend artifact and use the public
login, server-side session, authenticated-actor, error, audit, and bounded React
reference surfaces without copying Orca source or importing internal packages.

The baseline slices for embedded auth, stable errors, reusable audit recording,
React login composition, and the protected-session fixture are implemented.
The reference-core-03 / deployment-03 repair now specifies the exact supported
audit API and independent artifact consumer proof. Its implementation and local
verification now pass, including a real standalone consumer of the development
artifact. Committed staged verification and exact Java 21/MariaDB evidence now pass;
published retrieval remains pending. Development assembly is not release evidence.

Core V1 is not released: the audit delivery repair remains unfinished, safe
structured logging and correlation require their own authoritative slice, and
GitHub Packages delivery still requires explicitly authorized publication and
authenticated retrieval from a clean standalone consumer. Staged candidate
proof is separate from published-version evidence.

CogniRig is an intended consumer of this product-neutral boundary, not part of
Orca's release implementation. CogniRig-specific code and acceptance remain in
the CogniRig project and do not block the generic Orca Core V1 proof.

---

## Product Direction

The concrete product direction is a reusable authentication and session core for
Billy's current and future products.

Orca's authentication and session direction includes:

* registered user identity
* password authentication
* server-side sessions
* session validation and protected command context
* logout and session revocation
* account lifecycle checks
* TOTP, recovery codes, QR-based authentication, or Passkey / WebAuthn support
  when separately specified

Orca may also expose small, stable support APIs for cross-cutting operational
needs. A reusable audit boundary should define product-neutral interfaces and
record envelopes so consuming products can record their own events without Orca
owning those products' business semantics.

Consuming products own their product-specific events, metadata, storage choices,
and audit decisions. Orca must not centrally define events such as
`alarm.triggered`, `permission.revoked`, or `evidence.added`.

Application logging and audit recording remain separate concerns. Application
logs support diagnostics and operations. Audit records answer who acted, what
action occurred, when it occurred, which resource was affected, and what outcome
was recorded. Future slices must not expose passwords, raw session values,
credential secrets, recovery codes, private keys, or full authentication tokens
through logs, diagnostics, or audit metadata.

---

## Engineering Method

Orca follows a strict SDD -> DDD -> TDD workflow.

This is not a guideline. It is the way the project is developed:

1. Specification-Driven Development defines behavior first.
2. Domain-Driven Design derives model boundaries and rule placement from the
   specification.
3. Test-Driven Development protects behavior before implementation details
   settle.

If a behavior is not specified, it does not exist. If a rule is not testable, it
does not belong in the domain.

Specifications live under `docs/specs/<bounded-context>/` or an approved
support scope such as `docs/specs/reference-core/`, `docs/specs/frontend/`, or
`docs/specs/deployment/`. They are the authoritative source of truth.

Derived DDD notes live under `docs/ddd/<bounded-context>/` and
`docs/ddd/<support-scope>/`. They explain modeling decisions derived from specs
and must not introduce new behavior.

Behavior slices are scoped by bounded context or approved support scope:

```text
organization-01
auth-08
reference-core-02
frontend-01
deployment-01
```

Domain code must stay independent from Spring, JPA, database schemas, security
frameworks, and HTTP concerns. Cross-aggregate coordination belongs in the
application layer. Infrastructure remains an adapter, not the source of
business behavior.

---

## Repository Guide

```text
orca/
├─ docs/
│  ├─ specs/                 # Authoritative behavior specifications
│  ├─ ddd/                   # Derived design notes
│  ├─ product/               # Product / SA baseline and workflow maps
│  ├─ slice-map.md           # Derived slice index
│  ├─ constraints.md         # Non-negotiable engineering rules
│  └─ document-map.md        # Documentation authority and reading order
│
├─ orca_backend/
│  └─ src/main/java/io/github/oneofwolvesbilly/orca/
│     ├─ auth/
│     ├─ organization/
│     └─ referencecore/
│
├─ orca_frontend/
│  ├─ react/
│  ├─ vue/
│  └─ angular/
├─ deploy/
└─ README.md
```

Recommended reading order:

1. `docs/document-map.md` - document authority and structure
2. `docs/constraints.md` - non-negotiable engineering constraints
3. `docs/product/orca-sa-baseline.md` - product / SA baseline
4. `docs/product/workflow-map.md` - workflow support, gaps, and unknowns
5. `docs/product/capability-map.md` - workflow-derived capability map
6. `docs/product/slice-intake-gate.md` - gate for future slices
7. `docs/specs/<bounded-context>/` and approved `docs/specs/<support-scope>/`
8. `docs/ddd/<bounded-context>/` and approved `docs/ddd/<support-scope>/`
9. `docs/slice-map.md`

If a document cannot be placed in this order, it likely does not belong in the
repository.
