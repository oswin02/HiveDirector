# Feature – Apiary Location and Map

As of: 2026-11-04. Status: draft. Taken up from the backlog (EXT-10) for milestone M18 on 2026-11-04. Agreed with the project owner on 2026-11-04: with a map based on OpenStreetMap ([ADR 0044](../07-decisions/0044-map-with-openstreetmap.md)).

The beekeeper records where an apiary is without typing coordinates, sees the apiaries on a map and gets there with one tap. Apiaries already have optional coordinates (HM-01, HM-02, HM-04); this spec fills them and uses them. The map is the first feature that loads data from the internet; everything else keeps working without a connection. Everything here belongs to the beekeeping and stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

## User Stories
- As a beekeeper standing at my apiary, I take its position with one tap.
- As a beekeeper at home, I place an apiary on the map where I know it is.
- As a new helper, I tap "Navigate" and my map app takes me to the apiary.
- As a migratory beekeeper, I see all my apiaries on one map.

## Acceptance Criteria

### Position
| ID | Criterion |
|---|---|
| AL-01 | The apiary edit offers "Use current position", which sets the apiary's latitude and longitude from the phone's location (HM-02, HM-04). The position is taken only on this tap, never in the background, and stored nowhere else. |
| AL-02 | Before the first position, the app explains why it asks for the location permission. It asks for the precise location; with only the approximate one it still takes the position and says that it may be off by up to some kilometres. Without the permission, the field shows how to grant it, and the coordinates can still be typed. |
| AL-03 | When the phone finds no position within 30 seconds, or its location is switched off, a message says so and the coordinates stay as they were. While it searches, the button shows a progress indicator and can be cancelled. |
| AL-04 | The apiary edit offers "Pick on map": the map opens at the apiary's coordinates, otherwise at the phone's position when allowed, otherwise over the operation's other apiaries or the whole of Europe. A tap places the marker, dragging moves it, "Done" takes its position as the coordinates. |

### Navigation and Map
| ID | Criterion |
|---|---|
| AL-10 | An apiary with coordinates offers "Navigate" on its colony list and on the map. It hands a standard geo link with the coordinates and the apiary's name to Android, which opens the map app the beekeeper chose or lets them choose. Without any app for geo links, a message says so. |
| AL-11 | The apiary overview opens a map of all apiaries with coordinates, each a marker with its name. Tapping a marker shows its name, the number of active colonies and the overdue inspections (LO-04), with "Open" for its colony list and "Navigate" (AL-10). The map says how many apiaries have no coordinates. |
| AL-12 | The map shows OpenStreetMap data with the attribution "© OpenStreetMap contributors" visible at all times, linking to the licence. |
| AL-13 | Map tiles are loaded only while a map is open. Tiles loaded once are kept on the phone, up to 100 MB, so a map seen before also shows without a connection; without a connection and without kept tiles, the map shows the markers on an empty background with a hint. The kept tiles are not part of the sync file or the Android backup. |
| AL-14 | The privacy note (AB-05) and the privacy policy say that opening a map loads map tiles from the map server, which sees the phone's internet address and the area shown, and that the phone's position is never sent anywhere. |

## Changed Criteria
- AB-05: the privacy note adds the map server (AL-14).

## Out of Scope
- Downloading map areas in advance for apiaries without reception
- Routes, distances and travel times inside the app
- Positions of single hives, and tracking the phone's position over time
- Areas or boundaries of apiaries, e.g. for flight radius or forage
