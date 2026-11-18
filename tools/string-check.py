#!/usr/bin/env python3
"""Lists string and plurals names that more than one module defines (docs/05-ui/ui-patterns.md, "Words").

The resources of all modules are merged into the app; a name used twice silently shows the text of one module on the
screen of the other. Names start with the module name to avoid this. Works offline.
Run: python3 tools/string-check.py   Exit code 1 if a name is used twice.
"""
import glob
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
NAME = re.compile(r'<(?:string|plurals|string-array)\s+name="([^"]+)"')


def names_by_module(root):
    """{name: {module, ...}} from the default resources (values/) of every module."""
    found = {}
    for path in glob.glob(os.path.join(root, "**", "src", "main", "res", "values", "*.xml"), recursive=True):
        relative = os.path.relpath(path, root).replace(os.sep, "/")
        if "/build/" in "/" + relative:
            continue
        module = relative.split("/src/main/")[0]
        with open(path, encoding="utf-8") as f:
            for name in NAME.findall(f.read()):
                found.setdefault(name, set()).add(module)
    return found


def problems(root=ROOT):
    return [f"{name} is in {', '.join(sorted(modules))}" for name, modules in sorted(names_by_module(root).items()) if len(modules) > 1]


if __name__ == "__main__":
    found = problems()
    for line in found:
        print(line)
    print("String names: " + ("used twice, see above." if found else "each in one module."))
    sys.exit(1 if found else 0)
