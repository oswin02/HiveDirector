# 0083 – A Simplified and an Extended View Replace the Premium Gate

Date: 2026-11-20. Status: accepted. Replaces [0036](0036-business-area-is-premium.md) and [0071](0071-premium-gate-as-a-port-open-as-a-preview.md).

## Context
The business area and the breeding functions were to become a paid subscription; a gate in front of them was open as a preview ([ADR 0071](0071-premium-gate-as-a-port-open-as-a-preview.md)). With the app becoming open source ([ADR 0082](0082-open-source-under-apache-2.md)) nothing is sold. The boundary still helps: most beekeepers keep a few colonies and need neither working hours, a logbook, money, stock and sales nor Varroa tests, assessments and Körung. Showing all of it to everyone makes the app look harder than it is.

## Decision
- The settings offer the view "Simplified" (default) or "Extended". It replaces the gate: what the gate opened (the business area and the breeding functions of QN-17) shows only in the extended view.
- The choice belongs to the device, like the theme; it is not synced. Each phone of an operation chooses its own view.
- Switching hides or shows, nothing more: records stay, keep syncing, can be exported and are back when the extended view is chosen again. Nothing is locked or deleted.
- A new installation starts simplified. A device that has business or breeding records when it first asks for the view after the update starts extended, so nobody misses data after the update; from then on only the beekeeper's choice counts.
- The port in `:core:model` stays, renamed `ViewMode`; the business modules and the breeding functions ask it as before.

## Alternatives
- **Remove the gate and show everything:** simplest, but the bottom bar and the colony detail stay crowded for the many small beekeepers. Rejected.
- **A switch per module:** the finest control, but many switches for a choice most beekeepers make once. Rejected.
- **Simplified for every device after the update:** consistent, but users of the preview would find their business area gone. Rejected (owner, 2026-11-20).

## Consequences
- The preview note and the page about the subscription go; issue #99 about the legal requirements for selling is closed as not planned.
- The settings screen gets the choice; the manual explains where the extended functions are and how to switch them on.
- The tests of the gate become tests of the view; the closed gate becomes the simplified view.
