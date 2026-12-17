# 0124 – Screenshots in Folders per Language and Device

Date: 2026-12-17. Status: accepted. Adds to [0020](0020-screenshots-per-release.md).

## Context
`docs/screenshots/` held about 90 images in one flat folder, named `<language>-[<tablet>-]<screen>.png`. It was hard to see which images belong to which language and device, and images that the tour no longer recorded stayed behind unnoticed. The gallery showed only part of the screens, in English and German twice ([#295](https://github.com/oswin02/HiveDirector/issues/295)).

## Decision
- The screenshot test writes `docs/screenshots/<language>/<device>/<screen>.png`, with the devices `phone`, `tablet7` and `tablet10`. The store copy reads from there.
- The gallery [`docs/screenshots/README.md`](../screenshots/README.md) shows every screen in English only. The German images stay: the German manual and the German store listing use them.
- `tools/manual-check.py` takes a picture as being in the chapter's language when it lies under `docs/screenshots/<language>/`.

## Alternatives
- **Keep the flat folder and only shorten the gallery:** no change to the test, the build or the manual, but the folder stays hard to read. Rejected.
- **Delete the German images:** a smaller repository, but the German manual and store listing would show English screens. Rejected.

## Consequences
- Every manual link to a picture changed once.
- An image the tour no longer records still stays until it is deleted by hand; in a folder per device it is easier to spot.
