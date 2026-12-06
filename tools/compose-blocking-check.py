"""Lists tests with a Compose rule that use runBlocking (CLAUDE.md, ADR 0116). Run: python3 tools/compose-blocking-check.py"""
import glob
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
COMPOSE_RULE = re.compile(r"\bcreate(?:Android)?ComposeRule\b")
BLOCKING = re.compile(r"\brunBlocking\b")


def test_sources():
    found = []
    for pattern in ("app/src/test", "core/*/src/test", "feature/*/src/test"):
        found += glob.glob(os.path.join(ROOT, pattern, "**", "*.kt"), recursive=True)
    return found


def violations(paths):
    """`file:line` of every runBlocking in a file that uses a Compose rule; comments are ignored."""
    found = []
    for path in paths:
        with open(path, encoding="utf-8") as f:
            lines = f.read().splitlines()
        code = [line for line in lines if not line.lstrip().startswith(("//", "*", "/*"))]
        if not any(COMPOSE_RULE.search(line) for line in code):
            continue
        found += [
            f"{os.path.relpath(path, ROOT)}:{n}"
            for n, line in enumerate(lines, 1)
            if BLOCKING.search(line) and not line.lstrip().startswith(("//", "*", "/*")) and "import " not in line
        ]
    return found


if __name__ == "__main__":
    problems = violations(test_sources())
    for problem in problems:
        print(f"{problem}: runBlocking in a test with a Compose rule; use composeRule.seed (ADR 0116)")
    sys.exit(1 if problems else 0)
