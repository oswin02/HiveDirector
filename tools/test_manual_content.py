"""Tests for the content of the user manual (docs/02-features/user-manual.md, UM-05, UM-06, UM-07, UM-10). Run: python3 -m unittest discover -s tools"""
import glob
import importlib.util
import os
import re
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
_spec = importlib.util.spec_from_file_location("manual_check", os.path.join(HERE, "manual-check.py"))
manual_check = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(manual_check)

CHAPTERS = [
    "01-first-steps.md", "02-apiaries-and-hives.md", "03-labels-and-qr-codes.md", "04-colonies.md", "05-inspections.md",
    "06-tasks-and-due-items.md", "07-queens-and-breeding.md", "08-honey-harvest.md", "09-business.md", "10-sync-and-backup.md",
    "11-settings.md", "12-error-report.md", "13-data-protection-and-legal-notes.md", "14-troubleshooting.md",
]


def read(language, name):
    with open(os.path.join(ROOT, "docs", "manual", language, name), encoding="utf-8") as f:
        return f.read()


class ManualContentTest(unittest.TestCase):

    def test_um_05_every_language_has_the_fourteen_chapters_in_this_order(self):
        for language in manual_check.app_languages(ROOT):
            names = sorted(os.path.basename(p) for p in glob.glob(os.path.join(ROOT, "docs", "manual", language, "*.md")))
            self.assertEqual(CHAPTERS, names, language)

    def test_um_05_a_chapter_explains_before_it_lists_steps(self):
        # Every chapter starts with a title and a paragraph, not with a list or a table.
        for language in manual_check.app_languages(ROOT):
            for name in CHAPTERS:
                lines = [line for line in read(language, name).splitlines()[1:] if line.strip()]
                self.assertRegex(lines[0], r"^[A-ZÄÖÜ]", f"{language}/{name} starts with: {lines[0][:40]}")

    def test_um_06_every_screen_of_the_screens_list_is_named_in_every_language(self):
        self.assertEqual([], manual_check.problems(ROOT))

    def test_um_06_the_manual_names_no_module_class_or_criterion(self):
        forbidden = re.compile(r"\b(feature:|:core|ViewModel|Composable|[A-Z]{2,3}-\d{2}\b)")
        for language in manual_check.app_languages(ROOT):
            for name in CHAPTERS:
                text = re.sub(r"<!--.*?-->", "", read(language, name), flags=re.S)
                self.assertIsNone(forbidden.search(text), f"{language}/{name}: {forbidden.search(text)}")

    def test_um_07_the_manual_shows_screenshots_with_a_caption_in_its_own_language(self):
        for language in manual_check.app_languages(ROOT):
            pictures = []
            for name in CHAPTERS:
                pictures += re.findall(r"!\[([^\]]+)\]\(([^)]+)\)", read(language, name))
            self.assertGreaterEqual(len(pictures), 15, language)
            for caption, target in pictures:
                self.assertTrue(caption.strip(), target)
                self.assertTrue(os.path.basename(target).startswith(language + "-"), target)
                self.assertTrue(os.path.isfile(os.path.join(ROOT, "docs", "manual", language, target)), target)

    def test_um_07_the_first_chapter_shows_the_tablet_view_in_its_own_language(self):
        for language in manual_check.app_languages(ROOT):
            self.assertRegex(read(language, "01-first-steps.md"), rf"\]\(\.\./\.\./screenshots/{language}-tablet10-[a-z0-9-]+\.png\)", language)

    def test_um_10_the_pdf_of_every_language_is_built_and_the_rule_is_in_claude_md(self):
        for language in manual_check.app_languages(ROOT):
            path = os.path.join(ROOT, "docs", "manual", "pdf", f"manual-{language}.pdf")
            self.assertTrue(os.path.isfile(path), path)
            with open(path, "rb") as f:
                self.assertEqual(b"%PDF", f.read(4))
        with open(os.path.join(ROOT, "CLAUDE.md"), encoding="utf-8") as f:
            self.assertIn("## User Manual", f.read())
        with open(os.path.join(ROOT, ".claude", "skills", "milestone-release", "SKILL.md"), encoding="utf-8") as f:
            self.assertIn("manual-build.py", f.read())


if __name__ == "__main__":
    unittest.main()
