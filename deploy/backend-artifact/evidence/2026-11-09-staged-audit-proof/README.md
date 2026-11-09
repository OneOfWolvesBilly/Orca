# Committed staged audit proof — 2026-11-09

Evidence level: **staged**, not published. Candidate construction and the first
two consumer starts ran on 2026-11-08; supplementary verification and closeout
ran on 2026-11-09. No Core V1 release is claimed.

## Source, coordinate, and actual runtime

- Source: `f60772e357ac5086ecd40d7b8bf3b2c194e445a8`, already delivered to local
  main and pushed before this verification. The guarded builder ran in a clean
  worktree at that commit before the verification-only changes below.
- Private staging coordinate: `io.github.oneofwolvesbilly:orca:0.1.0`. This is
  not a selected public release version; canonical unused-version checking and
  publication remain separately gated.
- Java: Eclipse Temurin **21.0.10+7-LTS**, Linux aarch64; Maven **3.9.12**;
  Spring Boot **4.0.1**; MariaDB **11.8.3-MariaDB-ubu2404**.
- Fixed Maven/MariaDB image identities: `image.json`. Host preflight:
  `preflight.json`. Host Java 22 was used only by host guard/unit tooling, not
  the consumer or backend runtime. The expanded source guard also runs on Java 21.
- The DB uses a dedicated Docker network, tmpfs storage, temporary external
  credentials and no host port. Existing containers, volumes and `.env.local`
  were not reused. No GitHub credential was created or used.

`candidate-manifest.json` is the original retained build expectation, not a
manifest regenerated from downloaded consumer bytes. It records the four exact
SHA-256 values, source commit, GAV, seven audit API types, and compatibility
metadata. All resolved component sets matched it. Binary/source/Javadoc API
inventory and absence of production test recorders passed.

Candidate bytes are additionally retained at the main checkout's ignored path
`orca_backend/target/staged-proof-20261108/candidate`. Working files are under
`${ORCA_PROOF_ROOT}`; implementation/test/doc changes are in
`${ORCA_SOURCE_ROOT}` on `codex/audit-proof-20261108`.
The environment variables denote the execution and source roots; they are not
literal paths. Original transcripts are retained privately in the ignored
`orca_backend/target/staged-proof-20261108/pre-portability-evidence` directory.
The committed scripts are parameterized reproductions of those original scripts.
Set both variables to absolute paths before execution and substitute them in
archived JSON commands before replay; JSON does not expand shell variables.
Result counts, component digests, runtime versions and candidate provenance are
unchanged. Evidence checksums cover the portable copies.

## Executed results and test-only repair

1. Java 21 reactor: **232 backend + 15 reactor fixture tests**, all pass.
2. Guarded committed candidate build: ordinary JAR, resolved consumer POM,
   sources JAR and Javadoc JAR successfully deployed to a private file repository.
3. Two standalone consumers, each outside the reactor and using its own initially
   empty Maven repository: **13 tests each** (audit 6, compilation 3,
   auth/migration 4), all pass. Docker consumer processes did not mount the Orca
   source worktree. Only the staged Maven repository supplies the Orca dependency;
   the build cache is not a consumer mount/dependency source.
4. First consumer starts on an observed empty MariaDB schema and applies V1–V8.
   Second independent application start finds the current schema. Both recorded
   migration histories are byte-identical; no migration was added or changed.
5. Existing standalone audit cases covered only part of the complete public
   failure matrix. Added four artifact-only audit tests and four runtime failure
   tests. They pass against the unchanged committed candidate. Runtime negatives
   isolate their environment from the positive consumer's DB settings and prove
   datasource-specific failures rather than accepting arbitrary startup failure.
6. Expanded consumer: **21 tests pass** on the actual MariaDB runtime. Initial
   supplementary execution starts with a third fresh Maven repository; the full
   expanded rerun uses that newly retrieved component set. Final guarded verifier
   separately uses another fresh repository and requires all five reports.
