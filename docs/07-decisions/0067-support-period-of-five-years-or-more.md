# 0067 – Support Period of Five Years or More

Date: 2026-11-11. Status: superseded by [ADR 0094](0094-no-promise-about-the-length-of-security-updates.md) (2026-11-26).

## Context
The Cyber Resilience Act (Regulation (EU) 2024/2847) applies to HiveDirector as a product with digital elements, as soon as it is sold or offered commercially (premium subscription, [ADR 0036](0036-business-area-is-premium.md)). The manufacturer must set a support period for security updates. By Art. 13 it is at least five years, unless the product is expected to be in use for a shorter time (sources: summaries of the Regulation; the text itself is to be checked). The reporting duty for exploited vulnerabilities applies since 2026-09-11.

## Decision
- Security updates are free of charge for at least five years after the release of a version, and for as long as the app is available in the store.
- The about screen and the store listing state this (AB-08).

## Alternatives
- **Only as long as the app is in the store:** simple, but if the app were taken down early, the support period would fall below five years. Rejected.
- **Exactly five years, then stop:** clear, but the app can be in use for much longer than five years, and the Regulation asks for the expected time of use. Rejected.
- **Leave it open until the release:** the statement is needed for the technical documentation and the store listing anyway. Rejected.

## Consequences
- If the app is taken out of the store, updates remain available for the rest of the five years, or users get a clear notice before.
- Dependencies with known vulnerabilities must be updated during the whole period; the tools for finding and listing them are set separately (open question on the Cyber Resilience Act).
- The technical documentation and the declaration of conformity are kept for ten years or for the support period, whichever is longer (Art. 13(13), checked 2026-11-26).
