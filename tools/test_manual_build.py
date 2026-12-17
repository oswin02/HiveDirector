"""Tests for tools/manual-build.py. Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import re
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
_spec = importlib.util.spec_from_file_location("manual_build", os.path.join(HERE, "manual-build.py"))
manual_build = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(manual_build)

CHANGELOG = """# Changelog

## [Unreleased]

## [0.29.0] – 2026-11-19

### Deutsch

## [0.28.0] – 2026-11-19
"""


class MarkdownTest(unittest.TestCase):
    """UM-10: the chapters are Markdown; the PDF is made from them."""

    def html(self, text):
        return manual_build.markdown_to_html(text, "/pictures")

    def test_headings_paragraphs_and_inline_marks(self):
        html = self.html("# Title\n\nA **bold**, an *italic* and a `code` word.\n\n## Part\n")

        self.assertIn("<h1>Title</h1>", html)
        self.assertIn("<p>A <strong>bold</strong>, an <em>italic</em> and a <code>code</code> word.</p>", html)
        self.assertIn("<h2>Part</h2>", html)

    def test_lists_bulleted_and_numbered(self):
        html = self.html("- one\n- two\n\n1. first\n2. second\n")

        self.assertIn("<ul><li>one</li><li>two</li></ul>", html)
        self.assertIn("<ol><li>first</li><li>second</li></ol>", html)

    def test_an_indented_list_belongs_to_the_item_above_it(self):
        html = self.html("1. Enter:\n   - one\n   - two\n2. Save.\n")

        self.assertEqual("<ol><li>Enter:<ul><li>one</li><li>two</li></ul></li><li>Save.</li></ol>", html)

    def test_a_table_has_a_header_row(self):
        html = self.html("| Name | Use |\n|---|---|\n| Ab | cd |\n")

        self.assertIn("<table>", html)
        self.assertIn("<th>Name</th><th>Use</th>", html)
        self.assertIn("<td>Ab</td><td>cd</td>", html)

    def test_a_quote_becomes_a_box_for_a_tip_or_a_warning(self):
        html = self.html("> **Tip:** Start at once.\n> No account needed.\n\nNext paragraph.\n")

        self.assertIn("<blockquote><strong>Tip:</strong> Start at once. No account needed.</blockquote>", html)
        self.assertIn("<p>Next paragraph.</p>", html)

    def test_a_picture_becomes_a_figure_with_its_caption(self):
        html = manual_build.markdown_to_html("![The list](../../screenshots/de/phone/6.png)\n", "/repo/docs/manual/de")

        self.assertIn('<figure><img src="file:///repo/docs/screenshots/de/phone/6.png" alt="The list"><figcaption>The list</figcaption></figure>', html)

    def test_text_is_escaped_and_the_screen_marks_are_dropped(self):
        html = self.html("<!-- screen: Colony list -->\n\nA < B & C\n")

        self.assertNotIn("screen:", html)
        self.assertIn("<p>A &lt; B &amp; C</p>", html)


class DocumentTest(unittest.TestCase):

    def repo(self, files):
        root = tempfile.mkdtemp()
        for path, text in files.items():
            full = os.path.join(root, path)
            os.makedirs(os.path.dirname(full), exist_ok=True)
            with open(full, "w", encoding="utf-8") as f:
                f.write(text)
        return root

    def test_the_version_is_the_newest_section_that_is_not_unreleased(self):
        self.assertEqual(("0.29.0", "2026-11-19"), manual_build.latest_version(CHANGELOG))

    def test_no_released_version_is_an_error(self):
        with self.assertRaises(manual_build.ManualError):
            manual_build.latest_version("# Changelog\n\n## [Unreleased]\n")

    def test_title_page_table_of_contents_and_chapters_in_file_order(self):
        root = self.repo({
            "docs/manual/de/02-hives.md": "# Beuten\n\nText B\n",
            "docs/manual/de/01-start.md": "# Erste Schritte\n\nText A\n",
        })

        html = manual_build.document_html(root, "de", "0.29.0", "2026-11-19")

        self.assertIn("HiveDirector", html)
        self.assertIn("0.29.0", html)
        self.assertIn("2026-11-19", html)
        self.assertLess(html.index("Erste Schritte"), html.index("Beuten"))
        self.assertIn('<a href="#ch-01">', html)
        self.assertIn('<h1 id="ch-01"><span class="no">1</span><span class="t">Erste Schritte</span></h1>', html)
        self.assertIn('<h1 id="ch-02"><span class="no">2</span><span class="t">Beuten</span></h1>', html)
        self.assertIn('lang="de"', html)

    def test_the_words_of_the_title_page_come_from_the_language_folder_else_english(self):
        root = self.repo({
            "docs/manual/de/01-start.md": "# Start\n",
            "docs/manual/de/title.txt": "title=Betriebsanleitung\nversion=Version\ndate=Stand\ncontents=Inhalt\n",
            "docs/manual/fr/01-start.md": "# Début\n",
        })

        german = manual_build.document_html(root, "de", "1.0.0", "2026-01-01")
        french = manual_build.document_html(root, "fr", "1.0.0", "2026-01-01")

        self.assertIn("Betriebsanleitung", german)
        self.assertIn("Stand 2026-01-01", german)
        self.assertIn("Inhalt", german)
        self.assertIn("User manual", french)

    def test_the_cover_shows_the_app_icon_when_there_is_one(self):
        icon = "fastlane/metadata/android/en-US/images/icon.png"
        root = self.repo({"docs/manual/en/01-start.md": "# Start\n", icon: "png"})

        html = manual_build.document_html(root, "en", "1.0.0", "2026-01-01")

        self.assertIn('<div class="cover"', html)
        self.assertIn(f'<img src="file://{os.path.join(root, icon)}"', html)
        self.assertIn("Version 1.0.0", html)

    def test_the_cover_works_without_an_icon(self):
        root = self.repo({"docs/manual/en/01-start.md": "# Start\n"})

        html = manual_build.document_html(root, "en", "1.0.0", "2026-01-01")

        self.assertIn('<div class="cover"', html)
        self.assertNotIn("<img", html)

    def test_the_languages_are_the_folders_with_chapters_not_the_pdf_folder(self):
        root = self.repo({
            "docs/manual/de/01-start.md": "# Start\n",
            "docs/manual/en/01-start.md": "# Start\n",
            "docs/manual/pdf/manual-de.pdf": "x",
            "docs/manual/empty/readme.txt": "x",
        })

        self.assertEqual(["de", "en"], manual_build.languages(root))

    @unittest.skipUnless(importlib.util.find_spec("weasyprint"), "WeasyPrint is only installed for the release")
    def test_a_pdf_is_written(self):
        root = self.repo({"docs/manual/en/01-start.md": "# Start\n\nHello\n", "CHANGELOG.md": CHANGELOG})

        out = manual_build.build(root, "en", "0.29.0", "2026-11-19")

        with open(out, "rb") as f:
            self.assertEqual(b"%PDF", f.read(4))
        self.assertEqual(os.path.join(root, "docs", "manual", "pdf", "manual-en.pdf"), out)


class WiringTest(unittest.TestCase):
    """UM-02, UM-10: the build copies the PDFs into the assets; the release step installs the tool."""

    def test_the_gradle_build_copies_the_pdfs_into_the_assets_of_the_app(self):
        with open(os.path.join(HERE, "..", "app", "build.gradle.kts"), encoding="utf-8") as f:
            build = f.read()

        self.assertIn("docs/manual/pdf", build)
        self.assertIn("assets", build)

    def read(self, *path):
        with open(os.path.join(HERE, "..", *path), encoding="utf-8") as f:
            return f.read()

    def jobs(self):
        """The jobs of the release workflow by name."""
        parts = re.split(r"(?m)^  ([a-z][a-z-]*):\n", self.read(".github", "workflows", "release.yml").split("\njobs:\n", 1)[1])
        return dict(zip(parts[1::2], parts[2::2]))

    def test_the_pdfs_are_not_committed(self):
        self.assertRegex(self.read(".gitignore"), r"(?m)^docs/manual/pdf/$")

    def test_the_release_builds_the_pdfs_in_a_job_without_secrets(self):
        manual = self.jobs()["manual"]

        self.assertIn("pip install -r tools/requirements-manual.txt", manual)
        self.assertIn("tools/manual-build.py", manual)
        self.assertNotIn("secrets.", manual)

    def test_the_app_is_built_with_the_pdfs_and_the_release_fails_without_them(self):
        build = self.jobs()["build"]

        self.assertRegex(build, r"needs: \[?manual\]?")
        self.assertLess(build.index("path: docs/manual/pdf"), build.index("./gradlew assembleRelease"))
        self.assertIn("assets/manual-$language.pdf", build)

    def test_the_github_release_has_the_pdfs(self):
        jobs = self.jobs()

        self.assertIn('dist/HiveDirector-manual-$language-$VERSION.pdf', jobs["build"])
        self.assertIn("dist/HiveDirector-manual-*.pdf", jobs["publish"])

    def test_the_requirements_pin_weasyprint(self):
        with open(os.path.join(HERE, "requirements-manual.txt"), encoding="utf-8") as f:
            self.assertRegex(f.read(), r"(?m)^weasyprint==\d+\.\d+")


if __name__ == "__main__":
    unittest.main()
