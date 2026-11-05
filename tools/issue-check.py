#!/usr/bin/env python3
"""Check that GitHub issues and milestones match the documents.

Read-only. Compares:
  1. Acceptance criteria in docs/02-features with the checklists in the issues
  2. Milestone states in docs/08-delivery/roadmap.md with the GitHub milestones
  3. Ticked criteria with tests that name the criterion ID

Run from the repository root:  python3 tools/issue-check.py
Needs the `gh` CLI, logged in to GitHub. The repository is the one the `github` remote points to.
Exit code 1 if anything is out of sync.
"""
import glob
import json
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CRITERION_ROW = re.compile(r"^\|\s*([A-Z]{2}-\d{2})\s*\|\s*(.*?)\s*\|\s*$")
CHECKLIST_ITEM = re.compile(r"^- \[( |x|X)\] \*\*([A-Z]{2}-\d{2})\*\* – (.*)$")
ROADMAP_ROW = re.compile(r"^\|\s*(M\d+)\s*\|.*\|\s*(open|done)\s*\|\s*$")


def gh(*args):
    result = subprocess.run(["gh", *args], capture_output=True, text=True, cwd=ROOT)
    if result.returncode != 0:
        sys.exit(f"gh {' '.join(args)} failed:\n{result.stderr or result.stdout}")
    return json.loads(result.stdout or "[]")


def github_issues():
    """Issues with number, state ("open"/"closed"), title, body and milestone title."""
    issues = gh("issue", "list", "--state", "all", "--limit", "500",
                "--json", "number,state,title,body,milestone")
    for issue in issues:
        issue["state"] = issue["state"].lower()
        issue["milestone"] = (issue.get("milestone") or {}).get("title")
    return issues


def github_milestones():
    """Roadmap key (e.g. "M1") -> milestone with title and state ("open"/"closed")."""
    milestones = gh("api", "--paginate", "repos/{owner}/{repo}/milestones?state=all&per_page=100")
    return {m["title"].split()[0]: m for m in milestones}


def spec_criteria():
    """ID -> text of every criterion that is not marked as removed."""
    criteria = {}
    for path in sorted(glob.glob(os.path.join(ROOT, "docs", "02-features", "*.md"))):
        with open(path, encoding="utf-8") as f:
            for line in f:
                match = CRITERION_ROW.match(line)
                if match and not match.group(2).startswith("*Removed"):
                    criteria[match.group(1)] = match.group(2).replace("\\|", "|")
    return criteria


def roadmap_states():
    states = {}
    with open(os.path.join(ROOT, "docs", "08-delivery", "roadmap.md"), encoding="utf-8") as f:
        for line in f:
            match = ROADMAP_ROW.match(line)
            if match:
                states[match.group(1)] = match.group(2)
    return states


def ids_in_tests():
    ids = set()
    # Kotlin tests of the modules, and the Python tests of the tools, e.g. for the pages in web/.
    paths = glob.glob(os.path.join(ROOT, "**", "src", "test*", "**", "*.kt"), recursive=True)
    paths += glob.glob(os.path.join(ROOT, "tools", "test_*.py"))
    for path in paths:
        if f"{os.sep}build{os.sep}" in path:
            continue
        with open(path, encoding="utf-8") as f:
            ids.update(re.findall(r"\b[A-Z]{2}-\d{2}\b", f.read()))
    return ids


def main():
    problems = []
    criteria = spec_criteria()
    states = roadmap_states()
    tested = ids_in_tests()

    issues = github_issues()
    milestones = github_milestones()

    # 1 + 3: criteria in issues
    seen = set()
    for issue in issues:
        ref = f"#{issue['number']} {issue['title']}"
        unticked = []
        for line in (issue.get("body") or "").splitlines():
            match = CHECKLIST_ITEM.match(line.strip())
            if not match:
                continue
            ticked, cid, text = match.group(1) != " ", match.group(2), match.group(3).strip()
            seen.add(cid)
            if cid not in criteria:
                problems.append(f"{ref}: {cid} is not an active criterion in docs/02-features")
            elif text != criteria[cid]:
                problems.append(f"{ref}: text of {cid} differs from the spec")
            if ticked and cid not in tested:
                problems.append(f"{ref}: {cid} is ticked, but no test names it")
            if not ticked:
                unticked.append(cid)
        if issue["state"] == "closed" and unticked:
            problems.append(f"{ref}: closed with unticked criteria {', '.join(unticked)}")
    for cid in sorted(set(criteria) - seen):
        problems.append(f"{cid} is in docs/02-features but in no issue")

    # 2: milestones
    for key, state in states.items():
        milestone = milestones.get(key)
        if milestone is None:
            problems.append(f"Roadmap {key} has no GitHub milestone")
            continue
        expected = "closed" if state == "done" else "open"
        if milestone["state"] != expected:
            problems.append(f"Milestone {milestone['title']} is {milestone['state']}, roadmap says {state}")
        open_issues = [i for i in issues if i.get("milestone") == milestone["title"] and i["state"] == "open"]
        if state == "done" and open_issues:
            problems.append(f"Roadmap {key} is done, but {len(open_issues)} of its issues are open")
    for key in sorted(set(milestones) - set(states)):
        problems.append(f"GitHub milestone {milestones[key]['title']} is not in the roadmap")

    if problems:
        print("Out of sync:")
        for problem in problems:
            print(f"  - {problem}")
        return 1
    print(f"In sync: {len(issues)} issues, {len(milestones)} milestones, {len(criteria)} criteria.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
