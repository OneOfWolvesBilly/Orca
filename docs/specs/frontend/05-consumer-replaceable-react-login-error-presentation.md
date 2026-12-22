# Frontend 05 - Consumer-replaceable React login error presentation

Status: Approved / Implemented.

## Scope and outcome

On 2026-12-18 the user selected ORCA-ERROR-PRESENTATION-01 ahead of the
unfinished reference-core-04 integration. Baseline
5a1d04a excludes the separate uncommitted password controls.

Frontend Reference Shell / Error and Exception Handling. A React developer
can keep Orca's default login error or replace its entire region and place
it outside the login card. A user receives a readable, safe explanation
and the same applicable support reference in either composition. The host
does not copy login code or implement failure classification.

## Dependency ownership

| Responsibility | Owner and implemented predecessor | Allowed boundary and baseline evidence |
| --- | --- | --- |
| Login decision and opaque audit reference | auth-08/10 | POST /api/auth/login, PasswordLoginWebIntegrationTest |
| HTTP error translation | reference-core-01 | status, code, message and loginFailureReferenceId where applicable, StableApiErrorContractIntegrationTest |
| Diagnostic persistence | reference-core-02 | POST /api/client-diagnostics, ClientDiagnosticWebIntegrationTest |
| Classification, submission and reference selection | frontend-01/02 | existing package handling only, App.test.tsx and clientDiagnostics.test.ts |
| Composition and attribution | frontend-03 | package root, PublicPackageContract and ConsumerFixtureContract tests |
| Session compatibility | frontend-04 and auth-09/11/12/13 | existing expiry callback and logout contract, OrcaSessionCoordinationContract and FixtureSessionLifecycle tests |

This frontend support slice owns the new presentation contract. Consumers
own their trusted React code, copy, layout and assets. No provider service,
access policy, new role or persistence is required. Baseline evidence does
not establish conformance to this slice.

## Public contract

Only the root of `@oneofwolvesbilly/orca-react-login` is supported.
`OrcaLoginProps.errorPresentation?: OrcaLoginErrorOptions` is independent of
branding and session coordination. The root also exports the types
`OrcaLoginErrorKey`, `OrcaLoginErrorContent` and `OrcaLoginErrorView`.
Existing uses remain valid.
No internal component, catalog, parser, adapter or CSS import is required.

- The independent options are `overrides` keyed by messageKey, synchronous
  `source(key)`, synchronous `render(view)` returning a React element or
  null, and a host-owned `target` (HTMLElement or null).
- The renderer receives a read-only snapshot of the visible code, messageKey,
  resolved title and ordered text paragraphs, and at most one support
  reference with its original label and opaque value. It receives no raw
  response, status, diagnostic category, session metadata or form data.
- The renderer returns the whole visual error region. No Orca error frame,
  heading, background, logo or spacing is forced around custom output.
  The consumer controls its logo, images, background, container and layout.
  The default renderer remains available by omitting the replacement.

### Stable keys and content

Select a key only after existing login classification. The HTTP field is
still `code`. A key identifies copy, never a business decision. These keys
must remain stable across wording, branding and layout changes.

| Login result | messageKey | Orca default body |
| --- | --- | --- |
| 401 LOGIN_REJECTED | `login.rejected` | Safe backend message |
| Other stable API error, including a previously unseen code accepted by the adapter | `login.apiError` | Safe backend message |
| Frontend REQUEST_UNAVAILABLE, including unusable opted-in expiry | `login.requestUnavailable` | We could not complete the login request. Please try again. |

The default title is “Login request was not completed”. For an unavailable
mapping or unusable default text, use the local request-unavailable text
without changing the original result, code or valid reference. Never use
an arbitrary incoming string as a lookup key. Never display the key as copy.

