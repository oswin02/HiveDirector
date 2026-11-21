# 0071 – The Premium Gate Is a Port, and It Is Open as a Preview

Date: 2026-11-12. Status: replaced by [0083](0083-simplified-and-extended-view.md). Carries out the boundary of [ADR 0036](0036-business-area-is-premium.md); billing stays open.

## Context
The business area is a premium subscription ([ADR 0036](0036-business-area-is-premium.md)). Earning money on Google Play needs the trader details and the subscription terms ([#99](https://github.com/oswin02/HiveDirector/issues/99)), a price, and a change of the privacy policy, and it is not yet decided how a subscription reaches the other phones of an operation. The first business modules (M25) should not wait for this.

## Decision
- The business area asks one interface in `:core:model`, `PremiumAccess`, whether it is open. Nothing else in the app knows how the answer comes about.
- In version 0.24 the implementation answers "open" and the area says it is a preview and becomes part of a paid subscription later. A later milestone replaces the implementation with Google Play Billing, once the open questions are answered; the modules do not change.
- A closed gate hides the area and blocks adding and changing records; the records stay, keep syncing and can be exported, so a lapsed subscription never destroys data.
- The bees stay free whatever the gate says.

## Alternatives
- **Billing in M25:** the right order in the end, but it blocks the modules on the legal and tax questions and needs network access and a new privacy text. Rejected for now.
- **Locked in release builds, open only in debug builds:** nobody could use or test the modules. Rejected.
- **An unlock code for testers:** adds a mechanism that is thrown away later. Rejected.

## Consequences
- Users get the modules before they are paid for; the preview note announces the later subscription so that nobody is surprised.
- The port is tested with an open and a closed fake.
