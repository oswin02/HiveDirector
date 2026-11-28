# 0051 – No Map in the App: Position From the Phone, Navigation and Coordinates Through Other Apps

Date: 2026-11-05. Status: accepted, partly replaced by [0104](0104-map-with-openstreetmap-tiles-used-lightly.md) (the app has a map; the position from the phone, navigation and coordinates through other apps stay). Replaces [ADR 0044](0044-map-with-openstreetmap.md). Amended by [ADR 0052](0052-google-maps-short-links-are-looked-up-when-shared.md): a shared Google Maps short link is looked up.

## Context
[ADR 0044](0044-map-with-openstreetmap.md) planned a map with OpenStreetMap data for M18. Before it was built, the open question about the tile server turned into a bigger one: the free OpenStreetMap server forbids offline use and gives no guarantee, a commercial provider or Google Maps needs an account, an API key and more privacy statements, and every choice makes HiveDirector load data from the internet for the first time. What the beekeeper needs at the apiary is smaller: take the position with one tap, and open it in the navigation app they already use.

## Decision
- HiveDirector has no map. It sends no map requests and loads nothing from the internet for this feature.
- The position comes from the phone's location, taken only when the beekeeper taps "Use current position" (AL-01 to AL-03).
- Navigation goes through a standard `geo:` link to the map app of the beekeeper's choice (AL-10).
- A position found in a map app is handed over through that app: the beekeeper copies the coordinates and pastes them (AL-04), or shares the place to HiveDirector (AL-05). The app reads coordinates from links that contain them and never resolves a link over the internet; for a short link it shows how to copy the coordinates instead.
- Placing an apiary on a map and the overview map of all apiaries (the former AL-04 and AL-11 to AL-13) are not built. They stay in the backlog as EXT-18.

## Alternatives
- **Map with OpenStreetMap data (ADR 0044):** place on a map and see all apiaries at once, but the first internet access, a map library, a tile server the app does not run and more privacy text. Postponed to EXT-18.
- **Google Maps SDK:** least code, but needs a billing account, an API key, Google Play services and more privacy statements; the tile cache cannot be controlled. Rejected as in ADR 0044.
- **Resolve shared short links over the internet:** would make sharing from Google Maps work in one step, but needs a connection and contacts Google. Rejected for now; copying coordinates works offline.
- **Export all apiaries as a GPX file for a map app:** gives an overview without an own map. Not decided; noted in EXT-18.

## Consequences
- Nothing new leaves the phone, the privacy note stays short (AB-05 only adds the position, AL-14), and the app needs no new library.
- The beekeeper sees the map only in the map app. Placing an apiary from home takes one copy and one paste; an overview of all apiaries is missing.
- The location permission is new; the position is stored only as the apiary's coordinates (HM-02), which sync like any other apiary field.
- ADR 0044 stays as the record of the map plan; EXT-18 can take it up again.
