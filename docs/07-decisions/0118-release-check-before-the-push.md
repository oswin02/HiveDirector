# 0118 – Release Check Before the Push

Date: 2026-12-06. Status: accepted.

## Context
At the 0.40.0 release the store screenshots under `fastlane/`, changed by `recordScreenshots`, were left out of the release commit and had to follow after the tag ([#276](https://github.com/oswin02/HiveDirector/issues/276)). The steps of a release were only a list in the `milestone-release` skill; nothing checked them. A commit after the tag also makes the release fail (0.18.0), because the CI runs only for the newest commit of a push.

## Decision
- `tools/release-check.py X.Y.Z [<website checkout>]` runs locally after the annotated tag is made and before `git push github main --follow-tags`. It reports every finding and exits with 1 if there is one:
  1. the working tree is clean, untracked files included;
  2. `CHANGELOG.md` has a complete section for the version (`tools/release-notes.py`);
  3. `Expires` of `web/.well-known/security.txt` is 90 to 366 days ahead;
  4. `web/` and the website repository are in sync (`tools/web-check.py`);
  5. the annotated tag `vX.Y.Z` exists and points at `HEAD`.
- Its tests (`tools/test_release_check.py`) run in the CI with the other tool tests. The script itself does not run in the CI.
- The `milestone-release` skill calls it and says that everything `recordScreenshots` changes, `fastlane/` included, belongs to the release commit.

## Alternatives
- **Check in the release workflow:** the tag and the checked-out tree are clean there by definition, and after the push it is too late to fix the commit.
- **Only a checklist in the skill:** this is what failed at 0.40.0.
- **Pre-push git hook:** not part of the repository, so it protects only one checkout.

## Consequences
- A release cannot be pushed by mistake with a dirty tree, a stale `security.txt` or an out-of-sync website, as long as the check is run. Nothing forces the run; the skill names it as a step.
- The check needs the network for the website, unless a local checkout is given.
