#!/usr/bin/env python3
"""Checks the string and plurals names of all modules (docs/05-ui/ui-patterns.md, "Words").

The resources of all modules are merged into the app; a name used twice silently shows the text of one module on the
screen of the other. Names start with the module name to avoid this (the core modules share "core_"). Works offline.
Run: python3 tools/string-check.py   Exit code 1 if a name is used twice or lacks the prefix of its module.
"""
import glob
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
NAME = re.compile(r'<(?:string|plurals|string-array)\s+name="([^"]+)"')
# The known deviations of docs/05-ui/ui-patterns.md: further prefixes a module may use. Nothing is added here without it.
DEVIATIONS = {
    "feature/sales": ("batch_", "correction_", "csv_", "customer_", "customers_", "honey_", "products_", "sale_"),
}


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


def duplicates(root=ROOT):
    return [f"{name} is in {', '.join(sorted(modules))}" for name, modules in sorted(names_by_module(root).items()) if len(modules) > 1]


def prefix_of(module):
    return "core_" if module.startswith("core/") else module.split("/")[-1] + "_"


def unprefixed(root=ROOT):
    found = []
    for name, modules in sorted(names_by_module(root).items()):
        for module in sorted(modules):
            prefix = prefix_of(module)
            if not name.startswith((prefix,) + DEVIATIONS.get(module, ())):
                found.append(f"{name} in {module} does not start with {prefix}")
    return found


def problems(root=ROOT):
    return duplicates(root) + unprefixed(root)


if __name__ == "__main__":
    found = problems()
    for line in found:
        print(line)
    print("String names: " + ("see above." if found else "each in one module, with its prefix."))
    sys.exit(1 if found else 0)
