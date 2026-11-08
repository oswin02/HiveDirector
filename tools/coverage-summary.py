#!/usr/bin/env python3
"""Line and branch coverage per module from the JaCoCo reports of `./gradlew coverageReport -Pcoverage` (ADR 0065).
Run: python3 tools/coverage-summary.py"""
import glob
import os
import sys
import xml.etree.ElementTree as ElementTree

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def counts(path):
    """(covered lines, lines, covered branches, branches) from the totals of a JaCoCo XML report."""
    totals = {c.get("type"): c for c in ElementTree.parse(path).getroot().findall("counter")}
    result = []
    for kind in ("LINE", "BRANCH"):
        counter = totals.get(kind)
        covered, missed = (0, 0) if counter is None else (int(counter.get("covered")), int(counter.get("missed")))
        result += [covered, covered + missed]
    return tuple(result)


def modules(root=ROOT):
    """(module, covered lines, lines, covered branches, branches) per module, each counting its own tests."""
    rows = []
    for path in sorted(glob.glob(os.path.join(root, "*", "**", "build", "reports", "coverage", "report.xml"), recursive=True)):
        parts = os.path.relpath(path, root).split(os.sep)
        rows.append(("/".join(parts[:parts.index("build")]), *counts(path)))
    return rows


def merged(root=ROOT):
    """The report over all modules, in which a class counts as run by the tests of any module; None without it."""
    path = os.path.join(root, "build", "reports", "coverage", "report.xml")
    return counts(path) if os.path.exists(path) else None


def percent(covered, total):
    return "–" if total == 0 else f"{round(100 * covered / total)} %"


def table(rows, all_modules=None):
    lines = ["| Module | Lines | Branches |", "|---|---|---|"]
    for module, lines_covered, lines_total, branches_covered, branches_total in sorted(rows):
        lines.append(f"| {module} | {percent(lines_covered, lines_total)} | {percent(branches_covered, branches_total)} |")
    if all_modules is None:
        sums = [sum(row[i] for row in rows) for i in range(1, 5)]
        lines.append(f"| **All** | {percent(sums[0], sums[1])} | {percent(sums[2], sums[3])} |")
    else:
        lines.append(f"| **All modules** | {percent(all_modules[0], all_modules[1])} | {percent(all_modules[2], all_modules[3])} |")
    return lines


def main():
    rows = modules()
    if not rows:
        print("No reports. Run ./gradlew coverageReport -Pcoverage first.")
        return 1
    print("\n".join(table(rows, merged())))
    return 0


if __name__ == "__main__":
    sys.exit(main())
