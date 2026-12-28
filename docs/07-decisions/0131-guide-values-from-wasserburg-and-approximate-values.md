# 0131 – Guide Values from Wasserburg, and a Derived One for Alpenrose

Date: 2026-12-28. Status: accepted. Extends [0102](0102-guide-values-for-blooms-from-an-unofficial-list.md).

## Context
The beekeeper wants the early forage plants among the guide values for blooms ([growing degree sum](../02-features/growing-degree-sum.md)): hazel, goat willow ("Palmkätzchen"), winter heath ("Erika", Erica carnea), liverleaf ("Märzenblümchen", Hepatica nobilis) and coltsfoot, and also ivy and Alpenrose. The newspaper list of ADR 0102 has none of them. Checked on 2026-12-28:

- The beekeepers' association of [Wasserburg am Inn](https://www.imker-wasserburg.de/gruenlandtemperatursumme/) (read in the [archived copy of 2026-08-08](https://web.archive.org/web/20260808093945/https://www.imker-wasserburg.de/gruenlandtemperatursumme/)) publishes values from its own observations, without guarantee: liverleaf 50, hazel 65, coltsfoot 75, goat willow 120, winter heath 200. The page does not state the weights of January and February.
- Other sources differ: [BeeSaver](https://www.beesaver.at/bienenkunde/gruenlandtemperatursumme-bluehbeginn-trachtpflanzen/), from German and Swiss observations with the weights of the app, gives hazel about 53 and goat willow 176; [Zülow](https://www.imkereibedarf-zuelow.de/Service/Gruenlandtemperatur/) gives hazel 65 to 120 and willows 175 to 260.
- No published value was found for Alpenrose and ivy.

## Decision
- The five values of Wasserburg are guide values. The four values of ADR 0102 stay; their deviation from Wasserburg is an [open question](../08-delivery/open-questions.md#ext-05-growing-degree-sum).
- Alpenrose is one entry for Rhododendron ferrugineum and R. hirsutum, at 350, **approximate** (plausible 200 to 650). Derivation: at about 2000 m the bloom starts around the middle of June (stated for [Kühtai](https://www.kuehtai.info/alpenrose-bloom) in Tyrol; read only as a search result, the page could not be opened); the rule of the app (GD-01) on the daily means of 2011 to 2025 for the Dolomites ([Open-Meteo archive](https://archive-api.open-meteo.com/v1/archive), scaled to the elevation) gives on average 339 at 1900 m and 259 at 2100 m on 10 June, 448 and 356 on 20 June. The value rests on R. ferrugineum; no reliable difference to R. hirsutum was found.
- A derived value is marked in words as an approximate value (GD-29).
- Alpenrose appears only in the list of the course screen and only for stations at 1500 m or higher (GD-30): in the valley the sum passes 350 in March and says nothing about Alpenrose.
- The elevations of the stations are constants in `:core:model`, taken on 2026-12-28 from the Open Data Hub ("Weather info in real-time", `https://tourism.api.opendatahub.com/v1/Weather/Realtime`, fields `code` and `altitude`, 97 stations). The Hub's [catalogue](https://tourism.api.opendatahub.com/v1/MetaData) names CC0 as the licence of this dataset. The app sends no new request, so GD-19 and the privacy policy stay as they are.
- Ivy is left out: it flowers in September and October, when the sum on the same day lies almost 1000 apart between Bolzano and Bruneck, so one value would be wrong by weeks.

## Alternatives
- **Fetch the elevations from the second interface of the Hub:** always current, but a new request to another address, with changes to GD-19, the privacy policy and the Play Console answers, for numbers that hardly change. Rejected.
- **Alpenrose for every station with a note about the elevation:** shows a March date in the valley. Rejected by the owner.
- **Values of BeeSaver:** more observations, but no coltsfoot, liverleaf or winter heath; one source for the five plants is easier to follow. Rejected.

## Consequences
- A new or renamed station has no elevation until the list in the app is updated; it does not show Alpenrose until then.
- Forsythia and winter heath share the value 200, so the card names both (GD-17).
- Hazel in bloom before 1 January cannot be shown, because the sum starts on that day.
