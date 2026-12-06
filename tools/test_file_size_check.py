"""Files in core/data stay short (ADR 0119). Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import tempfile
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
spec = importlib.util.spec_from_file_location("file_size_check", os.path.join(ROOT, "tools", "file-size-check.py"))
check = importlib.util.module_from_spec(spec)
spec.loader.exec_module(check)


def violations_of(line_count, limit=400):
    with tempfile.TemporaryDirectory() as d:
        path = os.path.join(d, "Big.kt")
        with open(path, "w", encoding="utf-8") as f:
            f.write("val x = 1\n" * line_count)
        return check.violations([path], limit)


class FileSizeCheckTest(unittest.TestCase):

    def test_a_file_over_the_limit_is_found(self):
        self.assertEqual(1, len(violations_of(401)))

    def test_a_file_at_the_limit_is_allowed(self):
        self.assertEqual([], violations_of(400))

    def test_the_repository_has_no_file_over_the_limit(self):
        self.assertEqual([], check.violations(check.sources()))
