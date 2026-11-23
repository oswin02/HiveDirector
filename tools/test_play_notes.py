"""Tests for tools/play-notes.py. Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import tempfile
import unittest

_here = os.path.dirname(os.path.abspath(__file__))
_spec = importlib.util.spec_from_file_location("play_notes", os.path.join(_here, "play-notes.py"))
play_notes = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(play_notes)

CHANGELOG = """# Changelog

## [Unreleased]

## [0.2.0] – 2026-11-15

### Deutsch

#### Neu
- Völker **anlegen**: Auf der Seite **Völker** legst du ein Volk an.

#### Behoben
- Ein Absturz beim Drucken ist behoben.

### English

#### New
- Create **colonies**: On the **Colonies** page you create a colony.

#### Fixed
- A crash while printing is fixed.
"""


class PlayNotesTest(unittest.TestCase):
    def test_takes_one_language_and_drops_markdown(self):
        self.assertEqual(
            "• Völker anlegen: Auf der Seite Völker legst du ein Volk an.\n• Ein Absturz beim Drucken ist behoben.",
            play_notes.notes_for(CHANGELOG, "0.2.0", "de-DE"))
        self.assertEqual(
            "• Create colonies: On the Colonies page you create a colony.\n• A crash while printing is fixed.",
            play_notes.notes_for(CHANGELOG, "0.2.0", "en-US"))

    def test_keeps_whole_entries_within_the_limit(self):
        long_entry = "- " + "word " * 60
        changelog = f"## [1.0.0]\n\n### Deutsch\n{long_entry}\n{long_entry}\n- Kurz.\n\n### English\n- Short.\n"
        text = play_notes.notes_for(changelog, "1.0.0", "de-DE", limit=500)
        self.assertLessEqual(len(text), 500)
        self.assertTrue(text.endswith("word"))
        self.assertEqual(1, text.count("•"))

    def test_cuts_a_single_too_long_entry_at_a_word(self):
        changelog = "## [1.0.0]\n\n### Deutsch\n- " + "wort " * 200 + "\n\n### English\n- Short.\n"
        text = play_notes.notes_for(changelog, "1.0.0", "de-DE", limit=500)
        self.assertLessEqual(len(text), 500)
        self.assertTrue(text.endswith("wort…"))

    def test_missing_section_fails(self):
        with self.assertRaises(play_notes.ReleaseNotesError):
            play_notes.notes_for(CHANGELOG, "9.9.9", "de-DE")

    def test_writes_one_file_per_language(self):
        with tempfile.TemporaryDirectory() as out:
            play_notes.write_notes(CHANGELOG, "0.2.0", out)
            self.assertEqual({"whatsnew-de-DE", "whatsnew-en-US"}, set(os.listdir(out)))
            with open(os.path.join(out, "whatsnew-en-US"), encoding="utf-8") as file:
                self.assertTrue(file.read().startswith("• Create colonies"))


if __name__ == "__main__":
    unittest.main()
