# 0036 – The Business Area Is Premium

Date: 2026-11-02. Status: replaced by [0083](0083-simplified-and-extended-view.md); it was accepted for the boundary, with billing open.

## Context
The owner proposed a premium subscription. The app will grow from beekeeping into running an operation: vehicle logbook, working hours, staff, stock, honey sales, income, expenses, invoices and evaluations ([backlog](../08-delivery/backlog.md)). A boundary decides what every beekeeper gets and what is paid.

## Decision
Everything about the bees stays free for every beekeeper, of any size: hives, colonies, inspections, treatments, harvest, tasks, labels, sync, rounds, actions for many colonies, migration and people (M12, M13). The **business area** is the premium subscription: EXT-01 working hours, EXT-02 vehicle logbook, EXT-11 income, expenses and invoices, EXT-12 material and stock, EXT-13 honey stock and sales, EXT-14 evaluations. These live in their own feature modules under the "Business" tab, so the subscription unlocks them as a whole.

## Alternatives
- **Premium from a number of colonies:** simple to explain, but punishes growth and makes the core of the app paid for the operations that need it most. Rejected.
- **Professional tools also premium (rounds, actions for many colonies, migration):** more paid value, but these belong to the beekeeping and make the free app weaker for large operations. Rejected.
- **No boundary yet:** keeps options open, but every design decision about modules and folders would stay open too. Rejected.

## Consequences
- Business modules never become a dependency of beekeeping modules.
- Billing (Google Play Billing, how the subscription reaches the management's devices) is decided before the first business module.
