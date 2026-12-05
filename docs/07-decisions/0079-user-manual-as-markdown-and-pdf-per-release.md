# 0079 – User Manual as Markdown, PDF Made Per Release

Date: 2026-11-19. Status: accepted; since [0114](0114-less-repository-growth.md) the PDFs are made in the release and not committed.

## Context
The owner wants a complete operating manual, openable as a PDF from the app, in every language of the app, and kept up to date. The app is offline first, has no account and no server of its own, and has German and English (more later, requirements). A manual that is written once goes stale within a few releases; the changelog and the screenshots already show how this project avoids that: a rule in CLAUDE.md, a check, and an automatic step at the release.

No PDF tool is installed on the development machine or in the CI. Android's `PdfDocument` can write PDFs on the phone (the labels do), but it only draws; headings, wrapping, tables and pictures would be built by hand.

## Decision
- The source of the manual is **Markdown**, one file per chapter, per language, in `docs/manual/<language>/`. It is read and reviewed like the other documents.
- The **PDF is made before the release, not on the phone and not at every build**: `tools/manual-build.py` renders the Markdown and the screenshots of the release into one PDF per language, with title page (app name, version, date), table of contents and page numbers. The PDFs are committed under `docs/manual/pdf/` with the release, like the screenshots (ADR 0020), and the Gradle build copies them into the app's assets. Ordinary builds and the CI need no PDF tool; the release step needs one (WeasyPrint, installed with pip; `tools/requirements-manual.txt`). The Markdown is converted by the tool itself, so the tool tests need no package.
- The entry "User manual" in "More" opens the PDF of the app's language through the phone's PDF viewer (a read-only copy in the cache, shared with `FileProvider`); a language without a manual falls back to English.
- **Keeping it current** is enforced: `tools/manual-check.py` in the CI (same chapters in every language, every screen of the screens list named), the rule "a change users notice changes the manual in every language" in CLAUDE.md, and an item in the milestone check.

## Alternatives
- **PDF written on the phone from the Markdown:** needs no tool, always the app's language and version, but the layout (wrapping, tables, pictures, table of contents) has to be programmed and tested on the phone, with Robolectric unable to create PDFs. Rejected: a lot of code for a worse result.
- **PDF built at every Gradle build:** the manual can never be older than the code, but every developer machine and the CI would need the PDF tool, and every build would become slower. Rejected; the check and the release step give the same safety.
- **Manual as a web page or as HTML in a WebView:** easy to update, but not a PDF and not offline. Rejected.
- **Only German and English text in string resources:** a manual of dozens of pages does not belong into `strings.xml`; Markdown files are easier to write, diff and translate.

## Consequences
- New criteria UM-01 to UM-10 ([user manual](../02-features/user-manual.md)); the screens list gets the entry; the milestone check, the milestone-release skill and CLAUDE.md get the manual step; the CI gets `manual-check`.
- The APK grows by the PDFs of both languages (a few MB with the screenshots).
- A language added later needs its chapters (checked) and its screenshots (the tour records them per language).
- The manual describes the gate as built; when the gate is removed, the manual changes in the same task.
