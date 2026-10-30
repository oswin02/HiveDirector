"""Tests for tools/release-notes.py. Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import unittest

_spec = importlib.util.spec_from_file_location(
    "release_notes", os.path.join(os.path.dirname(os.path.abspath(__file__)), "release-notes.py"))
release_notes = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(release_notes)
notes_for = release_notes.notes_for
ReleaseNotesError = release_notes.ReleaseNotesError

CHANGELOG = """# Changelog

Intro text.

## [Unreleased]

## [0.2.0] – 2026-11-15

### Deutsch

#### Neu
- Völker anlegen.

### English

#### New
- Create colonies.

## [0.1.0] – 2026-10-30

### Deutsch

#### Neu
- Erste Version.

### English

#### New
- First version.
"""


class NotesForTest(unittest.TestCase):

    def test_returns_the_section_of_the_version_without_its_heading(self):
        notes = notes_for(CHANGELOG, "0.2.0")
        self.assertEqual(
            "### Deutsch\n\n#### Neu\n- Völker anlegen.\n\n### English\n\n#### New\n- Create colonies.\n",
            notes)

    def test_last_section_runs_to_the_end_of_the_file(self):
        notes = notes_for(CHANGELOG, "0.1.0")
        self.assertTrue(notes.startswith("### Deutsch"))
        self.assertTrue(notes.endswith("- First version.\n"))

    def test_does_not_match_a_version_that_only_starts_the_same(self):
        with self.assertRaisesRegex(ReleaseNotesError, "0.1"):
            notes_for(CHANGELOG, "0.1")

    def test_missing_version_fails(self):
        with self.assertRaisesRegex(ReleaseNotesError, "no section"):
            notes_for(CHANGELOG, "0.3.0")

    def test_section_without_entries_fails(self):
        changelog = "## [0.3.0] – 2026-12-01\n\n### Deutsch\n\n### English\n\n## [0.2.0] – 2026-11-15\n- x\n"
        with self.assertRaisesRegex(ReleaseNotesError, "no entries"):
            notes_for(changelog, "0.3.0")

    def test_section_without_english_part_fails(self):
        changelog = "## [0.3.0] – 2026-12-01\n\n### Deutsch\n\n#### Neu\n- Etwas.\n"
        with self.assertRaisesRegex(ReleaseNotesError, "### English"):
            notes_for(changelog, "0.3.0")

    def test_section_without_german_part_fails(self):
        changelog = "## [0.3.0] – 2026-12-01\n\n### English\n\n#### New\n- Something.\n"
        with self.assertRaisesRegex(ReleaseNotesError, "### Deutsch"):
            notes_for(changelog, "0.3.0")

    def test_german_part_must_come_first(self):
        changelog = ("## [0.3.0] – 2026-12-01\n\n### English\n\n#### New\n- Something.\n\n"
                     "### Deutsch\n\n#### Neu\n- Etwas.\n")
        with self.assertRaisesRegex(ReleaseNotesError, "before"):
            notes_for(changelog, "0.3.0")


if __name__ == "__main__":
    unittest.main()
