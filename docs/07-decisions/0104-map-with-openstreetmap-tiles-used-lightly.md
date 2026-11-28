# 0104 – A Map With the Tiles of the OpenStreetMap Server, Used Lightly

Date: 2026-11-28. Status: accepted. Takes up the map plan of [ADR 0044](0044-map-with-openstreetmap.md) that [ADR 0051](0051-no-map-position-from-gps-and-other-apps.md) postponed; closes the open point "which tile server" of EXT-18. Builds on the internet access of [ADR 0100](0100-weather-data-from-the-open-data-hub-in-steps.md).

## Context
ADR 0051 dropped the map because every tile server had a drawback and the app loaded nothing from the internet. Since M39 the app does go online on its own account (weather data, with the website as `Referer`). Placing an apiary from home and seeing all apiaries on one map are still missing. The owner decided on 2026-11-28 to use the free server of the OpenStreetMap Foundation, used lightly.

## Decision
- The map shows OpenStreetMap data, rendered with MapLibre Native for Android (BSD licence), with the attribution "© OpenStreetMap contributors" always visible.
- Tiles come from the standard OpenStreetMap server. The tile URL is one value in one place in the code, so another server replaces it without a change elsewhere.
- Every tile request identifies the app: `User-Agent` with the app name and version, `Referer: https://hivedirector.app` ([ADR 0100](0100-weather-data-from-the-open-data-hub-in-steps.md)). No account and no API key, so the open source code needs no secret.
- Light use as the server's policy asks: tiles load only while a map is open, never in advance and never for whole areas; there is no offline map. Tiles are kept in a device-local cache that follows the HTTP cache headers of the server, at most 100 MB, and are never synced.
- The map is an addition. Without a connection, or when the server refuses, the map shows the markers on a plain background and says that the map is unavailable; pasting coordinates, the position from the phone and navigation work as before (AL-01 to AL-10).
- The phone's position is not sent. The server sees only which area is shown and the IP address of the phone, and the privacy note says so.

## Alternatives
- **A hosted provider with an API key (MapTiler, Stadia and others):** more stable and perhaps offline use, but needs an account and a key that cannot sit in an open source repository, and adds a second party to the privacy note. Rejected.
- **Google Maps SDK:** needs billing, an API key and Google Play services. Rejected as in ADR 0044.
- **Only a GPX export for a map app:** no internet, but no placing by tap. Kept in the backlog as a smaller alternative, not built.
- **Own tile server or a self-hosted style:** cost and maintenance for a hobby project. Rejected.

## Consequences
- A third host receives requests from the app (after ML Kit and the Open Data Hub). The privacy note (AB-05), the privacy policy and the Play Console Data safety answers add the map.
- The app depends on a server it does not run. If the policy or the load rules change, only the tile URL and the cache rules change; the open point is recorded in the [open questions](../08-delivery/open-questions.md).
- MapLibre and its licence appear in the third-party notices (AB-04, [ADR 0027](0027-third-party-notices-from-build.md)); the dependency is added with Gradle dependency verification ([#145](https://github.com/oswin02/HiveDirector/issues/145)).
- The size of the app grows by the native library of MapLibre (13.8.0): about 4.6 MB more to download for a 64-bit phone (13 MB installed); the universal release APK with all four processor types grew from 77 MB to 129 MB, which only matters outside the app bundle (measured 2026-11-28).
- MapLibre declares `ACCESS_NETWORK_STATE` and `ACCESS_WIFI_STATE` in its manifest.
