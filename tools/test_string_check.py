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

        self.assertEqual(["stock_title is in feature/sales, feature/stock"], string_check.duplicates(root))

    def test_plurals_count_as_names_too(self):
        root = self.repo({
            "feature/sales/src/main/res/values/strings.xml": ['<plurals name="jars"><item quantity="one">%d jar</item></plurals>\n'],
            "app/src/main/res/values/strings.xml": ['<string name="jars">Jars</string>\n'],
        })

        self.assertEqual(["jars is in app, feature/sales"], string_check.duplicates(root))

    def test_the_same_name_in_the_languages_of_one_module_is_fine(self):
        root = self.repo({
            "feature/sales/src/main/res/values/strings.xml": ['<string name="sales_title">Sales</string>\n'],
            "feature/sales/src/main/res/values-de/strings.xml": ['<string name="sales_title">Verkauf</string>\n'],
        })

        self.assertEqual([], string_check.duplicates(root))

    def test_a_name_without_the_module_name_in_front_is_listed(self):
        root = self.repo({
            "feature/logbook/src/main/res/values/strings.xml": ['<string name="trip_date">Date</string>\n'],
            "app/src/main/res/values/strings.xml": ['<string name="nav_more">More</string>\n', '<string name="app_name">HiveDirector</string>\n'],
        })

        self.assertEqual(
            ["nav_more in app does not start with app_", "trip_date in feature/logbook does not start with logbook_"],
            string_check.problems(root))

    def test_the_core_modules_share_the_prefix_core(self):
        root = self.repo({
            "core/ui/src/main/res/values/strings.xml": ['<string name="core_save">Save</string>\n', '<string name="ui_delete">Delete</string>\n'],
        })

        self.assertEqual(["ui_delete in core/ui does not start with core_"], string_check.problems(root))

    def test_the_documented_names_of_the_sales_module_are_accepted(self):
        root = self.repo({
            "feature/sales/src/main/res/values/strings.xml": ['<string name="sale_date">Date</string>\n', '<string name="jars">Jars</string>\n'],
        })

        self.assertEqual(["jars in feature/sales does not start with sales_"], string_check.problems(root))

    def test_the_repository_has_no_string_name_twice_or_without_its_module_prefix(self):
        self.assertEqual([], string_check.problems())


if __name__ == "__main__":
    unittest.main()
