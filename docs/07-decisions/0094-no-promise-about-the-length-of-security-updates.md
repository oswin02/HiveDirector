# 0094 – No Promise About the Length of Security Updates

Date: 2026-11-26. Status: accepted. Supersedes [ADR 0067](0067-support-period-of-five-years-or-more.md).

## Context
[ADR 0067](0067-support-period-of-five-years-or-more.md) promised security updates for at least five years after the release of a version and for as long as the app is in the store (AB-08), because the Cyber Resilience Act asks a manufacturer for a support period of at least five years (Art. 13(8)). Checked against the text on 2026-11-26 ([ADR 0093](0093-cra-process-kept-declaration-only-if-commercial.md)), the Regulation does not apply to free open source software that is not monetised, so the promise is not required. The owner does not want to bind the project to a fixed period.

## Decision
- The app, the store listing, the website and the manual make no statement about how long security updates are provided or whether they are free of charge. AB-08 is removed.
- Reported vulnerabilities are still handled as described in [cyber resilience](../06-quality/cyber-resilience.md).
- If the app becomes commercial, a new decision record sets the support period again (Art. 13(8), Annex II point 7).

## Alternatives
- **Keep the promise of five years:** consistent with the Regulation if it ever applies, but it binds a one-person project without a legal need. Rejected.
- **A softer wording ("as long as the project is maintained"):** says little, and any statement about duration is still read as a promise. Rejected.

## Consequences
- The about screen, the store listing, the website and the manual lose the sentence. Older release notes in the changelog stay as they were.
- A missing security update can still be a defect under the Product Liability Directive (EU) 2024/2853 from 2026-12-09, where it applies to the app; that does not depend on a promise (open question on product liability, [#98](https://github.com/oswin02/HiveDirector/issues/98)).
- If the app becomes commercial, the support period and its end date (Annex II) have to be decided before the declaration.
