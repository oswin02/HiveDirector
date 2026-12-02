#!/usr/bin/env python3
"""Check what R8 did to a release App Bundle (docs/07-decisions/0111-r8-for-the-release-build.md).

Fails when obfuscation, optimisation or shrinking is below the 25 % Google Play asks for, or when a screen key
was renamed that the error report needs by name (ER-08, app/proguard-rules.pro).

R8 writes the share of the code that the keep rules exclude from each step into the bundle; the value here is the rest.

Run:  python3 tools/dex-check.py app/build/outputs/bundle/release/app-release.aab
"""
import io
import json
import re
import sys
import zipfile

STATISTICS = "BUNDLE-METADATA/com.android.tools/r8.json"
MAPPING = "BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map"
MINIMUM = 25.0
EXCLUDED = {
    "obfuscation": "noObfuscationPercentage",
    "optimisation": "noOptimizationPercentage",
    "shrinking": "noShrinkingPercentage",
}
SCREEN_KEY = re.compile(r"^(de\.oswaldpitscheider\.hivedirector\.navigation\.\w+Route) -> (\S+):$")


def values(path):
    """Name -> percentage, or an empty dict when the bundle holds no R8 statistics."""
    with zipfile.ZipFile(path) as bundle:
        if STATISTICS not in bundle.namelist():
            return {}
        stats = json.loads(bundle.read(STATISTICS)).get("stats", {})
    return {name: round(100 - stats[key], 2) for name, key in EXCLUDED.items() if key in stats}


def screen_keys(path):
    """(name, name in the bundle) of every screen key in the mapping file."""
    with zipfile.ZipFile(path) as bundle:
        if MAPPING not in bundle.namelist():
            return []
        with bundle.open(MAPPING) as mapping:
            matches = (SCREEN_KEY.match(line.rstrip("\n")) for line in io.TextIOWrapper(mapping, encoding="utf-8"))
            return [m.groups() for m in matches if m]


def problems(path):
    found = []
    measured = values(path)
    for name in EXCLUDED:
        if name not in measured:
            found.append(f"{name}: no R8 statistics in the bundle")
        elif measured[name] < MINIMUM:
            found.append(f"{name}: {measured[name]} % is below {MINIMUM:.0f} %")
    keys = screen_keys(path)
    if not keys:
        found.append("no screen keys in the mapping file")
    found += [f"screen key renamed: {name} -> {short}" for name, short in keys if name != short]
    return found


def main(arguments):
    if len(arguments) != 1:
        sys.exit("usage: dex-check.py <app.aab>")
    for name, value in values(arguments[0]).items():
        print(f"{name}: {value} %")
    found = problems(arguments[0])
    for problem in found:
        print(f"ERROR {problem}")
    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
