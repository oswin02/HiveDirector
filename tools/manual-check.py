#!/usr/bin/env python3
"""Checks that the user manual is complete in every language (docs/02-features/user-manual.md, UM-08, UM-09).

The manual is Markdown, one file `NN-name.md` per chapter in docs/manual/<language>/. Every language of the app (values/ is
English, values-xx/ the others) has the same chapters; every screen of the screens list is named in a chapter of every language
by a mark `<!-- screen: Colony detail -->` (the English name of the screens list); pictures exist and are in the chapter's language.
As long as no chapter exists, the check passes. Works offline.
Run: python3 tools/manual-check.py   Exit code 1 if something is missing.
"""
import glob
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CHAPTER = re.compile(r"^\d\d-[a-z0-9-]+\.md$")
MARK = re.compile(r"<!--\s*screen:\s*(.+?)\s*-->")
PICTURE = re.compile(r"!\[[^\]]*\]\(([^)\s]+)\)")


def app_languages(root):
    """English (the default resources) first, then the languages of values-xx, sorted."""
    found = set()
    for path in glob.glob(os.path.join(root, "app", "src", "main", "res", "values-*")):
        match = re.fullmatch(r"values-([a-z]{2,3})", os.path.basename(path))
        if match:
            found.add(match.group(1))
    return ["en"] + sorted(found - {"en"})


def screens(root):
    """The first column of the table "Screens" in docs/05-ui/screens-and-navigation.md."""
    with open(os.path.join(root, "docs", "05-ui", "screens-and-navigation.md"), encoding="utf-8") as f:
        lines = f.read().splitlines()
    names, inside = [], False
    for line in lines:
        if line.startswith("| Screen |"):
            inside = True
        elif inside and line.startswith("|"):
            cells = re.split(r"(?<!\\)\|", line)
            name = cells[1].strip().replace("\\|", "|")
            if name and not set(name) <= {"-"}:
                names.append(name)
        elif inside:
            break
    return names


def chapters(root, language):
    folder = os.path.join(root, "docs", "manual", language)
    return sorted(os.path.basename(p) for p in glob.glob(os.path.join(folder, "*.md")))


def read(root, language, name):
    with open(os.path.join(root, "docs", "manual", language, name), encoding="utf-8") as f:
        return f.read()


def problems(root=ROOT):
    manual = os.path.join(root, "docs", "manual")
    folders = sorted(d for d in os.listdir(manual) if os.path.isdir(os.path.join(manual, d)) and d != "pdf") if os.path.isdir(manual) else []
    found = {language: chapters(root, language) for language in folders}
    if not any(found.values()):
        return []
    result = []
    languages = app_languages(root)
    for language in languages:
        if not found.get(language):
            result.append(f"{language}: the app has this language, but docs/manual/{language} has no chapters")
    for language in folders:
        if language not in languages:
            result.append(f"{language}: docs/manual/{language} is no language of the app")
    present = [language for language in languages if found.get(language)]
    union = sorted({name for language in present for name in found[language]})
    known = screens(root)
    for language in present:
        for name in found[language]:
            if not CHAPTER.match(name):
                result.append(f"{language}/{name}: the name is not NN-name.md")
    for language in present:
        for name in union:
            if name not in found[language] and CHAPTER.match(name):
                result.append(f"{language}: lacks the chapter {name}")
    for language in present:
        named = set()
        for name in found[language]:
            text = read(root, language, name)
            if not text.startswith("# ") or not text.splitlines()[0][2:].strip():
                result.append(f"{language}/{name}: the first line is no title (# Title)")
            for screen in MARK.findall(text):
                named.add(screen)
                if screen not in known:
                    result.append(f"{language}/{name}: the screen '{screen}' is not in the screens list")
            for target in PICTURE.findall(text):
                if target.startswith(("http://", "https://")):
                    continue
                path = os.path.normpath(os.path.join(root, "docs", "manual", language, target))
                if not os.path.isfile(path):
                    result.append(f"{language}/{name}: the picture {target} does not exist")
                elif not path.startswith(os.path.join(root, "docs", "screenshots", language) + os.sep):
                    result.append(f"{language}/{name}: the picture {target} is not in the language of the chapter (screenshots/{language}/)")
        for screen in known:
            if screen not in named:
                result.append(f"{language}: no chapter names the screen '{screen}' (<!-- screen: {screen} -->)")
    return result


if __name__ == "__main__":
    found = problems()
    for line in found:
        print(line)
    print("Manual: " + ("see above." if found else "complete in every language (or not started yet)."))
    sys.exit(1 if found else 0)