7. The verifier previously accepted success without the two new required reports.
   Two regression tests were observed RED (47 run, 2 failures), then the report
   gate was fixed. **47 Python tests and 84 shell checks** now pass. Only test
   coverage and release-proof tooling changed; no backend behavior changed.
8. Ten negative controls mutate copies of actual retrieved components or expected
   evidence and all reject: missing component, corrupt JAR, wrong POM coordinate,
   missing audit class, duplicate archive member, multiple versions, wrong origin,
   wrong source commit, wrong runtime evidence and wrong digest.
9. A guaranteed-absent coordinate in this staged repository (`0.0.20261109`)
   fails actual Maven dependency resolution from a fresh local repository. No
   fallback to the available `0.1.0` occurs. This is not a GitHub denial proof.
10. Temurin **17.0.21+9** actually rejects the retained JAR with
    `UnsupportedClassVersionError` (class version 65 versus supported 61).
    This is a negative compatibility control, not support for Java 17.

The expanded consumer tests and verifier correction are uncommitted review
changes above `f60772e`. They are identified separately from the immutable
artifact source; they do not rewrite candidate provenance. The final verifier
result contains all five required report counts.

## A1–A5 and D-AUDIT mapping

| Proof | Concrete staged evidence |
| --- | --- |
| A1 | `AuditArtifactConsumerTest`: explicit/missing recorder wiring, two recorders, complete envelope, defaults, value equality/hash, caller instant and consumer identifiers |
| A2 | `AuditArtifactFailureMatrixTest`: all required null fields, optional blanks, identifier/metadata constructor and factory paths, equal/different duplicate keys, defensive copies and immutable entries; rejected construction never invokes recorder |
| A3 | `AuditPublicCompilationTest`: positive JDK+JAR-only compilation, invalid scalar/time signatures and complete seven-type signature closure; new raw-collection cases reject nested/binary/exception/arbitrary input at runtime; exact source guard and negative guard unit suite pass |
| A4 | `AuditArtifactConsumerTest`: one invocation per explicit call, two calls remain two submissions, throwing recorder observed once with no core retry/fallback |
| A5 | consumer-owned typed mapper asserts the entire envelope and the exact single-entry allowlist across every forbidden synthetic sentinel category |
| D-AUDIT-1 | exact ten-type source guard, independent compilation, ordinary/static/FQN/wildcard negative controls; no internal source copied |
| D-AUDIT-2 | original manifest, four actual components, all seven binary/source/Javadoc types, resolved POM and compatibility metadata |
| D-AUDIT-3 | original and expanded standalone audit suites against the committed staged JAR |
| D-AUDIT-4 | fresh consumer repositories, origin markers, retained SHA-256 comparisons, actual-component negative controls and absent-coordinate resolution |
| D-AUDIT-5 | full Java 21 reactor; standalone login/actor/logout/401 checks on actual MariaDB; empty/current-schema independent starts with identical V1–V8 history |

## Complete deployment-03 verification mapping

