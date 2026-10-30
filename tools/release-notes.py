#!/usr/bin/env python3
"""Print the release notes of one version from CHANGELOG.md.

The release workflow passes the output to `gh release create --notes-file`.
See docs/07-decisions/0014-release-notes-from-changelog.md.

Run from the repository root:  python3 tools/release-notes.py X.Y.Z [CHANGELOG.md]
Exit code 1 if the section is missing, lacks the German or English part, or has no entry.
"""
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VERSION_HEADING = re.compile(r"^## \[([^\]]+)\]")
GERMAN, ENGLISH = "### Deutsch", "### English"


class ReleaseNotesError(Exception):
    pass


def notes_for(changelog, version):
    """The body of the section `## [version]`, up to the next `## ` heading."""
    lines = changelog.splitlines()
    start = next((i for i, line in enumerate(lines)
                  if (m := VERSION_HEADING.match(line)) and m.group(1) == version), None)
    if start is None:
        raise ReleaseNotesError(f"CHANGELOG.md has no section '## [{version}]'.")
    end = next((i for i in range(start + 1, len(lines)) if lines[i].startswith("## ")), len(lines))
    body = lines[start + 1:end]

    headings = [line.strip() for line in body]
    for part in (GERMAN, ENGLISH):
        if part not in headings:
            raise ReleaseNotesError(f"Section [{version}] has no '{part}' part.")
    if headings.index(GERMAN) > headings.index(ENGLISH):
        raise ReleaseNotesError(f"Section [{version}]: '{GERMAN}' must come before '{ENGLISH}'.")
    if not any(line.startswith("- ") for line in body):
        raise ReleaseNotesError(f"Section [{version}] has no entries.")

    return "\n".join(body).strip() + "\n"


def main(argv):
    if len(argv) not in (2, 3):
        sys.exit("Usage: release-notes.py X.Y.Z [CHANGELOG.md]")
    path = argv[2] if len(argv) == 3 else os.path.join(ROOT, "CHANGELOG.md")
    with open(path, encoding="utf-8") as file:
        changelog = file.read()
    try:
        sys.stdout.write(notes_for(changelog, argv[1]))
    except ReleaseNotesError as error:
        sys.exit(str(error))


if __name__ == "__main__":
    main(sys.argv)
