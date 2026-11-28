# Feature – Map of the Apiaries

As of: 2026-11-28. Status: binding, tile server decided by the owner on 2026-11-28 ([ADR 0104](../07-decisions/0104-map-with-openstreetmap-tiles-used-lightly.md)). Taken up from the backlog (EXT-18) for milestone M40. It continues the map that [apiary position and navigation](apiary-location.md) dropped on 2026-11-05 (AL-11 to AL-13, [ADR 0051](../07-decisions/0051-no-map-position-from-gps-and-other-apps.md)).

The beekeeper places an apiary by a tap on a map and sees all apiaries on one map. The map is an addition: every other feature, and the ways to set a position without a map (AL-01 to AL-10), work without a connection. It is the third feature that goes on the internet, after the weather data ([growing degree sum](growing-degree-sum.md)).

## User Stories
- As a beekeeper at home, I place a new apiary on the map instead of typing coordinates.
- As a beekeeper, I see all my apiaries on one map with the colonies and what is overdue, and open one from there.
- As a beekeeper without a connection, I still see my apiaries as markers and set positions the old ways.

## Acceptance Criteria

### Placing an Apiary
| ID | Criterion |
|---|---|
| AM-01 | The apiary edit offers "Choose on map" next to "Use current position" and "Paste coordinates". The map opens at the apiary's position, or at the phone's last known position when the apiary has none, or on South Tyrol when neither is known. The phone's last known position is read only when the location permission is already granted; the map never asks for it and never takes a new position by itself (AL-01). |
| AM-02 | A tap on the map places a marker; it can be moved by tapping again. "Use this position" sets latitude and longitude of the apiary (HM-02, HM-04) and closes the map; "Cancel" and the back gesture leave the coordinates as they were. The map shows the coordinates of the marker with 6 decimal places. |
| AM-03 | The map is zoomed in with two fingers and with the buttons "+" and "−". It rotates only on request; the north arrow turns it back. Zoom and the visible area are not stored. |

### All Apiaries on One Map
| ID | Criterion |
|---|---|
| AM-04 | The apiary overview offers "Map" in its title bar. The map shows a marker for every apiary with coordinates and fits them into the first view; apiaries without coordinates are listed below the map with the note that they have no position. |
| AM-05 | A marker shows the apiary's name and the number of its active colonies; a marker with an overdue inspection, or an open task of the apiary or of one of its colonies, is marked as such, in a way that does not depend on colour alone. Markers close together merge into one that shows their number and opens when zoomed. |
| AM-06 | A tap on a marker opens a short card with the name, the active colonies, the number of overdue inspections and the number of open tasks (counted as in AM-05), and the actions "Open colonies" (as the tap on the apiary in the overview) and "Navigate" (AL-10). |

### Map Data and Connection
| ID | Criterion |
|---|---|
| AM-07 | The map shows OpenStreetMap data from one tile server whose address is a single value in the code; "© OpenStreetMap contributors" is visible on every map and opens openstreetmap.org/copyright on a tap. |
| AM-08 | Tiles load only while a map is open, never in advance and never for whole areas. Every request carries `User-Agent` with the app name and version and `Referer: https://hivedirector.app`. No account and no key are used. |
| AM-09 | Tiles are cached on the device according to the cache headers of the server, up to 100 MB; the least recently used go first. The cache is never synced and never backed up (SY-21), and "Delete map cache" in the settings empties it and says how much space it freed. |
| AM-10 | Without a connection, with a refusal or an error of the server, the map shows the markers on a plain background and a message that the map is unavailable; "Use this position" and every other function keep working. The failure is reported in the error log ([error report](error-report.md)) without the area shown or any coordinates. |
| AM-11 | The first time a map opens, one note says that the map loads tiles from the OpenStreetMap server, that the server sees the area shown and the address of the phone, and that the position of the phone is not sent. The note is shown again only when the tile server changes. |
| AM-12 | The about screen's privacy note (AB-05) names the map and the server; the third-party notices list MapLibre (AB-04). |

### Weather Stations on a Map
*Added 2026-11-28* ([ADR 0105](../07-decisions/0105-weather-stations-on-a-map-in-the-station-choice.md)). It uses the stations of the [growing degree sum](growing-degree-sum.md).

| ID | Criterion |
|---|---|
| AM-13 | The choice of a station (GD-07) offers "Map" in its title bar. The map shows a marker for every station of the list and starts on the area of the apiaries with coordinates and the nearest station of each (GD-07); without such an apiary it shows all stations. |
| AM-14 | Chosen stations differ from the others by shape or sign, not only by colour. The apiaries with coordinates are shown for orientation, with their names, in a form that cannot be mistaken for a station. Stations close together merge as in AM-05. |
| AM-15 | A tap on a station opens a card with its name in the app's language, the distance to the nearest apiary with coordinates, the sum of this year only when the device already holds it, and "Choose" or "Remove". Choosing and removing follow GD-08, including the limit of 5 stations and "Undo". |
| AM-16 | Opening the map and tapping a station fetch no weather data. The stations come from the list on the device (GD-09); only the map tiles load, as in AM-08. |
| AM-17 | The attribution, the first-open note, zooming, the offline state and the tile cache are those of the apiary maps (AM-03, AM-07 to AM-11). |

## Out of Scope
- Offline maps and downloading areas in advance.
- Other map layers (satellite, relief, flight ranges), drawing areas, measuring distances and routes inside the app.
- Weather stations on the map of all apiaries (they have their own map, AM-13).
- The elevation of a station or an apiary.
- A GPX export of the apiaries.
- Showing the position of the phone as a moving point.

## Affects
- [Requirements](../01-product/requirements.md): the line "Offline first" adds the map to its exceptions.
- [Apiary location](apiary-location.md): AL-11 to AL-13 point here; AL-04 stays "Paste coordinates".
- [About](about.md): AB-04 and AB-05 (AM-12).
- [Backup and sync](sync.md): the tile cache is excluded (AM-09, SY-21).
- User manual: a section "Map" in every language (UM-*).
- A new module `:feature:map`; the tile cache and the tile source in `:core:data`; marker data from the existing apiary queries.
- A new `ErrorArea` and a step `Steps` for opening a map (AM-10); string names start with `map_`.
- Dependency: MapLibre Native for Android, with Gradle dependency verification ([#145](https://github.com/oswin02/HiveDirector/issues/145)).
