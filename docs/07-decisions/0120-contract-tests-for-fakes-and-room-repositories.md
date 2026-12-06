# 0120 – Contract Tests Run the Same Cases Against a Fake and Its Room Repository

Date: 2026-12-06. Status: accepted.

## Context
The repository check of 2026-12-04 ([#278](https://github.com/oswin02/HiveDirector/issues/278)) found that `:core:testing` holds more than 40 hand-written fakes and that nothing proves they behave like the Room repositories. Every ViewModel test trusts them. A fake that differs hides a bug in a screen test or reports a failure the app never has. The first look found one: the apiary fake sorted by plain name, the Room repository in natural order (LO-07).

## Decision
- A **contract test** is an abstract test class with the cases of one repository kind. Two subclasses run it: one against the fake (plain JVM, no database) and one against the Room repository (Robolectric, in-memory database, no emulator).
- The contract classes live in `:core:data` `src/test`, package `…core.data.contract`, because only that module sees both the fakes (`:core:testing`) and the Room repositories, and its tests already run JUnit 4 on Robolectric. The fake subclass uses the plain JUnit 4 runner.
- The cases carry the criterion IDs of the feature specs (`HM-24`, …), named identically in both variants, because they are the same methods.
- The contract holds only what both variants can show: results (`WriteResult`), the observed lists and the records' content. It does not compare record meta (ids, versions, timestamps), which the fake invents. Rules a fake cannot know (for example that a hive exists) stay in the Room test of that repository.
- A fake that differs is changed, never the contract. Each difference is named in the report of the task.
- Both variants use the same date: the Room clock is set to `TODAY` of `:core:testing`.
- A fake with business rules gets a contract test. This is added to the [testing strategy](../06-quality/testing-strategy.md). The first contracts cover apiaries and colonies; the other repositories follow one kind at a time.

## Alternatives
- **Contract classes in `:core:testing`:** it uses JUnit 5 and has no Room; the Room variant would need a Robolectric setup in a module that is not meant to have one.
- **Only Room tests and no fake tests:** the fakes keep drifting without anyone noticing.
- **Replace the fakes by in-memory Room databases in the ViewModel tests:** removes the drift but makes every ViewModel test slower and needs Robolectric in every feature module.

## Consequences
- A change to a rule in a Room repository fails the fake variant until the fake follows.
- Each repository kind adds one contract class and two small subclasses.
