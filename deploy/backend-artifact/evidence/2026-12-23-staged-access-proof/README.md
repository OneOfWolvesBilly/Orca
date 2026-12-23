# Reference-core-04 staged verification, 2026-12-23

**Passed for private staging.** Source `b68b9631b74158c110bd18dad5b6618f44d73cdd`
on `codex/reference-core-04-http-red`, with local main still at `64a38d4`.
The test coordinate `io.github.oneofwolvesbilly:orca:0.2.0` adds a compatible
opt-in API to the earlier 0.1.0 audit candidate. The two staged sets are
separate. No public version was chosen, checked for availability or uploaded.

## Observed results

| Check | Evidence | Outcome |
| --- | --- | --- |
| Clean committed inputs | [HEAD and tree](source.txt), [Git objects](source-inventory.txt), [preflight](preflight-status.txt) | clean before the guarded build, no source or test edits during verification |
| Runtime | [images](image.txt), [Java](java.txt), [Maven](runtime.txt), [database](before.tsv) | Linux arm64, Temurin 21.0.10+7, Maven 3.9.12, Boot 4.0.1, MariaDB 11.8.10-MariaDB-ubu2404 |
| AC10 component set | [original manifest](candidate-manifest.json), [inventory](inventory.json) | Matching SHA-256 for JAR, resolved POM, sources and Javadoc in both fresh repositories. All 16 API types in each archive. Eight packaged SQL resources matched source. |
| AC10 API and provenance | [Python](python.txt), [component negatives](negative-components.json) | 59 Python tests including both source trees, ordinary/static/FQN/wildcard controls and report negatives. Original accepted and 16 altered copies rejected. |
| AC10 compatibility | [missing version](absent.txt), [Java 17](java17.txt) | Guaranteed absent private coordinate rejected in a third fresh cache. Java 17 rejects AccessGate bytecode 65. |
| AC11 reactor | [all tests](reactor.json), [release build](build-suites.json), [MariaDB login](mariadb-regression.txt) | 257 backend and 86 fixture tests. The clean release build repeated 257. Separate MariaDB schema passed nine login regression tests. |
| Empty start | [result](empty-result.json), [cases](empty-suites.json), [Flyway](empty-summary.txt), [origin](empty-origins.txt) | Zero tables before startup. V1–V8 applied, 12 tables, 41 passed. |
| Current start | [result](current-result.json), [cases](current-suites.json), [Flyway](current-summary.txt), [origin](current-origins.txt) | 12 tables before startup. Found V8, applied zero migrations, 41 passed. |
| Schema comparison | [first history](empty-migrations.tsv), [second history](current-migrations.tsv) | Byte-identical ordered histories and table lists. All eight success flags set. |
| Release tooling | [versions](validate-release-version.test.sh.txt), [contract](verify-release-contract.test.sh.txt), [verification](verify-release-candidate.test.sh.txt) | 13 + 53 + 18 checks passed. |

Each run used the same four artifacts and a distinct clean Maven repository.
Nine suites passed with zero failures, errors or skips in each run. Host A
allowed the member and rechecked after loss of eligibility. Host B denied
the same member without a grant and allowed the granted resource. Each
host ran three tests. AccessFailureMatrixTest ran ten cases and
AccessPublicCompilationTest ran four, including a valid JAR-only Java
compilation before ten invalid calls. The existing 21 tests exercised
login, actor resolution, logout, migrations, configuration failures,
audit A1–A5 and compilation. See the [assertion map](../../../../docs/ddd/reference-core/04-consumer-owned-access-decision.md#independent-consumer-and-artifact-red-2026-12-22).

Flyway warned that its verified range ends at MariaDB 11.7. The observed
11.8.10 result applies to this combination only. Javadoc reported 100
documentation warnings. The first exploratory Javadoc omission removed
the class-use page, leaving the required API page present. The retained
control excludes class-use pages and confirms rejection of the missing
AccessGate API page. Only disposable copies were changed.

## Reproduction and retention

1. Use a clean checkout of the exact source above. Use the Docker images
   in image.txt. The host guard used [Corretto 21](guard-java.txt). Export
   the committed backend, reactor fixture and root POM with git archive
   into a fresh private directory D under source. In D/central provide a
   read-only third-party Maven mirror excluding io/github/oneofwolvesbilly.
   Use its separate copy as D/cache for the offline reactor build.
2. Use an internal Docker network NET and a new MariaDB container DB with
   tmpfs at /var/lib/mysql, no published ports and temporary random credentials.
   Set D/consumer.env with the four Spring datasource settings for that
   database and MariaDB driver. Use a separate database for the nine login
   regression tests. Never store credentials in evidence. Run the root
   offline reactor and the three shell suites and Python discovery documented
   in [the release instructions](../../README.md). The regression selector
   is PasswordLoginUseCaseTest,PasswordLoginWebIntegrationTest.
3. Set IMG to the pinned Maven image, VERSION to 0.2.0 and export D, IMG,
   NET, DB, VERSION. Place the retained helper scripts and settings.xml
   in D. Use build-maven as ORCA_RELEASE_MAVEN_COMMAND, supplying the exact
   observed runtime strings in candidate-manifest.json to the two verified
   runtime variables. Invoke build-release-candidate.sh with VERSION and a
   new D/candidate. This targets only the private file repository. Keep its
   original orca-release-evidence.json before running any consumer.
4. Use consumer-maven for the verifier. Set ORCA_RELEASE_MAVEN_SETTINGS to
   D/settings.xml and ORCA_RELEASE_EXPECTED_MANIFEST to the original manifest.
   Run verify-release-candidate.sh with VERSION and the candidate file URI,
   first with RUN=empty, then RUN=current, without clearing MariaDB. Use
   separate ORCA_RELEASE_EVIDENCE_OUTPUT paths. The consumer mounts only
   its own fixture, empty cache, read-only private repository, third-party
   mirror and settings. The source checkout and build cache are absent.
   The reports helper retains per-case results without environment properties.
5. Compare table names and the ordered Flyway columns installed_rank, version,
   description, type, script, checksum, installed_on, execution_time and success.
   Use controls.py on the first resolved copy in an isolated scratch D.
   The missing version and unsupported runtime checks are recorded separately.
   The isolated DB and network were removed after final comparison.

The original candidate repository, both retrieved sets and redacted logs
are retained under the primary checkout's ignored
`orca_backend/target/staged-proof-20261223-b68b963/`. The directory also
contains an evidence copy. Validate the portable files with
`shasum -a 256 -c SHA256SUMS` from this directory. The manifest is the
retained build expectation. A rebuild cannot substitute for these bytes.

This is pre-publication evidence only. No GitHub credential, registry
operation, local-main integration, tag or publication was used. Authenticated
retrieval and remote denial/outage evidence remain outside this run.
The release result remains false. This checkpoint does not grant edit
rights for project-wide content or close Core V1 release gates.
