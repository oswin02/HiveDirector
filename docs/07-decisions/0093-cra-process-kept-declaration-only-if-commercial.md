# 0093 – CRA Process Kept, Declaration of Conformity Only If the App Becomes Commercial

Date: 2026-11-26. Status: accepted (confirmed by the owner on 2026-11-26; the legal reading is the project's own, not legal advice, a check by a lawyer before the public release is advisable).

## Context
The Cyber Resilience Act (Regulation (EU) 2024/2847) applies to products with digital elements "made available on the market", that is supplied in the course of a commercial activity, with or without payment (Art. 3(22)). Since [ADR 0082](0082-open-source-under-apache-2.md) the app is free open source software without a sale, a subscription or advertising. Read against the text (checked 2026-11-26):
- Free and open source software that its manufacturer does not monetise is not supplied in the course of a commercial activity (Recital 18). Regular releases and publishing on a store do not change that.
- A commercial activity is shown by a price for the product or for support above actual cost, an intention to monetise (for example a platform for other paid services), the processing of personal data as a condition of use for reasons other than security, compatibility or interoperability, or donations above the costs of the product (Recital 15). Donations without the intention of a profit are not commercial.
- The app is no "important" or "critical" product (Annex III and IV).

## Decision
- While none of the signs above applies, the app is treated as outside the scope of the CRA. The EU declaration of conformity is not issued and no CE marking is affixed.
- The process stays as written in [cyber resilience](../06-quality/cyber-resilience.md): vulnerability reporting address, handling steps, SBOM per release, dependency checks, technical documentation. The support period is not promised ([ADR 0094](0094-no-promise-about-the-length-of-security-updates.md)). It costs little, serves the users, and is what the Regulation would require anyway.
- A draft declaration is kept in `docs/06-quality/` so that it can be issued quickly.
- If a sign appears (a paid feature, a subscription, paid support, donations beyond costs, a data condition), a new decision record is written before it goes live, and the declaration and the CE marking are due from 2027-12-11 for every release made available after that date.

## Alternatives
- **Issue the declaration and CE marking now, as if in scope:** safe, but it claims conformity with duties that do not bind, ties the owner to a signed statement for every release, and the CE marking is meant for products in scope. Rejected.
- **Drop the CRA process as out of scope:** cheapest, but the process is also good practice, and a later change to a commercial model would then need it all at once. Rejected.
- **Wait for the technical guidance of the Commission:** guidance on the commercial boundary may come, but the decision does not depend on it; this record is reviewed when it appears.

## Consequences
- Issue [#144](https://github.com/oswin02/HiveDirector/issues/144) is finished with the checks and the draft; issuing the declaration is a separate issue that only exists if the app becomes commercial.
- Any idea of money, donations, paid support or personal data as a condition (for example a donate button) needs a look at Recital 15 first.
- The owner (or a lawyer) should confirm this reading before the public release; the product liability point ([#98](https://github.com/oswin02/HiveDirector/issues/98)) is separate.
