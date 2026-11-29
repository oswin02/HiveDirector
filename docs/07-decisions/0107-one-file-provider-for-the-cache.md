# 0107 – One FileProvider for the Files in the Cache

Date: 2026-11-28. Status: accepted.

## Context
Every feature that shares a file it makes (PDF, CSV, ZIP, text) declared its own empty subclass of `FileProvider`, its own manifest entry and its own paths file: ten providers, next to the one of `:core:ui` for stored attachments (audit of 2026-11-28).

## Decision
`:core:ui` declares one `CacheFileProvider` with the authority `<package>.files` and one paths file, which lists each shared folder of the cache by name. `CacheFileSharing` shares every such file through it. A new shared folder is one line in that paths file. Attachments stay with `AttachmentFileProvider`: they lie in the files of the app, not in the cache.

## Alternatives
- **One provider for the cache and the attachments:** one class less, but one authority could then grant access to the stored photos and receipts and to the files made for sharing. Keeping them apart costs one small class. Rejected.
- **The whole cache as one path:** nothing to add for a new folder, but other folders of the cache, such as the camera's photos before they are stored or the weather and map data, could be shared by mistake. Rejected.
- **Keep one provider per feature:** each module stands alone, but ten times the same code and configuration. Rejected.

## Consequences
- A shared link now names the authority `<package>.files` instead of one per feature. Links are made for one share and are not stored, so nothing has to be moved over.
- What a beekeeper shares, and how, does not change.
- A folder that is not listed cannot be shared; the test of file sharing covers each listed folder.
