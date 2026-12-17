"""Tests for tools/manual-check.py. Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location(
    "manual_check", os.path.join(os.path.dirname(os.path.abspath(__file__)), "manual-check.py"))
manual_check = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(manual_check)

SCREENS = """# Screens
| Area | Start screen | Purpose |
|---|---|---|
| Bees | Colony list | x |

## Screens
| Screen | Reached from | Shows / does | Criteria |
|---|---|---|---|
| Colony list | Bees | Cards | LF-04 |
| Colony detail | Colony list | Header | LF-08 |

## Other
"""


class ManualCheckTest(unittest.TestCase):
    """UM-08, UM-09: the same chapters in every language, every screen named, every picture there."""

    def repo(self, chapters, languages=("de",), screens=SCREENS, pictures=()):
        """chapters: {language: {file: text}}; the app has English (values/) and [languages]."""
        root = tempfile.mkdtemp()
        self.write(root, "docs/05-ui/screens-and-navigation.md", screens)
        self.write(root, "app/src/main/res/values/strings.xml", "<resources/>")
        for language in languages:
            self.write(root, f"app/src/main/res/values-{language}/strings.xml", "<resources/>")
        for language, files in chapters.items():
            for name, text in files.items():
                self.write(root, f"docs/manual/{language}/{name}", text)
        for picture in pictures:
            self.write(root, f"docs/screenshots/{picture}", "png")
        return root

    @staticmethod
    def write(root, path, text):
        full = os.path.join(root, path)
        os.makedirs(os.path.dirname(full), exist_ok=True)
        with open(full, "w", encoding="utf-8") as f:
            f.write(text)

    @staticmethod
    def chapter(title="Kapitel", screens=("Colony list", "Colony detail"), extra=""):
        marks = "".join(f"<!-- screen: {s} -->\n" for s in screens)
        return f"# {title}\n\n{marks}{extra}\n"

    def complete(self):
        return {
            "en": {"01-start.md": self.chapter("Start")},
            "de": {"01-start.md": self.chapter("Start")},
        }

    def test_no_chapters_yet_is_fine(self):
        self.assertEqual([], manual_check.problems(self.repo({})))

    def test_every_language_with_the_same_chapters_and_every_screen_named_is_fine(self):
        self.assertEqual([], manual_check.problems(self.repo(self.complete())))

    def test_a_language_of_the_app_without_a_manual_is_listed(self):
        root = self.repo({"en": {"01-start.md": self.chapter()}})

        self.assertEqual(["de: the app has this language, but docs/manual/de has no chapters"], manual_check.problems(root))

    def test_a_chapter_missing_in_a_language_is_listed(self):
        chapters = self.complete()
        chapters["en"]["02-hives.md"] = self.chapter("Hives", screens=())

        self.assertEqual(["de: lacks the chapter 02-hives.md"], manual_check.problems(self.repo(chapters)))

    def test_a_chapter_that_only_one_language_has_is_listed_in_the_other_too(self):
        chapters = self.complete()
        chapters["de"]["03-extra.md"] = self.chapter("Extra", screens=())

        self.assertEqual(["en: lacks the chapter 03-extra.md"], manual_check.problems(self.repo(chapters)))

    def test_a_language_folder_the_app_does_not_have_is_listed(self):
        chapters = self.complete()
        chapters["fr"] = {"01-start.md": self.chapter("Début")}

        self.assertEqual(["fr: docs/manual/fr is no language of the app"], manual_check.problems(self.repo(chapters)))

    def test_a_chapter_without_a_title_is_listed(self):
        chapters = self.complete()
        chapters["de"]["01-start.md"] = "Kein Titel\n\n<!-- screen: Colony list -->\n<!-- screen: Colony detail -->\n"

        self.assertEqual(["de/01-start.md: the first line is no title (# Title)"], manual_check.problems(self.repo(chapters)))

    def test_a_chapter_file_name_needs_its_number(self):
        chapters = self.complete()
        chapters["en"]["start.md"] = self.chapter("Start", screens=())
        chapters["de"]["start.md"] = self.chapter("Start", screens=())

        self.assertEqual(["en/start.md: the name is not NN-name.md", "de/start.md: the name is not NN-name.md"], manual_check.problems(self.repo(chapters)))

    def test_a_screen_that_a_language_never_names_is_listed(self):
        chapters = self.complete()
        chapters["de"]["01-start.md"] = self.chapter("Start", screens=("Colony list",))

        self.assertEqual(["de: no chapter names the screen 'Colony detail' (<!-- screen: Colony detail -->)"], manual_check.problems(self.repo(chapters)))

    def test_a_mark_for_a_screen_that_does_not_exist_is_listed(self):
        chapters = self.complete()
        chapters["en"]["01-start.md"] = self.chapter("Start", screens=("Colony list", "Colony detail", "Moon base"))

        self.assertEqual(["en/01-start.md: the screen 'Moon base' is not in the screens list"], manual_check.problems(self.repo(chapters)))

    def test_a_picture_that_is_missing_is_listed(self):
        chapters = self.complete()
        chapters["de"]["01-start.md"] = self.chapter("Start", extra="![Liste](../../screenshots/de/phone/6-colonies.png)")

        self.assertEqual(["de/01-start.md: the picture ../../screenshots/de/phone/6-colonies.png does not exist"], manual_check.problems(self.repo(chapters)))

    def test_a_picture_of_another_language_is_listed(self):
        chapters = self.complete()
        chapters["de"]["01-start.md"] = self.chapter("Start", extra="![List](../../screenshots/en/phone/6-colonies.png)")
        root = self.repo(chapters, pictures=["en/phone/6-colonies.png"])

        self.assertEqual(["de/01-start.md: the picture ../../screenshots/en/phone/6-colonies.png is not in the language of the chapter (screenshots/de/)"], manual_check.problems(root))

    def test_a_picture_that_exists_in_the_right_language_is_fine(self):
        chapters = self.complete()
        chapters["de"]["01-start.md"] = self.chapter("Start", extra="![Liste](../../screenshots/de/phone/6-colonies.png)")

        self.assertEqual([], manual_check.problems(self.repo(chapters, pictures=["de/phone/6-colonies.png"])))

    def test_the_repository_passes(self):
        self.assertEqual([], manual_check.problems())


if __name__ == "__main__":
    unittest.main()
