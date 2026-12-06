#!/usr/bin/env python3
"""Lists files in core/data/src/main that are longer than the limit (ADR 0119). Run: python3 tools/file-size-check.py"""
import glob
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MAX_LINES = 400


def sources():
    return glob.glob(os.path.join(ROOT, "core", "data", "src", "main", "**", "*.kt"), recursive=True)


def violations(paths, limit=MAX_LINES):
    """`file: n lines` of every file longer than the limit."""
    found = []
    for path in sorted(paths):
        with open(path, encoding="utf-8") as f:
            lines = len(f.read().splitlines())
        if lines > limit:
            found.append(f"{os.path.relpath(path, ROOT)}: {lines} lines")
    return found


if __name__ == "__main__":
    problems = violations(sources())
    for problem in problems:
        print(f"{problem}; split it by subject area (limit {MAX_LINES}, ADR 0119)")
    sys.exit(1 if problems else 0)
