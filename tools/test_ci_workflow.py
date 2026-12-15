import os
import re
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))


class CiWorkflowTest(unittest.TestCase):
    """ADR 0115: the CI runs in parallel jobs with limits of their own."""

    def jobs(self):
        with open(os.path.join(HERE, "..", ".github", "workflows", "ci.yml"), encoding="utf-8") as f:
            text = f.read()
        parts = re.split(r"(?m)^  ([a-z][a-z-]*):\n", text.split("\njobs:\n", 1)[1])
        return dict(zip(parts[1::2], parts[2::2]))

    def timeout(self, job):
        return int(re.search(r"timeout-minutes: (\d+)", job).group(1))

    def test_tests_lint_and_bundle_are_separate_jobs(self):
        jobs = self.jobs()

        self.assertIn("./gradlew test", jobs["test"])
        self.assertIn("tools/manual-check.py", jobs["test"])
        self.assertIn("unittest discover", jobs["test"])
        self.assertIn("lintDebug", jobs["lint"])
        self.assertIn("bundleRelease", jobs["bundle"])
        self.assertIn("tools/dex-check.py", jobs["bundle"])
        for name in ("test", "lint", "bundle"):
            self.assertIn("needs: changes", jobs[name])
        self.assertNotIn("lintDebug", jobs["test"])
        self.assertNotIn("bundleRelease", jobs["test"])

    def test_the_test_job_fails_when_a_criterion_has_no_test(self):
        self.assertIn("python3 tools/criteria-check.py", self.jobs()["test"])

    def test_the_test_job_checks_the_file_sizes(self):
        self.assertIn("python3 tools/file-size-check.py", self.jobs()["test"])

    def test_the_bundle_does_not_run_lint_again(self):
        self.assertIn("-x lintVitalRelease", self.jobs()["bundle"])

    def test_no_job_stays_near_the_old_limit(self):
        for name in ("test", "lint", "bundle"):
            self.assertLessEqual(self.timeout(self.jobs()[name]), 30, name)

    def text(self):
        with open(os.path.join(HERE, "..", ".github", "workflows", "ci.yml"), encoding="utf-8") as f:
            return f.read()

    def test_pull_requests_to_main_are_checked_without_secrets_or_write_access(self):
        """ADR 0123."""
        triggers = self.text().split("\non:\n", 1)[1].split("\npermissions:", 1)[0]

        self.assertRegex(triggers, r"(?m)^  pull_request:\n    branches: \[main\]$")
        self.assertNotIn("pull_request_target", self.text())
        self.assertNotRegex(self.text(), r"\$\{\{\s*secrets\b")
        self.assertNotRegex(self.text(), r"(?m)^\s+[a-z-]+: write$")

    def test_the_test_job_runs_the_checks_that_contributing_asks_for(self):
        for tool in ("string-check.py", "module-check.py"):
            self.assertIn("python3 tools/" + tool, self.jobs()["test"])


if __name__ == "__main__":
    unittest.main()
