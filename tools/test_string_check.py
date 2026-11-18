"""Tests for tools/string-check.py. Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location(
    "string_check", os.path.join(os.path.dirname(os.path.abspath(__file__)), "string-check.py"))
string_check = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(string_check)


class StringCheckTest(unittest.TestCase):
    """docs/05-ui/ui-patterns.md: the resources of all modules are merged, a name used twice shows the wrong text."""

    def repo(self, files):
        root = tempfile.mkdtemp()
        for path, names in files.items():
            full = os.path.join(root, path)
            os.makedirs(os.path.dirname(full), exist_ok=True)
            with open(full, "w", encoding="utf-8") as f:
                f.write("<resources>\n" + "".join(names) + "</resources>\n")
        return root

    def test_a_string_name_in_two_modules_is_listed_with_both(self):
        root = self.repo({
            "feature/sales/src/main/res/values/strings.xml": ['<string name="stock_title">Honey stock</string>\n'],
            "feature/stock/src/main/res/values/strings.xml": ['<string name="stock_title">Stock</string>\n'],
        })

        self.assertEqual(["stock_title is in feature/sales, feature/stock"], string_check.problems(root))

    def test_plurals_count_as_names_too(self):
        root = self.repo({
            "feature/sales/src/main/res/values/strings.xml": ['<plurals name="jars"><item quantity="one">%d jar</item></plurals>\n'],
            "app/src/main/res/values/strings.xml": ['<string name="jars">Jars</string>\n'],
        })

        self.assertEqual(["jars is in app, feature/sales"], string_check.problems(root))

    def test_the_same_name_in_the_languages_of_one_module_is_fine(self):
        root = self.repo({
            "feature/sales/src/main/res/values/strings.xml": ['<string name="sales_title">Sales</string>\n'],
            "feature/sales/src/main/res/values-de/strings.xml": ['<string name="sales_title">Verkauf</string>\n'],
        })

        self.assertEqual([], string_check.problems(root))

    def test_the_repository_has_no_string_name_twice(self):
        self.assertEqual([], string_check.problems())


if __name__ == "__main__":
    unittest.main()
