# DDD derivation — Frontend 05: Consumer-replaceable React login error presentation

Status: Approved / Implemented.

Derived solely for [frontend-05](../../specs/frontend/05-consumer-replaceable-react-login-error-presentation.md).
The approved SDD governs behavior. This note adds no backend contract or persistence model.

## Ownership and dependency direction

A login error is a transient view of one completed attempt. It has no
independent identity, aggregate, repository or domain service. The two
opaque references identify records owned elsewhere. Neither identifies
the view or selects its content.

| Owner | Responsibility | Boundary |
| --- | --- | --- |
| Auth and reference-core | Decide rejection, translate HTTP errors and issue references | Existing HTTP contracts only |
| Existing login adapter (frontend-01/02/04) | Parse, classify, report eligible failures and handle unusable expiry | Existing LoginResult variants and internal ErrorPresentation |
| OrcaLogin | Own the current attempt and choose success, session handoff or error | Only stable-error and generic-error enter the presentation path |
| Frontend-05 presentation | Select a key, resolve safe content and project a read-only view | No dependency on fetch, form state, diagnostics or logout |
| React error region | Select renderer and location, isolate failures and preserve alert semantics | One region for the current error |
| Consumer | Supply copy, trusted rendering code, assets and optional destination | Package root only |

Keep the existing client catalog restricted to frontend-owned codes.
The new mapping consumes normalized results after classification. Sharing
a presentation key does not merge failures or alter their code.

## Package-root model

Extend OrcaLoginProps with optional `errorPresentation` outside branding.
Expose the following types through the existing root entry, retaining all
existing exports. No new runtime export or subpath is needed.

| Type | Shape and purpose |
| --- | --- |
| OrcaLoginErrorKey | Closed union of the three SDD keys |
| OrcaLoginErrorContent | Read-only title and nonempty ordered string paragraphs |
| OrcaLoginErrorView | Read-only code, messageKey, title, paragraphs and optional supportReference with read-only label and value |
| OrcaLoginErrorOptions | Independent optional overrides, source, render and target |

- `overrides` is a partial record keyed by OrcaLoginErrorKey.
- `source` is a synchronous function from a single key to content or no
  value. Consumers can supply previously loaded data.
- `render` is a synchronous render callback from the view to a React
  element or null. A consumer needing hooks returns its own component
  element. The callback is not itself a component.
- `target` is a host element or null. Its identity is independent of
  content and renderer selection.

Keep the internal ErrorPresentation, LoginResult, parser, diagnostic
adapter, catalog and default view private. Construct the public view
field by field. Copy and freeze its paragraphs, optional reference and
outer value. Never spread a result, options object or host content into
the view or DOM. The source sees only a key. The renderer receives
neither the original message alongside replaced copy nor any transport
or session object.

## Resolution rules

1. Use the normalized result variant and approved rejection context.
   Stable login rejection selects `login.rejected`. Other stable errors
   select `login.apiError`, including an adapter-accepted future code.
   Generic REQUEST_UNAVAILABLE selects `login.requestUnavailable`,
   including unusable expiry. Never infer origin from text, the presence
   of a reference or a matching code string alone.
2. The baseline stable presentation loses HTTP status. Preserve the
   existing 401 plus LOGIN_REJECTED comparison inputs at the login
   adapter boundary long enough to derive the rejection context. Pass
   only that context to the internal mapper. Do not expose status,
   reparse HTTP, change diagnostic classification or alter logout.
3. Construct the SDD default from the safe backend message or existing
   local text and the fixed default title. An unusable message or
   unmapped internal case uses local safe text. Keep the original code
   and eligible reference. A missing key never becomes a host lookup.
4. Read only supported own fields. Check the matching override first,
   then the source only on a miss, then the default. Accept a whole
   content value only after validating primitive nonblank strings and
   every paragraph, including sparse entries. Keep order. Do not mix
   fields across candidates. Treat null, arrays as maps, throwing reads,
   non-callables, unsupported promises and exceptions as misses at their
   own boundary. Ignore extra fields and never adopt a late value.
5. Copy only the adapter-selected reference for its eligible result.
   Preserve the exact label and nonblank opaque value. Drop an unusable
   reference without generating one. Content cannot supply either field.

Resolve once when accepting the current error, outside the component
render loop. Retain the resolved snapshot for fallback. React rerenders
and target changes must not repeat source lookup or initiate commands.
The resolver has no logging, retries, subscriptions or content cache.

## React composition and lifetime

OrcaLogin clears the previous error on submit and associates completion
with a local attempt generation. Ignore superseded or unmounted error
completions before resolving content. Accepted login clears the region.
Keep the existing success view, session callback, form password lifecycle
and footer outside the replacement boundary. The fixture's own protected
command, logout and session-ended views stay separate.

Use one unstyled alert owner around the visual output. The default view
renders the SDD fields as React text. The custom callback replaces all
visual markup inside the alert and must present the code, explanation
and any labeled reference without adding another alert. Only the default
view gets default visual classes. Scope its CSS to private default nodes,
removing broad card descendant matches for result and reference styles.
Keep success styling separate. Verify isolation even when host markup
reuses the old classes. No reset stylesheet is imposed on host children.

Place the same region inline or via a React DOM portal. The package must
declare react-dom as a compatible peer if it imports the portal API.
A target must be connected, in the same document and dedicated to this
instance. Manage claims by element identity during commit, never during
render. An ambiguous claim falls back inline without clearing another
owner's DOM. Observe detachment while mounted, recheck connectivity on
target changes and release claims and observers on replacement, clearance
or unmount. Render only one destination at a time. Remove only owned nodes.

Keep render failure state with the attempt, above the movable region.
The keyed ErrorRegion prepares the consumer element once in a guarded
layout effect, outside React's render recovery loop. A throwing callback,
invalid element or directly empty output selects the default. RenderBoundary
wraps the returned subtree and latches descendant failures above the portal.
Both paths reuse the resolved view without invoking the callback again
on a target move. A new attempt resets the latch.

Orca catches source and renderer callback exceptions without logging them
or sending diagnostics. RenderBoundary selects the default UI while React
reports caught descendant errors through the consumer's root. React 19 may
print the exception by default. The package neither configures the host's
`onCaughtError` nor changes console methods.

The consumer remains responsible for visibility, accurate text, accessible
images and event handlers inside its components. Orca cannot inspect an
arbitrary component's eventual DOM from its returned element.

## Verification placement

| SDD | Layer and proof |
| --- | --- |
| A1 | Public component regression for no options, both reference paths, stable error and success |
| A2 | Pure mapping and resolution tables for context, wording changes, unknowns, precedence, source short-circuit and paragraph order |
| A3 | Untyped root inputs and resolver fault injection for malformed values, inherited fields, throwing accessors, late promises, literal markup and forbidden data |
| A4 | Two independent local consumer builds and import guards, root type consumption, both renderers inline and outside the card |
| A5 | Browser computed styles, colliding classes, failed images, keyboard retry, screen-reader announcement and exact attribution link and copyright |
| A6 | React boundary and browser tests for empty output, throws, fallback latch, target removal, competing instances, retry, stale completion and unmount |
| A7 | Request spies for diagnostic counts, cleanup and rerenders, reference and sentinel assertions, console spies for callbacks and the SDD host-root comparison for descendant errors |
| A8 | Reference app and fixture tests/builds, branding, integrated password baseline, expiry, protected command, logout and race regressions |

The SDD records the regression evidence. No Slice B provider, backend
change or release step is required by this design.
