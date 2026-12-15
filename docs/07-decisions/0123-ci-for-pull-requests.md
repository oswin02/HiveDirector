# 0123 – The CI Checks Pull Requests

Date: 2026-12-15. Status: accepted. Changes [ADR 0095](0095-ci-nightly-on-release-and-manually.md).

## Context
ADR 0095 removed the triggers for pushes and pull requests: the owner checks locally, and runs used up the minutes of a private repository. Since the repository is public ([#227](https://github.com/oswin02/HiveDirector/issues/227)), others can propose changes that nobody has checked, and GitHub's runners cost a public repository nothing ([#286](https://github.com/oswin02/HiveDirector/issues/286)).

## Decision
- `ci.yml` also runs on `pull_request` to `main`, with the same three jobs. Pushes to `main` still start no run.
- The run of a pull request has read access only and gets no secret. `pull_request_target` is not used.
- On GitHub every run of an external contributor waits for the owner's approval (repository setting, not only for the first contribution).
- The test job also runs `tools/string-check.py` and `tools/module-check.py`, which `CONTRIBUTING.md` asks for.

## Alternatives
- **Keep no run for pull requests:** the owner would have to run every contribution on their own computer. Rejected.
- **Approval only for first-time contributors:** one harmless change would open the runners to every later one. Rejected.

## Consequences
A pull request of Dependabot fails until the checksums are renewed ([cyber resilience](../06-quality/cyber-resilience.md)).
