#!/usr/bin/env python3
"""Lists the acceptance criteria without a test named with their ID, and IDs in tests that no document has
(testing strategy, ADR 0065). Works offline. Run: python3 tools/criteria-check.py"""
import glob
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CRITERION_ROW = re.compile(r"^\|\s*([A-Z]{2}-\d{2})\s*\|\s*(.*?)\s*\|\s*$")
ID = re.compile(r"\b[A-Z]{2}-\d{2}\b")


def criteria(root):
    """The active and the removed criteria of the feature specs."""
    active, removed = set(), set()
    for path in glob.glob(os.path.join(root, "docs", "02-features", "*.md")):
        with open(path, encoding="utf-8") as f:
            for line in f:
                match = CRITERION_ROW.match(line)
                if match:
                    (removed if match.group(2).startswith("*Removed") else active).add(match.group(1))
    return active, removed


def test_ids(root):
    """The criterion IDs named in the Kotlin tests of the modules and the Python tests of the tools."""
    paths = glob.glob(os.path.join(root, "**", "src", "test*", "**", "*.kt"), recursive=True)
    paths += glob.glob(os.path.join(root, "tools", "test_*.py"))
    ids = set()
    for path in paths:
        if "build" in os.path.relpath(path, root).split(os.sep):
            continue
        with open(path, encoding="utf-8") as f:
            ids.update(ID.findall(f.read()))
    return ids


def problems(root=ROOT):
    active, removed = criteria(root)
    named = test_ids(root)
    found = [f"{cid} has no test" for cid in sorted(active - named)]
    found += [f"{cid} is named in tests, but removed" for cid in sorted((named & removed) - active)]
    found += [f"{cid} is named in tests, but in no document" for cid in sorted(named - active - removed)]
    return found


def main():
    found = problems()
    for problem in found:
        print(problem)
    if not found:
        print("Every criterion has a test.")
    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main())
