"""Access increment RED. All archives and Surefire reports here are synthetic."""
import hashlib
import json
from pathlib import Path
import subprocess
import tempfile
import unittest
import zipfile

from artifact_fixture import (ACCESS, ACCESS_PREFIX, ACCESS_SUITES, AUTH, API,
                              COMMIT, VERSION, make_fixture, make_reports)

ROOT = Path(__file__).resolve().parents[1]
GUARD = ROOT / "bin/ConsumerSourceBoundary.java"
VERIFY = ROOT / "bin/verify_artifact.py"
META = "META-INF/orca/backend-artifact-compatibility.properties"
PACKAGE = "io.github.oneofwolvesbilly.orcaconsumer."


class AccessSourceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.compiled = tempfile.TemporaryDirectory()
        cls.addClassCleanup(cls.compiled.cleanup)
        subprocess.run(["javac", "-d", cls.compiled.name, str(GUARD)], check=True)

    def guard(self, source, tree="test"):
        with tempfile.TemporaryDirectory() as root:
            file = Path(root) / tree / "java/Example.java"
            file.parent.mkdir(parents=True)
            file.write_text(source)
            return subprocess.run(["java", "-cp", self.compiled.name, "ConsumerSourceBoundary", root],
                                  capture_output=True, text=True, timeout=20)

    def test_approved_names_only(self):
        for name in AUTH + API + ACCESS:
            with self.subTest(name=name):
                self.assertEqual(0, self.guard(f"import {name}; class Example {{}}").returncode)

    def test_positive_static_and_fqn(self):
        for text in [f"import static {ACCESS_PREFIX}AccessDecision.ALLOW; class Example {{}}",
                     f"class Example {{ {ACCESS_PREFIX}AccessRequest request; }}"]:
            with self.subTest(text=text):
                self.assertEqual(0, self.guard(text, "main").returncode)

    def test_both_trees_reject_forbidden_dependencies(self):
        internal = "io.github.oneofwolvesbilly.orca.referencecore."
        for tree in ["main", "test"]:
            for text in [f"import {ACCESS_PREFIX}Sibling; class Example {{}}",
                         f"import static {ACCESS_PREFIX}Sibling.ALLOW; class Example {{}}",
                         f"class Example {{ {ACCESS_PREFIX}Sibling value; }}",
                         f"import {ACCESS_PREFIX}*; class Example {{}}",
                         f"import static {ACCESS_PREFIX}AccessDecision.*; class Example {{}}",
                         f"import {internal}application.access.DefaultAccessGate; class Example {{}}",
                         f"import {internal}infrastructure.spring.AccessControlConfiguration; class Example {{}}",
                         "import io.github.oneofwolvesbilly.orca.organization.domain.Role; class Example {}"]:
                with self.subTest(tree=tree, text=text):
                    result = self.guard(text, tree)
                    self.assertNotEqual(0, result.returncode)
                    self.assertIn("Unsupported Orca source dependency", result.stderr)

    def test_release_template_declares_exact_six(self):
        template = ROOT.parents[1] / "orca_backend/src/main/release-filtered-resources" / META
        lines = [line.split("=", 1)[1] for line in template.read_text().splitlines()
                 if line.startswith("access.public-api=")]
        self.assertEqual(1, len(lines))
        self.assertCountEqual(ACCESS, lines[0].split(","))


