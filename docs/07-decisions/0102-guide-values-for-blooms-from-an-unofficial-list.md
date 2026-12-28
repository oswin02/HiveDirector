# 0102 – Guide Values for Blooms from an Unofficial List

Date: 2026-11-28. Status: accepted, extended by [0131](0131-guide-values-from-wasserburg-and-approximate-values.md).

## Context
The beekeeper wants to know when forage plants bloom; the threshold of 200 only marks the start of the vegetation ([growing degree sum](../02-features/growing-degree-sum.md)). Checked on 2026-11-28: no official table of the Grünland-Temperatursumme per plant was found for South Tyrol. A newspaper list ([l-iz.de](https://www.l-iz.de/melder/wortmelder/2025/03/natur-blueht-immer-mehr-auf-gruenlandtemperatur-hat-wichtige-marke-erreicht-619330)) names rounded values: daffodil and forsythia 200, birch (early bloom) 400, cherry and birch 500, apple and dandelion 700. The report of the Hessian state office on the honey bee (HLNUG) models hazel and linden with a chilling-forcing model, whose values do not fit this sum. The owner decided on 2026-11-28: show the values as guide values, marked as such.

## Decision
- The course screen lists four guide values (GD-22, GD-23) with the day the sum reached them this year or how much is to go.
- They are marked as guide values from an unofficial list that can differ in South Tyrol, with the elevation and from year to year. No bloom date is predicted. (Changed on 2026-12-01 by [ADR 0109](0109-bloom-estimate-from-earlier-years.md): the app estimates the date from earlier years.)
- The values are constants in `:core:model`, so that official values replace them in one place; the open question asks for them.

## Alternatives
- **Wait for an official source:** correct, but the beekeeper gets nothing in the meantime. Rejected by the owner.
- **Own values per plant without a source:** invented precision. Rejected.
- **Chilling-forcing models of the HLNUG:** scientific, but they need the temperatures of the autumn before and parameters for Hesse. Rejected.

## Consequences
- The values can be wrong for a place or a year; the note says so.
- Hazel, willow, robinia and linden are missing because the list has no values for them. (Hazel and willow were added on 2026-12-28 from another list, [ADR 0131](0131-guide-values-from-wasserburg-and-approximate-values.md).)
