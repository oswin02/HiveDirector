# 0044 – A Map With OpenStreetMap Data, the First Feature Using the Internet

Date: 2026-11-04. Status: superseded by [ADR 0051](0051-no-map-position-from-gps-and-other-apps.md) on 2026-11-05. Extended the "offline first" principle of the [requirements](../01-product/requirements.md#technology).

## Context
Apiaries have coordinates (HM-01), but nobody types coordinates. The beekeeper wants to place an apiary on a map and see all apiaries on one map ([apiary location and map](../02-features/apiary-location.md), AL-04, AL-11). A map needs map data that the app cannot ship for all of Europe. Up to now HiveDirector sends nothing anywhere except through ML Kit and the user's own sync folder, and the privacy note says so (AB-05). The internet permission is already in the app because ML Kit declares it.

## Decision
- The map shows OpenStreetMap data, rendered with MapLibre Native for Android (BSD licence), with the attribution of AL-12.
- Tiles come from a tile server set in one place in the code. Which server is used, and on which terms, is decided before M18 is built ([open questions](../08-delivery/open-questions.md#ext-10-apiary-location-and-map)); the app identifies itself to it as its terms require and never downloads areas in advance.
- Tiles are loaded only while a map is open and kept in a device-local cache of at most 100 MB (AL-13). Positions, navigation links and every other feature work without a connection.
- The phone's position is never sent anywhere; the tile server only sees which area is shown. The privacy note and the privacy policy say so (AL-14), and the Play Console answers are checked.
- Navigation goes through a standard geo link to the map app the beekeeper uses (AL-10), not through the map in HiveDirector.

## Alternatives
- **No map; position from GPS and navigation by geo link only:** fully offline and without a new library, but no placing at home and no overview of all apiaries. Rejected by the owner.
- **Google Maps SDK:** familiar look, but needs an API key with billing, ties the app to Google Play services and sends usage to Google. Rejected.
- **osmdroid:** a simple raster map for Android, but it is no longer actively developed. Rejected.
- **Map data shipped with the app or downloaded per region:** works offline, but adds hundreds of MB and needs updates. Rejected for now; downloading areas in advance is out of scope (AL-13).

## Consequences
- HiveDirector loads data from the internet for the first time; the privacy note, the privacy policy and the Data safety answers in the Play Console change with M18.
- The map library and its licence appear in the list of third-party libraries (AB-04, [ADR 0027](0027-third-party-notices-from-build.md)) and in the tech stack.
- The app depends on a tile server it does not run. If its terms change, only the one place in the code changes.
- The map is an addition: without a connection, the map shows only the markers (AL-13).
