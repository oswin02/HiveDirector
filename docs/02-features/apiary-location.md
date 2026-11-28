# Feature – Apiary Position and Navigation

As of: 2026-11-06. Status: binding. Taken up from the backlog (EXT-10) for milestone M18 on 2026-11-04. On 2026-11-05 the map was dropped from it: the owner chose a position from the phone, navigation through the map app and coordinates handed over by map apps, without a map in HiveDirector ([ADR 0051](../07-decisions/0051-no-map-position-from-gps-and-other-apps.md), replacing [ADR 0044](../07-decisions/0044-map-with-openstreetmap.md)); a shared Google Maps short link is looked up with one request ([ADR 0052](../07-decisions/0052-google-maps-short-links-are-looked-up-when-shared.md)). The map was taken up again as EXT-18 for milestone M40 and is specified in [map of the apiaries](apiary-map.md) ([ADR 0104](../07-decisions/0104-map-with-openstreetmap-tiles-used-lightly.md)); this spec covers what works without it.

The beekeeper records where an apiary is without typing coordinates and gets there with one tap. Apiaries already have optional coordinates (HM-01, HM-02, HM-04); this spec fills them and uses them. Apart from looking up a shared Google Maps short link (AL-05), nothing here loads data from the internet. Everything belongs to the beekeeping and stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

## User Stories
- As a beekeeper standing at my apiary, I take its position with one tap.
- As a beekeeper at home, I copy a place from my map app, or share it from Google Maps, and the apiary has its position.
- As a new helper, I tap "Navigate" and my map app takes me to the apiary.

## Acceptance Criteria

### Position
| ID | Criterion |
|---|---|
| AL-01 | The apiary edit offers "Use current position", which sets the apiary's latitude and longitude from the phone's location (HM-02, HM-04). The position is taken only on this tap, never in the background, and stored nowhere else. |
| AL-02 | Before the first position, the app explains why it asks for the location permission. It asks for the precise location; with only the approximate one it still takes the position and says that it may be off by up to some kilometres. Without the permission, the field shows how to grant it, and the coordinates can still be typed. |
| AL-03 | When the phone finds no position within 30 seconds, or its location is switched off, a message says so and the coordinates stay as they were. While it searches, the button shows a progress indicator and can be cancelled. |

### Coordinates From Other Apps
| ID | Criterion |
|---|---|
| AL-04 | The apiary edit offers "Paste coordinates": it reads the clipboard only on this tap and sets latitude and longitude when the text holds a pair of coordinates in decimal degrees, latitude first, e.g. `46.7152, 11.6562`. The pair is separated by a comma, a semicolon, a space or a line break; the decimal separator is a point, or a comma when the pair is separated by a semicolon or a line break (`46,7152; 11,6562`). Values outside −90 to 90 and −180 to 180 (HM-04) and other texts change nothing and show a message that says how to copy coordinates, e.g. in Google Maps by pressing a point and tapping the coordinates. |
| AL-05 | HiveDirector accepts a place shared to it from a map app. It reads the position from a `geo:` link, an OpenStreetMap link (`mlat` and `mlon`, or `#map=zoom/latitude/longitude`), a Google Maps address that contains the coordinates (`@latitude,longitude`, `!3d…!4d…` or `query=latitude,longitude`), or coordinates as in AL-04. It then asks for which apiary, a new one or an existing one, and opens that apiary's edit with latitude and longitude filled in; nothing is saved before "Save". A link of Google Maps' shortener (`https://maps.app.goo.gl/…`, `https://goo.gl/maps/…`) holds no coordinates; the app then asks that one address where it leads, only on this share, and reads the coordinates from the address it is sent to: at most five redirects, a time limit of 10 seconds each, and only redirects to the shortener and to Google's own map and consent addresses. Without a connection, when the answer holds no position, and for shared text without any position, a message says how to copy the coordinates (AL-04). The app contacts no other address. |

### Nearest Apiary ([#252](https://github.com/oswin02/HiveDirector/issues/252), [ADR 0103](../07-decisions/0103-nearest-apiary-within-500-metres.md))
| ID | Criterion |
|---|---|
| AL-15 | Next to a choice of an apiary, "Apiary nearby" takes the phone's position as in AL-01 and chooses the apiary with coordinates that is nearest, when it lies within 500 m. Apiaries without coordinates are ignored. The position is used only for this choice and stored nowhere. |
| AL-16 | When no apiary lies within 500 m, a message says so and the choice stays as it was. Without the permission, with the location switched off and after 30 seconds without a position, the same messages and the same explanation of the permission as in AL-02 and AL-03 appear; while it searches, the button shows a progress indicator and can be cancelled. |
| AL-17 | The button is offered wherever an apiary is chosen: the apiary filter of the colony list, the calendar and the due overview, and the choice of the apiary for a new colony, an event, a task, a trip (from and to), a scan, an evaluation and a colony formation. It is not offered when fewer than two apiaries exist. |
| AL-18 | The apiary overview offers the same button in its title bar. It opens the colonies of the nearest apiary within 500 m; the messages are those of AL-16. |

### Navigation
| ID | Criterion |
|---|---|
| AL-10 | An apiary with coordinates offers "Navigate" on its colony list and in the apiary overview. It hands a standard geo link with the coordinates and the apiary's name to Android, which opens the map app the beekeeper chose or lets them choose. Without any app for geo links, a message says so. |
| AL-11 | *Removed 2026-11-05, continues as AM-04 to AM-06:* a map of all apiaries from the apiary overview; EXT-18 ([ADR 0051](../07-decisions/0051-no-map-position-from-gps-and-other-apps.md)). |
| AL-12 | *Removed 2026-11-05, continues as AM-07:* the attribution of the OpenStreetMap data; EXT-18. |
| AL-13 | *Removed 2026-11-05, continues as AM-08 and AM-09:* loading and caching map tiles; EXT-18. |

### Privacy
| ID | Criterion |
|---|---|
| AL-14 | The privacy note (AB-05) and the privacy policy say that the phone's position is taken only when the beekeeper taps for it, is kept only as the apiary's coordinates, and leaves the phone only as part of the apiary in the user's own sync folder; and that sharing a Google Maps short link makes the app ask Google where the link leads, which sees the phone's internet address and that link (AL-05). |

## Changed Criteria
- AL-04: up to 2026-11-05, while this spec was a draft and nothing was built, AL-04 placed an apiary on a map; it now pastes coordinates. This is the one ID given a new meaning; the map placement continues in AM-01 and AM-02 ([map of the apiaries](apiary-map.md)).
- AB-05: the privacy note adds the position (AL-14).

## Out of Scope
- A map in the app: placing an apiary on it, one map of all apiaries, map tiles and their cache; see [map of the apiaries](apiary-map.md)
- Resolving other links over the internet, and short links of other map apps
- Downloading map areas in advance
- Routes, distances and travel times inside the app
- Positions of single hives, and tracking the phone's position over time
- Areas or boundaries of apiaries, e.g. for flight radius or forage
