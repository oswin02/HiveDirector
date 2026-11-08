"""Tests for tools/coverage-summary.py. Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location(
    "coverage_summary", os.path.join(os.path.dirname(os.path.abspath(__file__)), "coverage-summary.py"))
coverage_summary = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(coverage_summary)

REPORT = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<report name="x">
  <package name="a">
    <class name="a/A"><counter type="LINE" missed="1" covered="1"/></class>
    <counter type="LINE" missed="5" covered="5"/>
  </package>
  <counter type="INSTRUCTION" missed="10" covered="90"/>
  <counter type="BRANCH" missed="1" covered="3"/>
  <counter type="LINE" missed="5" covered="15"/>
</report>
"""


class CoverageSummaryTest(unittest.TestCase):

    def write(self, root, module, text=REPORT):
        path = os.path.join(root, *module.split(":")[1:], "build", "reports", "coverage", "report.xml")
        os.makedirs(os.path.dirname(path))
        with open(path, "w", encoding="utf-8") as f:
            f.write(text)

    def test_line_and_branch_coverage_come_from_the_totals_of_the_report(self):
        root = tempfile.mkdtemp()
        self.write(root, ":core:model")

        self.assertEqual([("core/model", 15, 20, 3, 4)], coverage_summary.modules(root))

    def test_the_table_has_a_row_per_module_and_a_total(self):
        rows = [("core/model", 15, 20, 3, 4), ("app", 5, 20, 0, 0)]

        self.assertEqual(
            ["| Module | Lines | Branches |", "|---|---|---|", "| app | 25 % | – |", "| core/model | 75 % | 75 % |", "| **All** | 50 % | 75 % |"],
            coverage_summary.table(rows),
        )

    def test_the_merged_report_of_all_modules_is_the_total(self):
        root = tempfile.mkdtemp()
        self.write(root, ":core:model")
        path = os.path.join(root, "build", "reports", "coverage", "report.xml")
        os.makedirs(os.path.dirname(path))
        with open(path, "w", encoding="utf-8") as f:
            f.write(REPORT.replace('type="LINE" missed="5" covered="15"', 'type="LINE" missed="2" covered="18"'))

        rows = coverage_summary.modules(root)

        self.assertEqual([("core/model", 15, 20, 3, 4)], rows)
        self.assertEqual("| **All modules** | 90 % | 75 % |", coverage_summary.table(rows, coverage_summary.merged(root))[-1])


if __name__ == "__main__":
    unittest.main()
