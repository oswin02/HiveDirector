# 0130 – Support Through a Link to the Website

Date: 2026-12-16. Status: accepted. Builds on [0082](0082-open-source-under-apache-2.md) and [0023](0023-google-play.md).

## Context
The app is free and open source and sells nothing ([ADR 0082](0082-open-source-under-apache-2.md)). The owner wants to give users a way to support the project voluntarily. The app is published on Google Play ([ADR 0023](0023-google-play.md)), whose payment policy is strict about payments for digital content inside apps.

## Decision
- The about screen has one entry that opens the support page on `hivedirector.app` in the phone's browser (AB-10). The page explains how to support the project: by testing the app (the closed test on Google Play, [ADR 0110](0110-play-upload-to-internal-and-closed-test.md)) and reporting errors and wishes, or by a donation; the payment itself takes place there and at the providers named there (for example GitHub Sponsors).
- The app has no payment function: no Google Play Billing, no amounts, no payment data. No pop-up, reminder or badge asks for support, and no function depends on it (AB-11).
- The entry and the page are worded as information about the project, not as a request for payment.
- The repository gets a `.github/FUNDING.yml` for the sponsor button on GitHub.

## Alternatives
- **Donations through Google Play Billing in the app:** the cleanest way under the store's rules, but it needs a billing library, a product list and a share to Google, for a small expected amount. Rejected.
- **Payment links inside the app:** closest to the user, but the highest risk with the store's payment policy. Rejected.
- **No support option:** nothing to maintain, but beekeepers who want to give something have no way. Rejected.

## Consequences
- The website needs a support page in German and English before the release with this entry. Its address is a constant in the code (AB-12).
- An opened link to a page that takes donations can still be questioned in a store review; the wording of the entry (AB-11) and the page keeps the risk low, and the policy is checked in the Play Console before each release.
- Donations are income of the owner; the tax treatment is the owner's matter and not part of the app.
- The app and its privacy note stay unchanged: the browser, not the app, talks to the website.
