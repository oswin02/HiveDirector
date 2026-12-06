#!/usr/bin/env python3
"""Check a release before it is pushed (#276, ADR 0118).

Run after the annotated tag is made and before `git push github main --follow-tags`. Reports every finding:
1. the working tree is clean, untracked files included (everything `recordScreenshots` changes, fastlane/ too, is committed),
2. CHANGELOG.md has a complete section for the version (tools/release-notes.py),
3. `Expires` of web/.well-known/security.txt is 90 to 366 days ahead,
4. web/ and the website repository are in sync (tools/web-check.py),
5. the annotated tag vX.Y.Z points at HEAD.

Run from the repository root:  python3 tools/release-check.py X.Y.Z [<website checkout>]
Exit code 1 if anything is wrong.
"""
import datetime
import importlib.util
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MIN_DAYS, MAX_DAYS = 90, 366


def _load(name):
    spec = importlib.util.spec_from_file_location(name.replace("-", "_"), os.path.join(ROOT, "tools", name + ".py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def _git(root, *args):
    return subprocess.run(["git", *args], cwd=root, capture_output=True, text=True).stdout.strip()


def tree_findings(root):
    status = _git(root, "status", "--porcelain", "--untracked-files=all")
    if not status:
        return []
    return ["working tree is not clean (commit or remove before the push):"] + ["    " + l for l in status.splitlines()]


def changelog_findings(root, version):
    notes = _load("release-notes")
    try:
        with open(os.path.join(root, "CHANGELOG.md"), encoding="utf-8") as f:
            notes.notes_for(f.read(), version)
    except (notes.ReleaseNotesError, OSError) as error:
        return [f"CHANGELOG.md: {error}"]
    return []


def expiry_findings(root, now):
    try:
        with open(os.path.join(root, "web", ".well-known", "security.txt"), encoding="utf-8") as f:
            expires = re.search(r"^Expires: (\S+)$", f.read(), re.M).group(1)
        when = datetime.datetime.fromisoformat(expires.replace("Z", "+00:00"))
    except (OSError, AttributeError, ValueError) as error:
        return [f"security.txt: Expires not readable ({error})"]
    days = (when - now).days
    if days < MIN_DAYS or days > MAX_DAYS:
        return [f"security.txt: Expires {expires} is {days} days ahead, must be {MIN_DAYS} to {MAX_DAYS}"]
    return []


def tag_findings(root, version):
    tag = "v" + version
    if not _git(root, "tag", "--list", tag):
        return [f"tag {tag} does not exist"]
    if _git(root, "cat-file", "-t", "refs/tags/" + tag) != "tag":
        return [f"tag {tag} is not annotated (git tag -a)"]
    if _git(root, "rev-parse", tag + "^{commit}") != _git(root, "rev-parse", "HEAD"):
        return [f"tag {tag} is not on HEAD (commit made after tagging)"]
    return []


def website_findings(website):
    """Findings of tools/web-check.py; [website] is the checkout or None for GitHub's copy."""
    command = [sys.executable, os.path.join(ROOT, "tools", "web-check.py")] + ([website] if website else [])
    result = subprocess.run(command, cwd=ROOT, capture_output=True, text=True)
    if result.returncode == 0:
        return []
    lines = [l.strip() for l in (result.stdout + result.stderr).splitlines() if l.strip()]
    return ["website: " + l for l in lines] or ["website: web-check.py failed"]


def check(root, version, now, website):
    """All findings; [website] is a function that returns the findings of the website check."""
    return (tree_findings(root) + changelog_findings(root, version) + expiry_findings(root, now)
            + website() + tag_findings(root, version))


def main(argv):
    if len(argv) not in (2, 3) or not re.fullmatch(r"\d+\.\d+\.\d+", argv[1]):
        sys.exit("Usage: release-check.py X.Y.Z [<website checkout>]")
    now = datetime.datetime.now(datetime.timezone.utc)
    found = check(ROOT, argv[1], now, lambda: website_findings(argv[2] if len(argv) == 3 else None))
    if found:
        print(f"Release {argv[1]} is not ready:")
        for line in found:
            print(line if line.startswith("    ") else "  - " + line)
        sys.exit(1)
    print(f"Release {argv[1]} is ready to push.")


if __name__ == "__main__":
    main(sys.argv)
