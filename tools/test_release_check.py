"""Tests for tools/release-check.py (#276). Run: python3 -m unittest discover -s tools"""
import datetime
import importlib.util
import os
import subprocess
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location(
    "release_check", os.path.join(os.path.dirname(os.path.abspath(__file__)), "release-check.py"))
release_check = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(release_check)

NOW = datetime.datetime(2026, 12, 6, tzinfo=datetime.timezone.utc)
CHANGELOG = "# Changelog\n\n## [Unreleased]\n\n## [1.2.3] – 2026-12-06\n\n### Deutsch\n- Neu\n\n### English\n- New\n"


def git(root, *args):
    subprocess.run(["git", "-c", "user.name=t", "-c", "user.email=t@example.com", *args], cwd=root, check=True,
                   capture_output=True)


def repository(expires="2027-06-01T00:00:00.000Z", changelog=CHANGELOG, tag="annotated"):
    root = tempfile.mkdtemp()
    os.makedirs(os.path.join(root, "web", ".well-known"))
    with open(os.path.join(root, "CHANGELOG.md"), "w", encoding="utf-8") as f:
        f.write(changelog)
    with open(os.path.join(root, "web", ".well-known", "security.txt"), "w", encoding="utf-8") as f:
        f.write(f"Contact: mailto:a@example.com\nExpires: {expires}\n")
    git(root, "init", "-q")
    git(root, "add", ".")
    git(root, "commit", "-q", "-m", "release")
    if tag == "annotated":
        git(root, "tag", "-a", "v1.2.3", "-m", "HiveDirector 1.2.3")
    elif tag == "lightweight":
        git(root, "tag", "v1.2.3")
    return root


def findings(root, website=lambda: []):
    return release_check.check(root, "1.2.3", NOW, website)


class ReleaseCheckTest(unittest.TestCase):

    def test_a_complete_release_has_no_findings(self):
        self.assertEqual([], findings(repository()))

    def test_a_changed_file_is_a_finding(self):
        root = repository()
        with open(os.path.join(root, "CHANGELOG.md"), "a", encoding="utf-8") as f:
            f.write("\n")
        self.assertTrue(any("not clean" in f for f in findings(root)))

    def test_an_untracked_file_is_a_finding(self):
        root = repository()
        os.makedirs(os.path.join(root, "fastlane"))
        with open(os.path.join(root, "fastlane", "shot.png"), "w") as f:
            f.write("x")
        self.assertTrue(any("fastlane/" in f for f in findings(root)))

    def test_a_missing_changelog_section_is_a_finding(self):
        root = repository(changelog="# Changelog\n\n## [Unreleased]\n")
        self.assertTrue(any("CHANGELOG.md" in f for f in findings(root)))

    def test_an_expiry_that_is_close_is_a_finding(self):
        root = repository(expires="2027-01-15T00:00:00.000Z")
        self.assertTrue(any("Expires" in f for f in findings(root)))

    def test_an_expiry_that_is_past_is_a_finding(self):
        root = repository(expires="2026-01-01T00:00:00.000Z")
        self.assertTrue(any("Expires" in f for f in findings(root)))

    def test_an_expiry_too_far_ahead_is_a_finding(self):
        root = repository(expires="2029-01-01T00:00:00.000Z")
        self.assertTrue(any("Expires" in f for f in findings(root)))

    def test_a_website_that_differs_is_a_finding(self):
        self.assertEqual(["website: x differs"], findings(repository(), lambda: ["website: x differs"]))

    def test_a_missing_tag_is_a_finding(self):
        self.assertTrue(any("tag v1.2.3" in f for f in findings(repository(tag="none"))))

    def test_a_lightweight_tag_is_a_finding(self):
        self.assertTrue(any("annotated" in f for f in findings(repository(tag="lightweight"))))

    def test_a_tag_below_head_is_a_finding(self):
        root = repository()
        with open(os.path.join(root, "more.txt"), "w") as f:
            f.write("x")
        git(root, "add", ".")
        git(root, "commit", "-q", "-m", "later")
        self.assertTrue(any("HEAD" in f for f in findings(root)))


if __name__ == "__main__":
    unittest.main()
