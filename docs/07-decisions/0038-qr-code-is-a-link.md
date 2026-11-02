# 0038 – The QR Code Is a Link to the App

Date: 2026-11-02. Status: accepted. Replaces the format of [ADR 0004](0004-qr-code-format.md).

## Context
A label with `HD|<number>|<UUID>` opens only in the app's own scanner. The phone's camera shows the text and nothing else, so a beekeeper always has to open the app first. The owner wants the camera to open HiveDirector directly. Nobody uses the app in production yet, so printed labels need not stay readable.

## Decision
The QR code is the link `https://hivedirector.app/h/<hive UUID>?n=<hive number>`, the number percent-encoded (QR-01).

- The UUID decides which hive is meant; the number stays a human-readable check, as before.
- The app claims the path `/h/` of `hivedirector.app` as a verified Android App Link (QR-26). The camera, Google Lens or any app opening the link starts HiveDirector, which handles it like a scan (QR-22–QR-25).
- The domain belongs to the owner. It serves `/.well-known/assetlinks.json` with the package names and certificate fingerprints of the app, and for people without the app a short page about HiveDirector. Hosting can move at any time; the address on the labels never changes.
- Codes of the old format `HD|…` are no longer read (QR-03).

## Alternatives
- **Keep `HD|…`:** no domain needed, but the camera opens nothing. Rejected by the owner.
- **Own URI scheme (`hivedirector://…`):** no domain, but most camera apps do not open such links. Rejected.
- **`oswin02.github.io`:** free, but the address is tied to a GitHub account; renaming or leaving it breaks every printed label. Rejected for labels that last for years.
- **Read old labels too:** not needed, as no labels are in use.

## Consequences
- Labels hold about 80 characters instead of 50; the QR code gets a little denser and still fits the default 60 × 65 mm label.
- The owner registers `hivedirector.app` and hosts the verification file; until then, links open the app only after the user allows it in the Android settings ("Open by default").
- The same domain can carry the privacy policy for the store listing.
- A change of the domain would need new labels; it is chosen once.