| Normative outcome | Evidence and remaining boundary |
| --- | --- |
| artifact can be built | clean guarded committed-source release build succeeds; four-component manifest |
| stable exact coordinates | version/POM contract checks; actual resolved `0.1.0` POM and filenames; public version selection still pending |
| GitHub Packages publication | **not executed**, separate authorization required |
| isolated dependency retrieval | fresh local repositories; file-staged origin verified; canonical GitHub retrieval remains pending |
| no copied Orca source/JAR | fixture-only copy, source guard, no source worktree mount in consumer execution; ordinary Maven dependency resolution |
| no unsupported dependencies | parser-based source allowlist plus artifact-only compilation; seven audit and three auth types only |
| public audit outcome | A1–A5 table above; no audit storage/adoption requirement added |
| public embedded-auth starts | `PublishedArtifactConsumerTest` in each real consumer host |
| login and actor resolution | full reactor plus standalone successful login and exact actor identity |
| logout and rejection | standalone post-logout/missing-session 401 rejection before command execution |
| migration ownership | JAR resources and V1–V8 history; empty schema then independent current-schema start; no copied migration files |
| configuration ownership | external consumer datasource; missing/blank/malformed/literal-null URL, programmatic null provider startup tests; temporary credentials not committed |
| missing artifact | actual Maven absent-coordinate test with fresh cache; component omission guard |
| incompatible runtime | actual Java 17 rejection; positive claim limited to Java 21.0.10, Boot 4.0.1, MariaDB 11.8.3. Other combinations and migration upgrades/downgrades are unverified, not support claims |
| conflicting dependency/provider | actual multiple-version repository rejected; actual duplicate datasource bean definitions rejected. Transitive dependency convergence remains the existing release-profile check, not a claim of universal conflict detection |
| unauthorized repository operation | existing missing-settings unit controls pass; actual GitHub denied-access and authorized retrieval proof remain **pending** |
| stale/substituted artifact | original manifest equality and origin checks, actual mutated component/metadata controls; no regeneration of expected hashes |
| unexpected download/publication outage | external outage exception remains; no publication/availability is claimed until successful authorized retrieval |

No audit behavior case is waived. Remote availability, public coordinate
immutability and GitHub access denial cannot be established by private staging.
Safe logging/correlation (`ORCA-OPS-01`) remains a separate V1 blocker requiring
intake; broader audit adoption, credential features, architecture refactoring,
frontend publication and production deployment stay out of scope.

## Reproduction and evidence safety

`run-proof.py` records the executed guarded build and two independent consumers;
`commands.jsonl` records the executed commands with machine-specific root paths
replaced by `${ORCA_PROOF_ROOT}` and `${ORCA_SOURCE_ROOT}`; secret values are omitted. It creates
new random temporary DB credentials in mode-0600 files and uses no host ports.
To repeat, choose new source/output/network/container paths, revalidate preflight,
and start from the recorded commit. Do not rerun into existing evidence or reuse
candidate bytes from another source. The private `0.1.0` value is not publication
permission.

After the original proof, apply the reviewed fixture/verifier test-only changes
and run the expanded consumer. The final guarded verifier command is:

```sh
TMPDIR="${ORCA_PROOF_ROOT}" \
ORCA_RELEASE_MAVEN_COMMAND="${ORCA_PROOF_ROOT}/maven-consumer.sh" \
ORCA_RELEASE_EXPECTED_MANIFEST="${ORCA_PROOF_ROOT}/candidate/orca-release-evidence.json" \
ORCA_RELEASE_EVIDENCE_OUTPUT="${ORCA_PROOF_ROOT}/final-consumer-result.json" \
sh deploy/backend-artifact/bin/verify-release-candidate.sh \
  0.1.0 "file://${ORCA_PROOF_ROOT}/candidate"
```

`negative-artifacts.py`, `run-missing-artifact.py` and `check-java17.py` reproduce
actual failure controls; they never mutate the original candidate or manifest.
The Python/shell suite commands remain in the deployment README. Bounded JSON
results and summaries omit credentials and raw sessions. Raw protected logs are
not staged as public evidence. `checksums.json` binds this evidence set.

## Cleanup

Final Java 21 source guard passes and MariaDB history remains unchanged. The
dedicated DB container/network and temporary credential files were removed;
existing containers/volumes, candidate bytes and worktrees were retained.
`cleanup-result.json` records this boundary.

## Remaining gates

Review/commit/deliver the verification-only changes separately. Decide the
logging/correlation slice through its own intake before the final V1 candidate.
Then separately authorize public version selection, package publication and
fresh authenticated canonical retrieval. This checkpoint does not authorize any
of those actions or mark deployment-03/Core V1 released.

## Commit authorization checkpoint

After verification, the user authorized review and the joint tests, verifier
repair and evidence commit. Source and evidence checksums were revalidated.
The earlier uncommitted-state descriptions record execution-time provenance;
the candidate remains from `f60772e`, not from this verification-only commit.
Local-main delivery, push and publication require separate authorization.
