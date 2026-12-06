"""Compose tests never block the main thread with runBlocking (CLAUDE.md, ADR 0116). Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import tempfile
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
spec = importlib.util.spec_from_file_location("compose_blocking_check", os.path.join(ROOT, "tools", "compose-blocking-check.py"))
check = importlib.util.module_from_spec(spec)
spec.loader.exec_module(check)


def violations_in(text):
    with tempfile.TemporaryDirectory() as d:
        path = os.path.join(d, "SomeTest.kt")
        with open(path, "w", encoding="utf-8") as f:
            f.write(text)
        return check.violations([path])


class ComposeBlockingRuleTest(unittest.TestCase):

    def test_runBlocking_in_a_class_with_a_compose_rule_is_found(self):
        self.assertEqual(1, len(violations_in("val r = createComposeRule()\nfun t() = runBlocking { }\n")))

    def test_runBlocking_in_a_class_with_an_android_compose_rule_is_found(self):
        self.assertEqual(1, len(violations_in("val r = createAndroidComposeRule<A>()\nfun t() = runBlocking { }\n")))

    def test_runBlocking_without_a_compose_rule_is_allowed(self):
        self.assertEqual([], violations_in("fun t() = runBlocking { }\n"))

    def test_a_comment_that_names_runBlocking_is_allowed(self):
        self.assertEqual([], violations_in("val r = createComposeRule()\n// Not runBlocking: needs the main thread\n"))

    def test_the_rule_looks_at_the_tests(self):
        self.assertGreater(len(check.test_sources()), 100)

    def test_the_tests_of_the_repository_follow_the_rule(self):
        self.assertEqual([], check.violations(check.test_sources()))


if __name__ == "__main__":
    unittest.main()
