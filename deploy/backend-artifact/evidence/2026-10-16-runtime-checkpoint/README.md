# Java 21 / MariaDB verification checkpoint — 2026-10-16

Outcome: a real auth-13 precision regression blocks the committed staged
candidate. The reviewed working-tree repair passes local runtime verification.
No candidate, component checksum manifest, independent consumer result or
published availability is claimed by this checkpoint.

## Source and environment

- Source checked out from local main: `0a88d1db2c4c15908269f3dc20159d3e45853ef6`.
- Worktree: `/private/tmp/orca-audit-staged-runtime`, branch
  `codex/audit-staged-runtime`; repair is uncommitted and not delivered.
- Host preflight: macOS 26.6.2 arm64, host Corretto 22.0.2, Node 20.17.0,
  npm 10.8.2, Python 3.9.6, Docker 28.5.1 / Compose 2.40.2. No host MariaDB
  client/server or Java 21 installation was found. kubectl/minikube exist but
  are unused. Existing `.env.local`, containers and volumes were not reused.
- User approved isolated containers. Docker Desktop was started after preflight.
- Actual test runtime: Temurin 21.0.10+7-LTS, Maven 3.9.12, Spring Boot 4.0.1,
  MariaDB 11.8.3-MariaDB-ubu2404, Linux arm64. Fixed image digests are in
  `image.json`. The MariaDB process used a dedicated network, tmpfs data,
  temporary external credentials and no published host ports.
- `0.1.0` was a provisional private staging coordinate, never built or
  published. No public unused-version check or formal version selection occurred.

## Executed results

1. 45 Python and 84 shell checks passed (13 version, 53 contract, 18 verifier).
   These host checks include controlled adapters; they do not prove real
   publication, compatibility, or retrieval. Host source-guard tests used Java 22.
2. First Java 21 reactor attempt stopped on an incomplete Maven Central
   `spring-aop` download. Failure was retained; only the build cache was reused.
3. Committed-source reactor then ran 230 backend tests with one failure:
   the login expiry header retained nanoseconds that persisted H2 state did not.
   This violates auth-13's exact persisted-expiry equality requirement.
4. Before changing production code, a fixed nanosecond clock made the HTTP
   regression deterministic; two plain application tests covered lower storage
   precision and absence of the created session. Nine tests ran with three
   expected failures and zero errors.
5. The application now reads the created session through the existing repository
   port before returning its stored expiry. No precision policy, schema,
   lifetime, public API, cookie, credential or renewal change was introduced.
   A missing persisted result cannot produce a successful login response.
6. Full Java 21 reactor GREEN: 232 backend tests and 15 reactor fixture tests.
7. MariaDB focused GREEN: 6 application and 3 HTTP integration tests. The schema
   was empty before this run; Flyway applied the packaged source resources V1–V8.
   Successful login's header exactly matched the stored expiry. This is source
   runtime verification, not a staged JAR or independent-consumer proof.

The implementation adds one repository read per successful login. If that read
fails, existing safe error handling applies; no successful cookie/header result
is constructed. Session creation/lifetime and the database representation are
unchanged. No retry or transaction redesign was added.

## A1–A5 / D-AUDIT mapping

| Proof | Existing and rerun evidence | Remaining gap |
| --- | --- | --- |
| A1 | existing audit unit tests within the green reactor; prior development consumer | committed artifact construction/defaults/recorder wiring |
| A2 | complete local constructor/factory/null/blank/duplicate/immutability tests | independent staged boundary cases |
| A3 | local erased-collection tests; 45 guard/inventory tests; prior development compilation | current committed artifact compilation/signature closure |
| A4 | local repeated-call and observable-recorder-failure tests | current staged consumer invocation counts |
| A5 | prior development typed-mapper exact-envelope/sentinel tests | current staged typed mapper proof |
| D-AUDIT-1 | exact public dependency guards pass locally | current standalone positive compilation |
| D-AUDIT-2 | controlled binary/source/Javadoc/POM inventory tests pass | actual committed candidate component inventory/checksums |
| D-AUDIT-3 | local audit tests pass | staged A1–A5 consumer and later published consumer |
| D-AUDIT-4 | mutation/origin/report controls pass | current candidate manifest and fresh-cache actual resolution |
| D-AUDIT-5 | Java 21 full reactor; repaired source login/expiry on MariaDB | same checks against committed artifact; two independent application starts |

## Complete deployment-03 verification mapping

