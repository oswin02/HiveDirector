"""Tests for tools/store-check.py. Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location(
    "store_check", os.path.join(os.path.dirname(os.path.abspath(__file__)), "store-check.py"))
store_check = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(store_check)


class StoreCheckTest(unittest.TestCase):

    def listing(self, title="HiveDirector", short="Short text", full="Full text"):
        root = tempfile.mkdtemp()
        for locale in ("de-DE", "en-US"):
            folder = os.path.join(root, locale)
            os.makedirs(folder)
            for name, text in (("title.txt", title), ("short_description.txt", short), ("full_description.txt", full)):
                if text is not None:
                    with open(os.path.join(folder, name), "w", encoding="utf-8") as f:
                        f.write(text + "\n")
        return root

    def test_texts_within_the_limits_pass(self):
        self.assertEqual([], store_check.problems(self.listing(title="x" * 30, short="y" * 80, full="z" * 4000)))

    def test_the_trailing_line_break_does_not_count(self):
        self.assertEqual([], store_check.problems(self.listing(short="ü" * 80)))

    def test_too_long_texts_are_reported_per_language(self):
        found = store_check.problems(self.listing(title="x" * 31, short="y" * 81, full="z" * 4001))

        self.assertEqual(6, len(found))
        self.assertTrue(any("de-DE/title.txt" in p and "31" in p for p in found))

    def test_missing_and_empty_texts_are_reported(self):
        found = store_check.problems(self.listing(short=None, full=""))

        self.assertTrue(any("en-US/short_description.txt" in p and "missing" in p for p in found))
        self.assertTrue(any("de-DE/full_description.txt" in p and "empty" in p for p in found))

    def test_both_languages_are_required(self):
        root = self.listing()
        os.rename(os.path.join(root, "en-US"), os.path.join(root, "fr-FR"))

        self.assertTrue(any("en-US" in p for p in store_check.problems(root)))

    def test_the_repository_listing_passes(self):
        self.assertEqual([], store_check.problems(store_check.LISTING))


if __name__ == "__main__":
    unittest.main()
