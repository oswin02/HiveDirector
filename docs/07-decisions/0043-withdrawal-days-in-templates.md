# 0043 – A Treatment Template May Carry the Beekeeper's Own Withdrawal Days

Date: 2026-11-04. Status: accepted. Narrows RM-11.

## Context
The app never suggests or pre-fills withdrawal days (RM-11): the beekeeper takes them from the label of the product, because the app knows neither the product nor its approval in the beekeeper's country. Treatment templates (TP-02) are meant to record the same treatment on many colonies with one tap or one scan each (TP-11, TP-21). Without withdrawal days in the template, every one of these records would need an input, which defeats the purpose.

## Decision
- A treatment template has an optional field for withdrawal days. It starts empty and is filled only by the beekeeper, from the product label. The app never proposes a value, not even from earlier treatments or other templates.
- A record created from such a template gets the template's withdrawal days.
- A template without withdrawal days asks for them once per batch, with an empty field (TP-22), or opens the filled form with the field empty (TP-11).
- RM-11 says that the withdrawal days stay empty in every form unless the beekeeper entered them in a template.

## Alternatives
- **No withdrawal days in templates:** keeps RM-11 as it was, but a quick action or a scan batch for a treatment always needs an input. Rejected by the owner.
- **Take the withdrawal days of the last treatment with the same product:** a value the beekeeper did not deliberately give for this purpose, possibly from an old package or a different product with the same name. Rejected.
- **A product database with withdrawal periods:** contradicts the requirements and would make the app responsible for the values. Rejected.

## Consequences
- The responsibility for the value stays with the beekeeper, who entered it once on purpose.
- When the beekeeper changes product or package, the template's value must be changed by hand; records already made keep their value.
- The template edit explains in a short line that the value comes from the product label.
