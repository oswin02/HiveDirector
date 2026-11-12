#!/usr/bin/env python3
"""BU-03: no module besides :app (and the business modules themselves) depends on a business module, so the
subscription can unlock the area as a whole (ADR 0036, architecture). Works offline. Run: python3 tools/module-check.py"""
import glob
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
# The business modules: the folders under feature/ (ADR 0036). New ones of M26 are added here.
BUSINESS = ("time", "logbook")
DEPENDENCY = re.compile(r"projects\.feature\.(\w+)")


def problems(root=ROOT):
    found = []
    for path in sorted(glob.glob(os.path.join(root, "**", "build.gradle.kts"), recursive=True)):
        module = os.path.relpath(os.path.dirname(path), root).replace(os.sep, "/")
        if "build" in module.split("/") or module in ("app", ".") or module.split("/")[-1] in BUSINESS:
            continue
        with open(path, encoding="utf-8") as f:
            for name in DEPENDENCY.findall(f.read()):
                if name in BUSINESS:
                    found.append(f"{module} depends on the business module feature/{name}")
    return found


if __name__ == "__main__":
    result = problems()
    print("\n".join(result) if result else "No beekeeping module depends on a business module.")
    sys.exit(1 if result else 0)
