# 0029 – Honey Colours by Default, Wallpaper Colours as an Option

Date: 2026-11-01. Status: accepted.

## Context
Since M3 the app used Android's dynamic colours (Material You), with the honey palette only as a fallback. As every supported device (minSdk 31) offers dynamic colours, the honey palette was never seen: the app took the colours of each user's wallpaper, often blue or purple, and had no look of its own. The rendered design proposals in [#71](https://github.com/oswin02/HiveDirector/issues/71) showed the app in honey colours; the owner chose them.

## Decision
The honey colour scheme, light and dark, is the default (LF-01). A switch in the settings, "Colours of the wallpaper", turns on Android's dynamic colours for those who prefer them; it is off by default and stored in the settings store, so Android's backup carries it.

## Alternatives
- **Dynamic colours only, as before:** follows Android's guidance and each user's taste, but gives the app no recognisable look and makes screenshots and the store listing differ from what users see. Rejected.
- **Honey colours only, without a switch:** simplest, but takes away a choice some users like. Rejected.

## Consequences
- The README and store screenshots show the honey colours, which users now see as well.
- The settings screen gets one more switch; the setting joins the device-local data.
- Coloured notes (LF-05, LF-07) are checked against the honey scheme; under dynamic colours they use the same colour roles.
- Added on 2026-11-01: a second choice next to it sets light, dark or like the system (LF-09), so the beekeeper can pick e.g. a light app in the bright apiary. Both choices combine: honey or wallpaper colours, each light or dark.