For each error, use the first valid complete content value in this order:
explicit override, configured source, Orca default. A value contains a
nonblank primitive string title and a nonempty ordered list of nonblank
primitive string paragraphs. Validate the whole value before use. Render
text literally, never as HTML, scripts, links or asset instructions.
A host can supply already available content from its own system. No network
request, asynchronous resolution or locale selection is required of Orca.

### Placement, accessibility and recovery

With no target, render at the existing result position. A valid target
is a dedicated, connected host element in the same document. With a target,
render there only, including when using default content or default rendering.
If the target is invalid, shared ambiguously or removed, use the original
position without displacing another instance. A new attempt, accepted login
or unmount clears the prior error everywhere. A stale result cannot restore it.

Each composition must expose one accessible alert for the current login
error with readable copy, visible code and any applicable labeled reference.
Keep keyboard access to retry. Informative images require alternative text,
decorative images must be ignored by assistive technology, and missing images
must leave text readable. Orca default error CSS must not style custom
descendants, even inside the card or with common class names such as
`result` and `reference`. Host styles remain host controlled.

An absent, invalid, throwing or directly empty renderer falls back to the
default renderer with the resolved data. Include render-time failures in
descendants. Do not invoke the failing renderer again for the same error.
The next attempt may use it again. Arbitrary host code is trusted, not
sandboxed. Visibility, accessible output, accurate copy and image behavior
inside arbitrary components are consumer conformance obligations, not
claims of runtime detection of hidden DOM or later event-handler failures.

## Invariants and error cases

- Never infer a hidden rejection reason from wording, identifiers, reference
  values or other state. All credential rejection causes share one key.
  The code, label and reference are not content overrides. Branding cannot
  override them or supply error settings.
- Only a rejected login may show “Login failure reference” with the auth
  loginFailureReferenceId. Only a valid persisted diagnostic response
  (201 with a nonblank clientFailureReferenceId) may show “Client failure
  reference”. Never interpret, fabricate, exchange or combine references.
  Omit absent, null, blank or unusable references from presentation.
  This does not relax the backend requirement to supply a rejection reference.
- Preserve frontend-02 classification. Valid stable errors submit no
  diagnostic. Transport failure, malformed failure and unexpected success
  retain their existing categories and at most one allowlisted submission.
  Failed diagnostics leave REQUEST_UNAVAILABLE without a client reference.
  Invalid opted-in expiry retains at most one cleanup logout and no diagnostic.
- An absent option selects its default. Null, blank, malformed or untyped
  settings, arrays instead of maps, unknown keys, invalid paragraphs,
  exceptions and unsupported promises skip the invalid candidate without
  blocking display. Ignore inherited and unexpected fields, including
  attempts to replace codes, references, attribution or endpoints. One
  effective entry per key is supported. Multiple matching sources follow
  the precedence above. A late value cannot replace current content.
- Presentation failure, rerender or remount must never trigger login,
  logout, diagnostic submission or retries. Orca must not log raw errors
  or forward presentation exceptions to diagnostics. Neither the public
  view nor Orca's output may expose credentials, form identifiers, cookies,
  response bodies, exception details, audit causes or protected identity data.
- Orca handles a throwing source or renderer callback locally and provides
  fallback UI for descendant render failures. React and the consumer own
  reporting by the host root (including React 19 `onCaughtError`) and
  consumer logging. Orca must not replace root handlers or intercept the
  console. Host reporting does not relax Orca's data or fallback rules.
- Keep “Powered by Orca” and “© 2026 Chen Chih-hao” visible outside the
  replacement region with the exact frontend-03 link and security attributes.

## Acceptance criteria and verification mapping

Run `npm test -- src/frontend05` from `orca_frontend/react` for
`ErrorPresentation.test.tsx` and `UnmappedError.test.js`. Browser and
integration checks below complement these public contract tests.