class AccessEvidenceTest(unittest.TestCase):
    def setUp(self):
        workspace = tempfile.TemporaryDirectory()
        self.addCleanup(workspace.cleanup)
        self.root = Path(workspace.name)
        self.repo = self.root / "repo"
        self.manifest = self.root / "expected.json"
        self.folder = make_fixture(self.repo, self.manifest)
        self.expected = json.loads(self.manifest.read_text())
        self.consumer = self.root / "consumer"
        make_reports(self.consumer)
        self.output = self.root / "result.json"

    def run_verifier(self, *args):
        return subprocess.run(["python3", str(VERIFY), *map(str, args)],
                              text=True, capture_output=True, timeout=20).returncode

    def inventory(self):
        return self.run_verifier("verify", self.repo, VERSION, self.manifest)

    def reports(self):
        return self.run_verifier("check-results", self.consumer, self.manifest, self.output)

    def report(self, name):
        return self.consumer / "target/surefire-reports" / ("TEST-" + PACKAGE + name + ".xml")

    def mutate(self, suffix, edit):
        path = self.folder / ("orca-" + VERSION + suffix)
        with zipfile.ZipFile(path) as archive:
            files = {entry: archive.read(entry) for entry in archive.namelist()}
        edit(files)
        with zipfile.ZipFile(path, "w") as archive:
            for name, data in files.items():
                archive.writestr(name, data)
        # Match the digest deliberately, so a checksum mismatch cannot mask a missing inventory check.
        self.expected["sha256"][path.name] = hashlib.sha256(path.read_bytes()).hexdigest()
        self.manifest.write_text(json.dumps(self.expected))

    def test_full_inventory_passes(self):
        self.assertEqual(0, self.inventory())

    def test_each_public_member_is_mandatory_in_every_archive(self):
        for suffix, extension in [(".jar", ".class"), ("-sources.jar", ".java"), ("-javadoc.jar", ".html")]:
            for name in AUTH + API + ACCESS:
                with self.subTest(suffix=suffix, name=name):
                    make_fixture(self.repo, self.manifest)
                    self.expected = json.loads(self.manifest.read_text())
                    self.mutate(suffix, lambda files: files.pop(name.replace(".", "/") + extension))
                    self.assertNotEqual(0, self.inventory())

    def test_malformed_or_absent_declarations_fail_even_with_matching_manifest(self):
        for names in [None, [], ACCESS[:-1], ACCESS + [ACCESS[0]], ACCESS + [ACCESS_PREFIX + "Sibling"],
                      ACCESS[:-1] + [ACCESS_PREFIX + "Sibling"]]:
            with self.subTest(names=names):
                metadata = self.expected["compatibility"]
                metadata.pop("access.public-api", None)
                if names is not None:
                    metadata["access.public-api"] = ",".join(names)
                payload = "\n".join(f"{k}={v}" for k, v in metadata.items()).encode()
                self.mutate(".jar", lambda files: files.update({META: payload}))
                self.assertNotEqual(0, self.inventory())

    def test_auth_declaration_stays_exact_in_the_expanded_contract(self):
        for value in ["AuthenticatedActor", "AuthenticatedActor,AuthenticatedActor,OrcaProtectedCommand",
                      "AuthenticatedActor,EnableOrcaEmbeddedAuth,OrcaProtectedCommand,Internal"]:
            with self.subTest(value=value):
                metadata = self.expected["compatibility"]
                metadata["embedded-auth.public-api"] = value
                payload = "\n".join(f"{k}={v}" for k, v in metadata.items()).encode()
                self.mutate(".jar", lambda files: files.update({META: payload}))
                self.assertNotEqual(0, self.inventory())

    def test_no_reactor_access_fixture_in_components(self):
        for suffix, item in [(".jar", "AccessHosts$Recorder.class"), ("-sources.jar", "AccessHosts.java"),
                             ("-javadoc.jar", "AccessHosts.Command.html")]:
            with self.subTest(suffix=suffix):
                make_fixture(self.repo, self.manifest)
                self.expected = json.loads(self.manifest.read_text())
                self.mutate(suffix, lambda files: files.update({"io/github/oneofwolvesbilly/accessfixture/" + item: b"x"}))
                self.assertNotEqual(0, self.inventory())

    def test_complete_reports_preserve_provenance_and_old_suites(self):
        self.assertEqual(0, self.reports())
        evidence = json.loads(self.output.read_text())
        self.assertEqual(COMMIT, evidence["sourceCommit"])
        self.assertEqual("base-only", evidence["sourceCommitRole"])
        self.assertEqual(self.expected["coordinate"], evidence["coordinate"])
        self.assertEqual(self.expected["sha256"], evidence["sha256"])
        self.assertFalse(evidence["releaseComplete"])
        legacy = {"PublishedArtifactConsumerTest": 4, "AuditPublicCompilationTest": 3,
                  "AuditArtifactConsumerTest": 6, "AuditArtifactFailureMatrixTest": 4,
                  "ConsumerRuntimeFailureTest": 4}
        self.assertEqual({**legacy, **ACCESS_SUITES}, evidence["consumerTests"])

    def test_legacy_reports_alone_are_insufficient(self):
        for name in ACCESS_SUITES:
            self.report(name).unlink()
        self.assertNotEqual(0, self.reports())
        self.assertFalse(self.output.exists())

    def test_each_suite_is_required_current_complete_and_clean(self):
        for name, count in ACCESS_SUITES.items():
            report = self.report(name)
            original = report.read_text()
            changes = {"missing": None, "wrong-suite": original.replace(name, "AuditArtifactConsumerTest"),
                       "old-version": original.replace(VERSION, "0.1.0"),
                       "short": original.replace(f'tests="{count}"', f'tests="{count-1}"')}
            for key in ["skipped", "errors", "failures"]:
                changes[key] = original.replace(f'{key}="0"', f'{key}="1"')
            for case, value in changes.items():
                with self.subTest(name=name, case=case):
                    self.output.unlink(missing_ok=True)
                    if value is None:
                        report.unlink()
                    else:
                        report.write_text(value)
                    self.assertNotEqual(0, self.reports())
                    self.assertFalse(self.output.exists())
            report.write_text(original)
