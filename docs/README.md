# HiveDirector – Documentation

As of: 2026-12-03. Status: binding.

This folder defines the whole project. Code is an implementation of these documents. Someone with no access to the existing code, a person or an AI system, should be able to rebuild HiveDirector from this folder alone and end up with an equivalent app.

## Reading Order
Read the folders in numeric order. Each folder builds on the ones before it.

| # | Folder | Answers | Documents |
|---|---|---|---|
| 01 | [`01-product/`](01-product/) | Why and what, in general | [Vision](01-product/vision.md), [Glossary](01-product/glossary.md), [Requirements](01-product/requirements.md) |
| 02 | [`02-features/`](02-features/) | What exactly each feature does | [Hive management](02-features/hive-management.md), [User manual](02-features/user-manual.md), [Inspections](02-features/inspections.md), [Combs and boxes](02-features/combs-and-boxes.md), [Feeding](02-features/feeding.md), [Growing degree sum](02-features/growing-degree-sum.md), [Calendar](02-features/calendar.md), [Harvest](02-features/harvest.md), [Reminders](02-features/reminders.md), [QR codes and labels](02-features/qr-codes-and-labels.md), [Sync](02-features/sync.md), [About the app](02-features/about.md), [Look and feel](02-features/look-and-feel.md), [Error report](02-features/error-report.md), [Large operations](02-features/large-operations.md), [Working at the apiary](02-features/working-at-the-apiary.md), [Large screens](02-features/large-screens.md), [Hive types and labels](02-features/hive-types-and-labels.md), [Templates and quick actions](02-features/templates-and-quick-actions.md), [Apiary position and navigation](02-features/apiary-location.md), [Attachments, photos and treatment register](02-features/attachments-and-register.md), [Business area](02-features/business-area.md), [Honey quality mark](02-features/honey-quality.md), [Queens and breeding](02-features/queens-and-breeding.md), [Colony formation](02-features/colony-formation.md), [Queen rearing](02-features/queen-rearing.md), [Contacts of the apiaries](02-features/apiary-contacts.md), [Income and expenses](02-features/income-and-expenses.md), [Material and stock](02-features/material-and-stock.md), [Honey stock and sales](02-features/honey-stock-and-sales.md), [Evaluations](02-features/evaluations.md), [Map of the apiaries](02-features/apiary-map.md) |
| 03 | [`03-domain/`](03-domain/) | Which data exists and which rules apply to it | [Data model](03-domain/data-model.md) |
| 04 | [`04-architecture/`](04-architecture/) | How the code is organised and built | [Architecture](04-architecture/architecture.md), [Tech stack and build](04-architecture/tech-stack-and-build.md), [Sync format](04-architecture/sync-format.md) |
| 05 | [`05-ui/`](05-ui/) | What the user sees | [Screens and navigation](05-ui/screens-and-navigation.md), [rules for recurring UI elements](05-ui/ui-patterns.md) |
| 06 | [`06-quality/`](06-quality/) | How correctness is proven | [Testing strategy](06-quality/testing-strategy.md), [Cyber resilience](06-quality/cyber-resilience.md) |
| 07 | [`07-decisions/`](07-decisions/) | Why things are the way they are | [Decision records](07-decisions/README.md) |
| 08 | [`08-delivery/`](08-delivery/) | In which order to build, and what is still open | [Roadmap](08-delivery/roadmap.md), [Backlog](08-delivery/backlog.md), [Open questions](08-delivery/open-questions.md) |

## Precedence
When documents disagree, the higher one in this list wins. The conflict must then be fixed in the lower document.

1. [Requirements](01-product/requirements.md)
2. [Decision records](07-decisions/README.md)
3. Feature specifications, [glossary](01-product/glossary.md), [data model](03-domain/data-model.md), [sync format](04-architecture/sync-format.md)
4. [Architecture](04-architecture/architecture.md), [testing strategy](06-quality/testing-strategy.md), [tech stack](04-architecture/tech-stack-and-build.md)
5. [Screens and navigation](05-ui/screens-and-navigation.md)
6. Code

[Vision](01-product/vision.md), [roadmap](08-delivery/roadmap.md), [backlog](08-delivery/backlog.md) and [open questions](08-delivery/open-questions.md) describe goals, plans and open points. Where they disagree with a document in this list, the list applies.

Code never overrides a document. If code and documents disagree, the documents apply until they are explicitly changed.

## Document Conventions
- Language: English. Domain terms follow the [glossary](01-product/glossary.md).
- Every document starts with a title, an `As of:` date and a `Status:`.
  - `binding`: agreed with the project owner. Implement exactly as written.
  - `draft`: proposal, not yet agreed. Implement only after review, or follow it and record deviations.
  - Decision records follow their own template, with `Date:` and the statuses listed in the [decision records](07-decisions/README.md).
- Requirements and acceptance criteria carry stable IDs (e.g. `HM-03`). Tests reference these IDs in their name or a comment, so each criterion can be traced to its test.
- IDs are never reused. A dropped criterion stays in the list, marked as removed.
- Diagrams are Mermaid code blocks, so they render on GitHub and stay readable in diffs. They illustrate the text and add no rules of their own. If a diagram and the text disagree, the text applies and the diagram is fixed.
- Open points belong in [open questions](08-delivery/open-questions.md), not scattered across documents.
- Links between documents are relative, so they work on GitHub and locally.

## Changing the Project
Documents change first, code second.

1. Change or add the requirement, criterion or decision in the right document.
2. For a decision with alternatives, add a [decision record](07-decisions/README.md).
3. Write the failing test that references the criterion ID.
4. Implement, then refactor.

## Rebuilding From Scratch
To rebuild the app, for example with an AI system:

1. Give it this whole folder plus [`CLAUDE.md`](../CLAUDE.md) (working rules).
2. Have it set up the build as described in [tech stack and build](04-architecture/tech-stack-and-build.md) and [architecture](04-architecture/architecture.md).
3. Have it work through the [roadmap](08-delivery/roadmap.md) milestone by milestone, test-first, with `./gradlew test` passing after each milestone.
4. Each milestone is done when all acceptance criteria assigned to it have a passing test.
