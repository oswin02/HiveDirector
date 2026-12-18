# HiveDirector – Cyber Resilience

As of: 2026-11-20. Status: draft. The decisions in it were agreed with the project owner on 2026-11-12. The legal reading is based on summaries of Regulation (EU) 2024/2847 (Cyber Resilience Act, CRA) and has not been checked against the text or by a lawyer; check the points marked *to check* before relying on them.

How HiveDirector meets the CRA and what it does about security vulnerabilities. The tools are chosen in [ADR 0068](../07-decisions/0068-security-tooling.md). The checklist is [issue #97](https://github.com/oswin02/HiveDirector/issues/97).

## Role and Scope
- HiveDirector is a product with digital elements that is offered on Google Play. *Changed 2026-11-20:* it is free open source software without a sale or a subscription ([ADR 0082](../07-decisions/0082-open-source-under-apache-2.md), [ADR 0083](../07-decisions/0083-simplified-and-extended-view.md)), and the CRA leaves open source software outside a commercial activity out of its scope. *Checked 2026-11-26 against the text:* the Regulation covers only products supplied "in the course of a commercial activity", "whether in return for payment or free of charge" (Art. 3(22)); software that is not monetised by its manufacturer is not a commercial activity (Recital 18), and neither is accepting donations without the intention of making a profit (Recital 15). Publishing on Google Play does not make it one. It does become one by a price for the app or for support above actual cost, by donations above the costs, by a platform through which other services are monetised, or by making the processing of personal data a condition of use for reasons other than security, compatibility or interoperability (Recital 15). So the app is outside the scope as long as none of these applies ([ADR 0093](../07-decisions/0093-cra-process-kept-declaration-only-if-commercial.md)). The process below is kept all the same.
- The manufacturer is the owner of the project, Oswald Pitscheider (name and address as in the legal notice, AB-06).
- The product is in no "important" or "critical" class. *Checked 2026-11-26:* Annex III (important products, class I and II) and Annex IV (critical products) name operating systems, browsers, password managers, VPNs, firewalls, smart home products and the like; a record-keeping app for beekeepers is in none of them, so it is a default product. For a default product the manufacturer may use the internal control procedure (module A of Annex VIII), Art. 32(1)(a).
- Dates: the duty to report actively exploited vulnerabilities and severe incidents applies since 2026-09-11, all other duties from 2027-12-11. The app is not yet public on Google Play (2026-11-11); this process must work before it is.

## Reporting a Vulnerability
- Reports go to **hivedirector@proton.me**, in German, English or Italian. The address is in `SECURITY.md`, in `/.well-known/security.txt` and on the page `/security/` of `hivedirector.app` (the repository is private, so the website is the public place).
- The policy asks reporters to give the app version and the steps to reproduce, to keep details private until a fix is out, and not to touch other people's data. It promises not to take action against reporters who follow it.
- Response targets (proposed): confirmation within 7 days, a first assessment within 14 days, a fix or a decision within 90 days; an actively exploited vulnerability is handled at once.

## Handling and Reporting Duty
1. **Receive and confirm.** Write down date, reporter, version and the report in a private log (not in the public repository).
2. **Assess.** Reproduce, decide severity and whether the vulnerability is actively exploited.
3. **Fix.** Change the code test-first, release a new version, state the fix in the release notes in plain words.
4. **Report to the authorities** when a vulnerability is actively exploited or an incident is severe (CRA Art. 14): an early warning within 24 hours of becoming aware, a notification within 72 hours, a final report 14 days after a fix or measure is available (for incidents: one month after the notification). Reports go through ENISA's single reporting platform, which routes them to the national CSIRT as well. The Regulation names the single reporting platform managed by ENISA and says it routes to the national CSIRT designated as coordinator (Art. 14 and 16, Recitals 65 and 69); the duty applies from 2026-09-11. The deadlines above are confirmed by Art. 14. Only whether the platform is live and its address is still *to check on the ENISA website* before the app goes public. While the app is outside the scope (see above) the duty does not bind, but the steps stay the process.
5. **Inform users.** Release notes and the store listing; for a serious case also a notice on the website.
6. **Close.** Add the case to the log and check whether the risk assessment below needs a change.

## Software Bill of Materials
- Every release has a machine-readable SBOM in the CycloneDX JSON format, generated from the Gradle build, attached to the GitHub release as `HiveDirector-X.Y.Z.cdx.json`.
- The list of libraries in the about screen ([ADR 0027](../07-decisions/0027-third-party-notices-from-build.md)) is for users and is not the SBOM.
- *Checked 2026-11-26:* Annex I Part II point 1 asks for a software bill of materials "in a commonly used and machine-readable format covering at the very least the top-level dependencies". CycloneDX JSON with all dependencies meets that. The Regulation fixes no format; later technical guidance may, so renew the check when it appears. The SBOM need not be handed to users (Annex II point 9: only if the manufacturer decides to), the release asset is a choice.

## Dependencies
- Dependabot watches the Gradle dependencies and the GitHub Actions weekly and reports known vulnerabilities. Minor and patch updates come grouped, once a release is 7 days old.
- Security updates go into the next release; for an actively exploited vulnerability the release is made at once.
- Every GitHub Action is pinned by its commit SHA, with the version as a comment, so a changed action cannot enter a release build unnoticed.
- Gradle dependency verification ([#145](https://github.com/oswin02/HiveDirector/issues/145)): `gradle/verification-metadata.xml` holds the SHA-256 checksum of every library and build tool; a library whose checksum differs fails the build.
- After a dependency or plugin update, renew the checksums with `./gradlew --write-verification-metadata sha256 test lintDebug assembleRelease bundleRelease cyclonedxDirectBom`, then read the diff of the file: only the updated libraries may change. In a Dependabot pull request the workflow `dependabot-checksums.yml` does this step and commits the file; minor and patch updates then merge by themselves once the CI is green, major updates wait for the owner ([ADR 0129](../07-decisions/0129-dependabot-merges-minor-and-patch-updates.md)).

## Support Period
The app promises no support period ([ADR 0094](../07-decisions/0094-no-promise-about-the-length-of-security-updates.md), AB-08 removed). Vulnerabilities are still handled as described above, as far as the owner can. If the app becomes commercial, the Regulation asks for a support period of at least five years unless the product is expected to be in use for less (Art. 13(8)) and for its end date in the information to users (Annex II point 7); a new decision record sets it then.

## Risk Assessment (draft)
The app has no server and no account ([ADR 0001](../07-decisions/0001-no-backend-file-sync.md)). The developer receives no user data, which limits what can go wrong.

| Surface | Threat | Measure |
|---|---|---|
| Records on the phone | Another app or person reads them | App-private storage; no export besides the sync file and the user's own share actions; Android's backup carries records but not the device state (SY-21) |
| Sync file in the user's folder | People with access to the folder read or change it | Not encrypted; the folder belongs to the user and the privacy policy says who sees it; a damaged file, a file of another format or one from a newer app version is rejected and nothing is written (SY-07, SY-08) |
| QR labels and their links | A forged label creates or opens records | A scan opens records and creates none without the beekeeper's confirmation (QR-25), except in "Move hives here by scan", which the beekeeper starts at one apiary and where each change is confirmed by vibration, counted and summarised (WA-20, ADR 0080); the UUID decides; unknown codes only show a notice; links are verified App Links (QR-26) |
| Google Maps short links | A shared link leads somewhere harmful | The app only follows links of Google hosts, with a few redirects, and sends no records (AL-05, AL-14) |
| Weather data | The Open Data Hub answers with wrong or oversized data, or is slow | Only numbers are read from the answer, a day needs 75 % of its measurements, fetching is in steps with a pause and stops at the first refusal; no records are sent (GD-12, GD-19, [ADR 0100](../07-decisions/0100-weather-data-from-the-open-data-hub-in-steps.md)) |
| Camera and scanning library | Data goes to Google unasked | Consent before the first scan, withdrawable (QR-55, QR-56, [ADR 0066](../07-decisions/0066-ml-kit-consent-before-the-first-scan.md)); checked in the emulator |
| Position of the phone | Position leaks | Read only on a tap, never in the background, never sent by the app (AL-14) |
| Error report | Content of records leaks | No record content, addresses replaced, shared only by the beekeeper (ER-02) |
| Third-party libraries | A known vulnerability in a dependency | SBOM and Dependabot, see above |
| Build and release | A changed tool or stolen key puts bad code into a release | Actions pinned by SHA; keystore and passwords outside the repository, in CI secrets; Google Play delivers the app |

Review this table at the end of every milestone and after every report.

## Technical Documentation
What the technical documentation consists of, and where it lives:
- The specification in `docs/` (requirements, features, data model, architecture, decisions) and this document, in the repository.
- The SBOM of each release, on its GitHub release.
- The test results of every change, in the CI runs; `./gradlew test` passes before a task counts as done.
- The log of reported vulnerabilities (private, with the owner).

The documentation and the EU declaration of conformity are kept for ten years after the product was placed on the market or for the support period, whichever is longer (Art. 13(13), checked 2026-11-26). The repository is private on GitHub: keep a copy of the documentation and of each release outside GitHub as well.

## Declaration of Conformity and CE Marking
Due before a product in scope is made available on the market after 2027-12-11 (Art. 13, 28, 30). While the app is outside the scope the declaration is not issued and no CE marking is affixed ([ADR 0093](../07-decisions/0093-cra-process-kept-declaration-only-if-commercial.md)); a draft is ready in [EU declaration of conformity (draft)](eu-declaration-of-conformity-draft.md) so that it can be issued within a release if the app becomes commercial. Tracked in [#144](https://github.com/oswin02/HiveDirector/issues/144), the open point is in [open questions](../08-delivery/open-questions.md#security-and-compliance).

What the Regulation requires, checked 2026-11-26:
- **Declaration** (Art. 28, Annex V): name, type and identification of the product, manufacturer's name and address, the statement that it is issued under the manufacturer's sole responsibility, the object of the declaration, the statement of conformity with the Union harmonisation legislation, the standards or specifications used, notified body if any, place, date, name, function and signature. It states that the essential requirements of Annex I are demonstrated. It is made available in the languages of the Member States where the product is sold.
- **CE marking** (Art. 29, 30): for software on the declaration itself or on an easily accessible page of the website that accompanies it; affixed before the product is placed on the market.
- **Information for users** (Annex II): manufacturer's name and contact, the single point of contact for vulnerabilities and the disclosure policy, identification and intended purpose, known risks, where the declaration can be read, the type of support and the **end date of the support period**, instructions for secure use, updates and decommissioning, and optionally where the SBOM is. The about screen and the website carry most of this already (AB-06, AB-07, AB-09, `SECURITY.md`); the end date of the support period is the one item to add when the declaration is issued, together with a new decision on the support period.

## Upkeep
- Renew the `Expires` date of `security.txt` at every release; it must never be more than a year ahead.
- Check the points marked *to check* before the app goes public (left: whether the ENISA platform is live).
- Every time money, donations, paid support or a condition on personal data comes near the app, check Recital 15 and [ADR 0093](../07-decisions/0093-cra-process-kept-declaration-only-if-commercial.md) first.
