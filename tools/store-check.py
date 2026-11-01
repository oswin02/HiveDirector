#!/usr/bin/env python3
"""Check the Google Play store texts in fastlane/metadata/android/ against Play's limits.

Read-only. Each language folder (de-DE, en-US) needs title.txt (at most 30 characters),
short_description.txt (at most 80) and full_description.txt (at most 4000); a trailing line break
does not count. See docs/04-architecture/tech-stack-and-build.md#store-listing.

Run from the repository root:  python3 tools/store-check.py
Exit code 1 if anything is missing or too long.
"""
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LISTING = os.path.join(ROOT, "fastlane", "metadata", "android")
LOCALES = ("de-DE", "en-US")
LIMITS = {"title.txt": 30, "short_description.txt": 80, "full_description.txt": 4000}


def problems(listing):
    """Every missing, empty or too long text, as readable messages."""
    found = []
    for locale in LOCALES:
        for name, limit in LIMITS.items():
            path = os.path.join(listing, locale, name)
            label = f"{locale}/{name}"
            if not os.path.isfile(path):
                found.append(f"{label} is missing")
                continue
            with open(path, encoding="utf-8") as f:
                text = f.read().rstrip("\n")
            if not text.strip():
                found.append(f"{label} is empty")
            elif len(text) > limit:
                found.append(f"{label} has {len(text)} characters, at most {limit} are allowed")
    return found


def main():
    found = problems(LISTING)
    for problem in found:
        print(problem)
    if found:
        sys.exit(1)
    print(f"Store texts fit: {', '.join(LOCALES)}.")


if __name__ == "__main__":
    main()
