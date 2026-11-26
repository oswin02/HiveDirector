# EU Declaration of Conformity (draft, not issued)

Status: draft of 2026-11-26. **Not issued and not signed.** Under [ADR 0093](../07-decisions/0093-cra-process-kept-declaration-only-if-commercial.md) the declaration is issued only if the app becomes a commercial product. The structure follows Annex V of Regulation (EU) 2024/2847 and Art. 28. How it is used is in [cyber resilience](cyber-resilience.md#declaration-of-conformity-and-ce-marking).

Before issuing: fill the fields in `<angle brackets>`, check them against the Regulation and the implementing acts then in force, have the owner read and sign, publish it on the website (also the place for the CE marking, Art. 30(1)), keep a copy outside GitHub for ten years or the support period, whichever is longer (Art. 13(13)), and update it with every release that changes the product or the standards used. Provide it in the languages required by the Member States where the app is sold (at least German, Italian and English).

## EU Declaration of Conformity No. `<year>-<number>`

1. **Product:** HiveDirector, Android app for beekeeping (product with digital elements, software). Version `<X.Y.Z>`, application ID `<application id>`, available on Google Play. Identification for traceability: version name and code of the release, SHA-256 of the signed bundle `<hash>`.
2. **Manufacturer:** Oswald Pitscheider, `<address as in the legal notice, AB-06>`, `<contact e-mail>`. No authorised representative.
3. This declaration is issued under the sole responsibility of the manufacturer.
4. **Object of the declaration:** the product described in point 1, release `<X.Y.Z>`.
5. The object of the declaration described above is in conformity with Regulation (EU) 2024/2847 of the European Parliament and of the Council of 23 October 2024 (Cyber Resilience Act); the fulfilment of the essential cybersecurity requirements of Annex I has been demonstrated.
6. **Standards, specifications, certification:** `<none applied / list of harmonised standards or common specifications used>`.
7. **Conformity assessment:** internal control procedure (module A of Annex VIII), carried out by the manufacturer. No notified body involved. Technical documentation as in [cyber resilience](cyber-resilience.md#technical-documentation), kept by the manufacturer.
8. **Additional information:** support period until `<end date, to be decided before issuing; the app promises none today, ADR 0094>` (Annex II point 7); point of contact for vulnerabilities and disclosure policy: `<hivedirector@proton.me>`, `SECURITY.md`; SBOM of the release: GitHub release, `HiveDirector-X.Y.Z.cdx.json`.

Signed for and on behalf of the manufacturer:

Place and date of issue: `<place>, <date>`

Name and function: Oswald Pitscheider, manufacturer

Signature: `<signature>`

## CE marking
Affixed to this declaration and to the page of the website where it is published, before the release is made available (Art. 30(1) and (3)). No notified body, so no identification number follows it.
