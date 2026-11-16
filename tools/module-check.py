#!/usr/bin/env python3
"""Checks the dependency rules of docs/04-architecture/architecture.md (BU-03, ADR 0036, ADR 0073). Works offline.
Run: python3 tools/module-check.py"""
import glob
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
# The business modules: the folders under feature/ (ADR 0036). New ones of M27 are added here.
BUSINESS = ("time", "logbook", "stock", "money", "sales", "evaluations")
PROJECT = re.compile(r"projects\.([\w.]+)")
ANDROID_LIBRARY = re.compile(r"libs\.androidx[\w.]*|libs\.android[\w.]*")
IMPORT = re.compile(r"^import\s+([\w.]+)", re.MULTILINE)
DATA = "de.oswaldpitscheider.hivedirector.core.data."
# What features may import from :core:data: the Hilt qualifiers and modules (ADR 0073).
DATA_WIRING = DATA + "di."


def gradle_modules(root):
    for path in sorted(glob.glob(os.path.join(root, "**", "build.gradle.kts"), recursive=True)):
        module = os.path.relpath(os.path.dirname(path), root).replace(os.sep, "/")
        if "build" in module.split("/") or module in (".", "build-logic") or module.startswith("build-logic/"):
            continue
        with open(path, encoding="utf-8") as f:
            yield module, f.read()


def main_imports(root, module):
    """The imports of the production code of a module, as (file, imported name)."""
    for path in sorted(glob.glob(os.path.join(root, module, "src", "main", "**", "*.kt"), recursive=True)):
        with open(path, encoding="utf-8") as f:
            for name in IMPORT.findall(f.read()):
                yield os.path.relpath(path, root).replace(os.sep, "/"), name


def project_dependencies(text):
    """(project path, is it a test dependency) for each `projects.x.y` in a build file."""
    for line in text.replace(";", "\n").splitlines():
        for path in PROJECT.findall(line):
            yield path, bool(re.search(r"\btest\w*(Implementation|Api)\(", line, re.IGNORECASE)) or "androidTest" in line


def problems(root=ROOT):
    found = []
    for module, text in gradle_modules(root):
        name = module.split("/")[-1]
        is_feature = module.startswith("feature/")
        for path, test_only in project_dependencies(text):
            if is_feature and path.startswith("feature.") and module != "app":
                other = path.split(".")[1]
                # BU-03: no beekeeping module depends on a business module.
                found.append(f"{module} depends on the business module feature/{other}" if other in BUSINESS and name not in BUSINESS else f"{module} depends on feature/{other}")
            if module == "core/model":
                found.append(f"{module} depends on projects.{path}")
            if module in ("core/ui", "core/testing") and path != "core.model" and not path.startswith("core.testing"):
                found.append(f"{module} depends on projects.{path}")
            if path == "core.testing" and not test_only and module != "core/testing":
                found.append(f"{module} uses projects.core.testing outside of the tests")
        if module == "core/model":
            for library in ANDROID_LIBRARY.findall(text):
                found.append(f"{module} depends on the Android library {library}")
        for file, imported in main_imports(root, module):
            if module == "core/model" and imported.startswith(("android.", "androidx.")):
                found.append(f"{file} imports {imported}")
            if module == "core/ui" and imported.startswith(DATA):
                found.append(f"{file} imports {imported}")
            if is_feature and imported.startswith(DATA) and not imported.startswith(DATA_WIRING):
                found.append(f"{file} imports {imported}")
    return found


if __name__ == "__main__":
    result = problems()
    print("\n".join(result) if result else "All module dependency rules of the architecture are kept.")
    sys.exit(1 if result else 0)
