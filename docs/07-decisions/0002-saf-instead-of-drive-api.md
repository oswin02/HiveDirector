# 0002 – Storage Access Framework Instead of the Google Drive API

Date: 2026-10-19. Status: accepted.

## Context
The sync file must live in the user's cloud storage. Google Drive is the most common one on Android; others (Nextcloud, OneDrive) offer apps that expose folders to the system.

## Decision
The app accesses the sync folder only through the Storage Access Framework (SAF). The user picks the folder in the system dialog, and the app persists the permission. No Drive API, no custom OAuth.

## Alternatives
- **Google Drive REST API with OAuth:** reliable change detection, but needs a Google Cloud project, OAuth consent screen and API keys, and covers only Drive. Rejected for the MVP.
- **Provider SDKs (Dropbox, OneDrive):** one integration per provider. Moved to "later" in the [requirements](../01-product/requirements.md#later).
- **WebDAV directly:** good for Nextcloud, but needs credential handling. Moved to "later".

## Consequences
- One code path covers Google Drive and every folder provider app.
- No secrets or API keys in the app.
- Behaviour depends on the provider app (caching, conflict copies, delayed upload). The app must cope with a stale or overwritten file.
- A lost permission or moved folder must be detected and shown as "Connection lost".