| Normative outcome | Current evidence / required next evidence |
| --- | --- |
| artifact can be built | blocked at real committed-source reactor; rerun guarded builder after authorized repair delivery |
| stable versioned coordinates | version and POM contract checks pass; no actual new candidate yet |
| GitHub Packages publication | pending separate authorization and actual publication |
| isolated consumer obtains dependency | pending fresh Maven repository and staged coordinate; published retrieval remains separate |
| no copied Orca source/JAR | fixture source guard passes; actual new isolated execution pending |
| no unsupported dependencies | controlled positive/negative source guard passes; new artifact compilation pending |
| public audit outcome | A1–A5 table above; prior development evidence is not promoted |
| public embedded-auth starts | reactor fixture passes; standalone staged host pending |
| login/actor resolution | reactor passes; source MariaDB login passes; staged actor proof pending |
| logout/rejection | reactor passes; standalone staged regression pending |
| migration ownership | source MariaDB V1–V8 migration passes; staged inventory, empty-schema and second-start proofs pending |
| configuration ownership | real MariaDB datasource supplied externally; full standalone null/blank/malformed/missing configuration failure coverage still needs explicit proof |
| missing artifact | controlled verifier failure tests pass; guaranteed-unused real-resolution proof still pending |
| incompatible version/runtime | controlled failure handling passes; only recorded combinations exercised; actual unsupported-combination negative proof remains pending |
| conflicting dependency/provider | convergence declaration and controlled Maven failure pass; actual duplicate-provider/startup proof remains pending |
| unauthorized repository operation | missing-settings controls pass; real remote denial/retrieval remains pending |
| stale cache/artifact | controlled checksum/source/origin mutation tests pass; actual fresh-cache retrieval pending |
| external outage | download interruption observed locally; remote publication outage retains the spec exception and cannot establish availability |

The pre-existing mapping includes promised checks that shell source assertions
or controlled Maven failures alone cannot establish. Those gaps remain explicit;
this checkpoint does not mark the full release matrix complete.

## Reproduction and retained evidence

Raw protected logs and exact executed scripts are in
`/private/tmp/orca-audit-proof-20261015`. The dedicated container/network and its two mode-0600 credential files were
removed after verification; raw logs and evidence remain. No existing runtime
was modified. Reproduction requires newly generated temporary credentials.
The scripts archived here contain no credential values. They record the exact
local paths and fixed image digests used, rather than offering a new general
release tool. `attempted-proof.py` stopped before candidate construction;
its later consumer steps were **not executed**. `attempted-resume.py` also
stopped at the reactor gate. Only the regression script's RED/GREEN/MariaDB
phases completed.

Executed commands after Docker preflight and image download:

```sh
python3 /private/tmp/orca-audit-proof-20261015/run-proof.py
python3 /private/tmp/orca-audit-proof-20261015/resume-proof.py
# Tests added, production still unchanged:
python3 /private/tmp/orca-audit-proof-20261015/run-check.py red
# Production fix applied:
python3 /private/tmp/orca-audit-proof-20261015/run-check.py green
python3 /private/tmp/orca-audit-proof-20261015/run-check.py mariadb
```

The regression script uses `mvn -B -ntp` with a dedicated build cache, a fixed
Java 21 image and the shown test selectors. It uses the dedicated MariaDB env
file only for the MariaDB phase. To reproduce on a later machine, restore the
archived scripts under a new evidence directory, consistently replace their
source/output/network/container paths, perform preflight, and supply a clean
checkout at the relevant source state. Never overwrite prior evidence.

`result.json` records source role and test counts; `checksums.json` identifies
retained evidence files, not release components. Summary files omit raw HTTP
and secret-bearing output. The source patch digest identifies the uncommitted
repair and tests; it is not a source commit.

## Required next step

Review the repair and aligned evidence, then separately authorize commit and
fast-forward local-main delivery under the existing workflow. From that new
committed source, rerun preflight, build the guarded candidate, retain all four
component hashes, and run both clean standalone starts against empty/current
MariaDB schemas. Close the remaining local negative-proof gaps explicitly.
Do not bypass the committed-source guard or substitute development assembly.

Published verification remains separately authorized. ORCA-OPS-01 remains a
V1 blocker with its own later intake. No commit, delivery, tag, push, GitHub
credential creation or publication occurred in this checkpoint.

## Commit authorization checkpoint — 2026-10-17

The user reviewed the repair and authorized the joint tests/implementation/evidence
commit. The retained 2026-10-16 runtime records remain historical repository-local
evidence, including their base-only source role and uncommitted patch digest.
Committing the repair does not retroactively establish staged artifact proof.
Local-main delivery, publication, tagging and push remain separately gated.
The next required step is authorized local-main delivery, then a newly built
committed candidate and complete independent consumer verification.
