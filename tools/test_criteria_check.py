"""Tests for tools/criteria-check.py. Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location(
    "criteria_check", os.path.join(os.path.dirname(os.path.abspath(__file__)), "criteria-check.py"))
criteria_check = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(criteria_check)


def cid(prefix, number):
    """A criterion ID built at run time, so that the checks do not count this file as a test of it."""
    return f"{prefix}-{number:02d}"


A1, A2, A3, Z9 = cid("XA", 1), cid("XA", 2), cid("XA", 3), cid("XZ", 9)


class CriteriaCheckTest(unittest.TestCase):

    def repo(self, spec, tests):
        root = tempfile.mkdtemp()
        os.makedirs(os.path.join(root, "docs", "02-features"))
        with open(os.path.join(root, "docs", "02-features", "a.md"), "w", encoding="utf-8") as f:
            f.write(spec)
        for name, text in tests.items():
            path = os.path.join(root, name)
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w", encoding="utf-8") as f:
                f.write(text)
        return root

    SPEC = f"| ID | Criterion |\n|---|---|\n| {A1} | One. |\n| {A2} | Two. |\n| {A3} | *Removed 2026-11-01:* gone. |\n"

    def test_a_criterion_without_a_test_is_listed(self):
        root = self.repo(self.SPEC, {"m/src/test/kotlin/ATest.kt": f"fun `{A1} one`() {{}}"})

        self.assertEqual([f"{A2} has no test"], criteria_check.problems(root))

    def test_every_criterion_with_a_test_passes(self):
        root = self.repo(self.SPEC, {"m/src/test/kotlin/ATest.kt": f"// {A1}\nfun `{A2} two`() {{}}"})

        self.assertEqual([], criteria_check.problems(root))

    def test_the_repository_has_a_test_for_every_criterion(self):
        self.assertEqual([], criteria_check.problems())

    def test_a_test_naming_a_removed_or_unknown_criterion_is_listed(self):
        root = self.repo(self.SPEC, {"m/src/test/kotlin/ATest.kt": f"// {A1} {A2} {A3} {Z9}"})

        self.assertEqual([f"{A3} is named in tests, but removed", f"{Z9} is named in tests, but in no document"], criteria_check.problems(root))

    def test_build_folders_are_left_out(self):
        root = self.repo(self.SPEC, {"m/build/src/test/kotlin/ATest.kt": f"// {A1} {A2}"})

        self.assertEqual([f"{A1} has no test", f"{A2} has no test"], criteria_check.problems(root))


if __name__ == "__main__":
    unittest.main()
