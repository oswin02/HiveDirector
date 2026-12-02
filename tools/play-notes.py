#!/usr/bin/env python3
"""Write the Google Play release notes of one version from CHANGELOG.md.

One file per language, `whatsnew-de-DE` and `whatsnew-en-US`, at most 500 characters each (Play's limit).
The release workflow passes the folder to the Play upload as `whatsNewDirectory`.
See docs/07-decisions/0110-play-upload-to-internal-and-closed-test.md.

Run from the repository root:  python3 tools/play-notes.py X.Y.Z OUTPUT_DIR [CHANGELOG.md]
Exit code 1 if the section is missing, lacks a language or has no entry.
"""
import importlib.util
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
_spec = importlib.util.spec_from_file_location("release_notes", os.path.join(ROOT, "tools", "release-notes.py"))
_release_notes = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(_release_notes)
ReleaseNotesError = _release_notes.ReleaseNotesError

PART = {"de-DE": "### Deutsch", "en-US": "### English"}
LIMIT = 500


def _entries(body, language):
    """The `- ` entries of one language part, as plain text without Markdown emphasis."""
    lines = body.splitlines()
    start = lines.index(PART[language]) + 1
    end = next((i for i in range(start, len(lines)) if lines[i].startswith("### ")), len(lines))
    return [re.sub(r"\*\*|`", "", line[2:]).strip() for line in lines[start:end] if line.startswith("- ")]


def notes_for(changelog, version, language, limit=LIMIT):
    entries = _entries(_release_notes.notes_for(changelog, version), language)
    text = ""
    for entry in entries:
        line = "• " + entry
        candidate = line if not text else text + "\n" + line
        if len(candidate) <= limit:
            text = candidate
        elif not text:
            text = line[:limit - 1].rsplit(" ", 1)[0].rstrip() + "…"
            break
        else:
            break
    return text


def write_notes(changelog, version, out_dir):
    os.makedirs(out_dir, exist_ok=True)
    for language in PART:
        with open(os.path.join(out_dir, f"whatsnew-{language}"), "w", encoding="utf-8") as file:
            file.write(notes_for(changelog, version, language))


def main(argv):
    if len(argv) not in (3, 4):
        sys.exit("Usage: play-notes.py X.Y.Z OUTPUT_DIR [CHANGELOG.md]")
    path = argv[3] if len(argv) == 4 else os.path.join(ROOT, "CHANGELOG.md")
    with open(path, encoding="utf-8") as file:
        changelog = file.read()
    try:
        write_notes(changelog, argv[1], argv[2])
    except ReleaseNotesError as error:
        sys.exit(str(error))


if __name__ == "__main__":
    main(sys.argv)
