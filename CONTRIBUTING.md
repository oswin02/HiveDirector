# Contributing to HiveDirector

Thank you for helping beekeepers. HiveDirector is open source under the [Apache License 2.0](LICENSE); contributions are licensed under the same terms (section 5 of the license).

## Before you start
- Read [`docs/README.md`](docs/README.md). The documents in `docs/` define the project; if code and documents disagree, the documents win.
- Open an issue or comment on an existing one before larger work, so we agree on the behaviour first.
- Security problems go to the address in [`SECURITY.md`](SECURITY.md), not into a public issue.

## How changes are made
- **Documents first:** change the feature spec in `docs/02-features/` (and add a decision record in `docs/07-decisions/` when there was a real alternative) before the code.
- **Test first:** write a failing test named with the acceptance criterion (for example `HM-11`), make it pass, then clean up. Business logic is tested with JVM unit tests, the database with Robolectric, no emulator needed.
- **Error log:** every handled error reports to the app's error log, never with the content of records ([ADR 0030](docs/07-decisions/0030-local-error-log-shared-by-the-user.md)).
- **Texts:** every user-facing text is a string resource in English (`values/`) and German (`values-de/`), its name starting with the module name.
- **Users notice it?** Add entries to `CHANGELOG.md` under `[Unreleased]` and change the user manual in `docs/manual/`, both in German and English.

## Checks before a pull request
```bash
./gradlew test
./gradlew lintDebug
python3 tools/string-check.py
python3 tools/criteria-check.py
python3 tools/module-check.py
python3 tools/manual-check.py
```

The CI runs these checks on every pull request, together with `tools/compose-blocking-check.py`, `tools/file-size-check.py`, the tests of the tools and a release build. Each run starts after a maintainer has approved it.

## Updating dependencies
Gradle checks the checksum of every library against `gradle/verification-metadata.xml`. After changing a version, renew the file and review its diff (only the updated libraries may change):
```bash
./gradlew --write-verification-metadata sha256 test lintDebug assembleRelease bundleRelease cyclonedxDirectBom
```

For Dependabot pull requests the workflow `dependabot-checksums.yml` runs this command and commits the file; minor and patch updates then merge by themselves once the CI is green ([ADR 0129](docs/07-decisions/0129-dependabot-merges-minor-and-patch-updates.md)). It pushes with a fine-grained token of the owner, stored as the Dependabot secret `DEPENDABOT_CHECKSUM_TOKEN` (repository settings, Secrets and variables, Dependabot) with read and write access to the contents of this repository only.

## Pull requests
- One topic per pull request, with commit messages in English that reference the issue (`Refs #n` or `Closes #n`).
- Never add keystores, `google-services.json`, `local.properties`, `.env` files, API keys or passwords.
- The working rules for AI-assisted development are in [`CLAUDE.md`](CLAUDE.md); they apply to people as well where they make sense.
