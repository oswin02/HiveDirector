# 0108 – A Swipe Changes the Month of the Calendar

Date: 2026-12-01. Status: accepted.

## Context
The month of the calendar changed only with "‹ Previous" and "Next ›" (CA-08). The owner asked on 2026-12-01 to change it by swiping, as calendars commonly do.

## Decision
In the month view a swipe sideways calls the same two actions as the buttons, once the finger is lifted after a minimum distance (CA-19). It works on the whole view below the top bar. The month changes without an animation. The gesture is a modifier in `:core:ui`.

## Alternatives
- **A pager over the months, as between colonies (ADR 0099):** the next month slides in with the finger, but the calendar would have to build the neighbouring months too, and the grid of four to six weeks and the list below it change their height while sliding. Rejected for now; can follow if the sudden change confuses.
- **Swipe on the grid only:** leaves the list free for later gestures on its rows, but a swipe over the entries of a day would do nothing. Rejected.

## Consequences
- The buttons stay, so nothing depends on finding the gesture.
- No change to the data, the database or the sync format.
- A gesture sideways on a row of the month view would take the swipe from the month.
