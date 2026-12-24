# 0129 – Dependabot Merges Minor and Patch Updates by Itself

Date: 2026-12-18. Status: accepted. Changes [ADR 0068](0068-security-tooling.md) and [ADR 0123](0123-ci-for-pull-requests.md).

## Context
Every Dependabot pull request failed in the CI, because Dependabot changes a version but not `gradle/verification-metadata.xml` (ADR 0123, consequences). Each library came as its own pull request, and each needed the owner to check out the branch, renew the checksums and merge by hand ([#305](https://github.com/oswin02/HiveDirector/issues/305)).

## Decision
- Dependabot groups the minor and patch updates of Gradle and of GitHub Actions into one pull request per ecosystem. Major updates stay single. The Compose BOM stays single too, because its updates often need code changes and would otherwise hold back the whole group.
- Dependabot proposes a release only after it is 7 days old (`cooldown`). Security updates are not delayed.
- The workflow `dependabot-checksums.yml` renews the checksums in a Dependabot pull request that changes Gradle files and commits the file. The build runs in a job without secrets; a second job, which runs no build code, pushes the file with a fine-grained token of the owner (Dependabot secret `DEPENDABOT_CHECKSUM_TOKEN`, contents read and write on this repository only), so the push starts the CI again.
- The workflow `dependabot-auto-merge.yml` turns on auto-merge (squash) for minor and patch updates. GitHub merges once the jobs `test`, `lint` and `bundle` are green.
- The rule for `main` requires these three jobs. The repository admin may bypass the rule, so the owner can still push to `main` directly.

## Alternatives
- **Renew the checksums by hand, as before:** every update waits for the owner. Rejected.
- **Turn off dependency verification:** gives up the check of every library ([#145](https://github.com/oswin02/HiveDirector/issues/145)). Rejected.
- **Push with `GITHUB_TOKEN`:** its push starts no new CI run, so the pull request would never turn green. Rejected.
- **`pull_request_target`:** would run the code of the pull request with write access (ADR 0123). Rejected.
- **Auto-merge also for major updates:** they more often change behaviour that the tests do not cover. Rejected.

## Consequences
- New checksums of minor and patch updates are trusted when they are first downloaded; the diff of the file stays visible in the merged pull request. The cooldown gives time for a bad release to be found and withdrawn.
- The first CI run of a Dependabot pull request still fails; the run after the checksum commit decides.
- The token must be renewed before it expires; without it, the checksum workflow fails with a clear message.