| ID | Observable acceptance criterion | Verification |
| --- | --- | --- |
| A1 | No settings preserve default rejection, other stable errors, client failure and success | Public component tests with mocked HTTP, compare text, roles, codes and references |
| A2 | Key selection and precedence are deterministic and independent of wording | Table tests for every row, changed wording, unknown code/key, missing mapping, competing sources and multiple paragraphs |
| A3 | Invalid content fails through safely without exposing forbidden data | Untyped root-input matrix for every invalid class above, throwing source, late promise, literal markup and sentinel fields |
| A4 | Two independent React hosts replace the region with different assets, copy, layouts and positions, one outside the card | Build both local consumers through root imports only, reject deep imports and copied adapters, verify default and custom renderers with and without target |
| A5 | Custom styling is independent, the alert remains readable and attribution intact | Browser computed-style checks with colliding classes inside/outside card, break images, verify text, alt, keyboard retry, screen-reader announcement and footer link |
| A6 | Renderer or target failure leaves one usable error and retry recovers | Component and browser fault injection for invalid, empty and throwing output, descendant throw, detached/shared targets, retry, success, unmount, stale results and concurrent instances |
| A7 | No reclassification, leaked data, raw Orca logs or extra side effects | Assert request counts and payloads, both reference labels, missing/invalid references, diagnostic failure, cleanup, rerender and fallback. Spy on console for callback failures and compare host reporting as described below. |
| A8 | Existing login and session behavior stays compatible | Run React app and fixture tests/builds, branding, password lifecycle on the integrated baseline, expiry, protected command, logout and race regressions |

### Regression evidence and reproduction

- **A4–A6** Build two React hosts using only the package root. Use different
  images, copy and layouts, one inline and one with a dedicated external
  target. With VoiceOver active in the foreground, submit dummy credentials
  with Enter against a mocked 401 LOGIN_REJECTED. Without navigating to
  the alert, listen for the host copy, retry text and code. Both alerts
  were announced in the in-app browser. The inline logo was read twice.
  Chrome checks covered styles, placement, fallback and keyboard retry.
- **A7** In both production builds, throw a synthetic error directly from
  the callback, then separately return a component that throws during
  render. Expect one fallback alert, one login request and no diagnostic.
  Compare a default React 19 root with a root whose `onCaughtError` only
  records calls in memory. Only the descendant reaches that handler, once.
  Only the default root printed that exception. Neither callback failure
  nor fallback creates an Orca log.
- **A8** Run `npm test` and `npm run build` in `orca_frontend/react` and
  `minimal_consumer_fixture/react`. The app passed 142 tests (74 for this
  slice) and the fixture passed 17. An isolated compatibility copy passed
  144 tests and built with the separate password controls. Its submit
  handler retained both the resolved error view and the password lifecycle
  return value. This check did not integrate the two branches.

## Non-goals

Dynamic management (Slice B), CMS, database, cache, management API, generic
error IDs, audit or logging changes, parser redesign, full-page theming,
protected-command or logout rendering, Vue/Angular, publication, deployment
and release review are excluded.

## Affected and superseded documents

For React login errors only, this specification takes precedence over:

- [frontend-01](01-login-result-shell.md) and
  [frontend-02](02-client-failure-observability.md) where the backend
  message must be displayed verbatim. It remains the default. Presentation
  keys are separate from the frontend-generated error catalog.
- [frontend-03](03-react-consumer-login-composition-and-branding.md) where
  the public surface or unchanged message requirement would exclude this
  opt-in contract. The branding override prohibition itself remains intact.

[frontend-04](04-react-fixture-protected-session-lifecycle.md) is a regression
dependency only. Fixed lifecycle messages, header branding, session handling,
auth and reference-core contracts are not superseded. Existing password
work is independent. The frontend-01–03 derivations, frontend-05 derivation,
workflow and capability maps, baseline, README and slice index reflect this scope. No new support scope.

SDD closeout: A1–A8 cover the selected presentation outcome. DOC is limited
to the supersession above, ARCH to the root boundary and DELIVERY to A4 local
proof. Broader items stay active. B depends on A, never the reverse.
