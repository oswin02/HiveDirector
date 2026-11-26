# 0095 – CI Only Nightly, With a Release and Manually

Date: 2026-11-26. Status: accepted. Changes [ADR 0012](0012-github-actions-ci.md) and [ADR 0050](0050-release-waits-for-ci-instead-of-testing-again.md).

## Context
The CI ran on every push to `main` and every pull request. The owner runs `./gradlew test lintDebug` locally before a task counts as done, so most CI runs repeat what was already checked and use runner minutes. The release waited for the CI run that the push of the tagged commit started (ADR 0050); without push runs there is none.

## Decision
- **Triggers of `ci.yml`:** a nightly run (`schedule`, 02:00 UTC), a manual start (`workflow_dispatch`) and `workflow_call`. No trigger for pushes or pull requests.
- **Nightly only with changes:** a first job compares `main` with the last successful nightly run and skips the tests when there is no new commit. A manual start and a call from the release always run.
- **The release calls the CI itself:** `release.yml` has a job `ci` (`uses: ./.github/workflows/ci.yml`). The release is built in parallel in a job `build`; the job `publish` needs both, then creates the GitHub release and uploads the App Bundle to the internal test track of Google Play ([ADR 0088](0088-play-upload-from-the-release-workflow.md)). Nothing is published from a commit whose tests or lint failed.
- **Before a push** the developer runs `./gradlew test lintDebug` (see CLAUDE.md); there is no automatic check of a push or a pull request any more.

## Alternatives
- **Keep the CI on every push:** most runs repeat the local check. Rejected.
- **Release accepts a green nightly run of the same commit, else starts the CI:** a lookup of runs for no gain over calling the CI. Rejected.
- **Release without a CI run:** a release could come from an untested commit. Rejected.

## Consequences
- Fewer runner minutes; a broken clean-checkout build shows up the next night at the latest, or at the release.
- Pull requests (for example Dependabot) get no check; run the tests locally or start the CI manually on the branch.
- The release ends when the CI ends, as before; build and CI run in parallel.
