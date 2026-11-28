# 0105 – Weather Stations on a Map in the Station Choice

Date: 2026-11-28. Status: accepted. Builds on [ADR 0104](0104-map-with-openstreetmap-tiles-used-lightly.md).

## Context
The station choice (GD-07) lists names and distances. Which station suits an apiary, in the same valley or on the other side of a ridge, is easier to see on a map. The owner proposed this on 2026-11-28.

## Decision
The station choice offers its own map with all stations, the apiaries shown for orientation, and a card to choose or remove a station (AM-13 to AM-17). It fetches no weather data of its own.

## Alternatives
- **A layer "Weather stations" on the map of all apiaries:** one map for everything, but crowded, and choosing a station would sit where nobody looks for it. Rejected.
- **Only the list as before:** no new work, but the position of a station stays hard to judge. Rejected.

## Consequences
- The map module needs the stations and the choice, which it reaches through the interfaces of `:core:model`, without depending on `:feature:weather`.
- No new host and no new data leave the phone.
