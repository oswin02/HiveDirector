# 0082 – Open Source under the Apache License 2.0

Date: 2026-11-20. Status: accepted. Replaces [0025](0025-proprietary-license.md).

## Context
HiveDirector was proprietary since M6 ([ADR 0025](0025-proprietary-license.md)) to keep paid terms possible ([ADR 0036](0036-business-area-is-premium.md)). The owner decided on 2026-11-20 to make the whole app available as open source and to sell nothing: the business area becomes part of an extended view anyone can switch on ([ADR 0083](0083-simplified-and-extended-view.md)).

## Decision
- The app, its documents and its tools are licensed under the Apache License, Version 2.0. The `LICENSE` file holds the unchanged license text; a `NOTICE` file names the copyright holder. The app keeps showing the `LICENSE` file word for word (AB-03).
- The repository is published as it is, with its history, its documents, `CLAUDE.md` and the project settings in `.claude/`, so others see how the app is built. It holds no secrets: the signing keys live only in the GitHub secrets of the release workflow, which runs on tags of the owner only.
- Contributions come as pull requests under the same license (inbound = outbound, section 5 of the license); `CONTRIBUTING.md` describes the rules of the project (documents first, TDD, error log, changelog and manual in both languages).

## Alternatives
- **GNU GPL v3.0:** keeps every copy and fork open. The scanner uses Google ML Kit, which is not open source and not a system library, so the GPL would need an exception or a scanner without ML Kit first. Rejected for now; a later change of the scanner does not change the license.
- **MIT:** as permissive, but without the patent grant and the clear rules for contributions of the Apache license. Rejected.
- **Keep the proprietary license and publish the source to read only:** not open source, and contributions would have no clear terms. Rejected.

## Consequences
- The sections of the old license about liability under Directive (EU) 2024/2853 go; sections 7 and 8 of the Apache license exclude warranty and liability only as far as the applicable law allows.
- Libraries need a license that fits Apache 2.0 in a distributed app; the generated list (AB-04) keeps showing them. F-Droid still needs a build without ML Kit ([ADR 0023](0023-google-play.md)).
- The vision's principle "open data" becomes "open source and open data".
- The repository on GitHub is made public by the owner; until then it stays private.
