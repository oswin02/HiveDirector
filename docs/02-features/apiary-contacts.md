# Feature – Contacts of the Apiaries

As of: 2026-11-15. Status: **draft**, waits for the owner's confirmation. Taken up from the backlog (EXT-21) for milestone M29 on 2026-11-15. Wish of the owner: keep the name and the phone number of the people who let him use their land, reach them from the apiary, and see which apiaries belong to whom. Decisions of the owner on 2026-11-15: **one contact per apiary**, a contact can have several apiaries; own milestone. The feature is free, not part of the business area ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)): everybody who works at an apiary needs the number.

## User Stories
- As a beekeeper, I keep the name and phone number of the owner of the land under an apiary, so I can call before I go there.
- As a beekeeper, I give several apiaries to the same owner and see all of them on the owner's page.
- As a beekeeper, I take a name and number from my phone's contacts instead of typing them.
- As a beekeeper, I open an apiary and call its owner with one tap.

## Acceptance Criteria

### Contact
| ID | Criterion |
|---|---|
| AC-01 | A contact has a name and a phone number, both required, and notes, optional. The name is 1–60 characters after trimming, the number holds at least 3 digits and only digits, spaces and `+ - ( ) /`, at most 30 characters. Notes are trimmed, an empty text is stored as `null`. A contact cannot be saved without name or number. |
| AC-02 | Contacts are listed by name, ignoring case, with the phone number and the number of apiaries. The list can be searched by name, number and notes. |
| AC-03 | A contact page shows name, number, notes and the apiaries of the contact, and lets the beekeeper edit and delete the contact. |
| AC-04 | Saving a contact whose number has the same digits as another contact's (ignoring spaces and signs) shows a warning that names that contact; saving stays possible. |

### Apiary and Contact
| ID | Criterion |
|---|---|
| AC-05 | An apiary has at most one contact. In the apiary's edit the beekeeper chooses an existing contact, creates a new one in the same step, or removes the link. Nothing is saved before "Save". |
| AC-06 | A contact can belong to any number of apiaries. Giving a contact a second apiary does not change the first. |
| AC-07 | The apiary detail shows the contact's name and number. Tapping the number opens the phone's dialer with the number filled in; the app does not place the call and asks for no permission. A second action copies the number. |
| AC-08 | The apiary list can be filtered by contact. The contact shows next to the apiary name only on the detail, not on every card of the list. |

### Taking Over from the Phone's Contacts
| ID | Criterion |
|---|---|
| AC-09 | When creating a contact, "From phone contacts" opens the system's contact picker. The chosen entry's name and phone number fill the form; the beekeeper checks them and saves. The app asks for no permission to read contacts and sees only the chosen entry. Without a contact app the action is hidden. |

### Deleting
| ID | Criterion |
|---|---|
| AC-10 | Deleting a contact that belongs to apiaries asks first and says how many apiaries lose their contact. After it, those apiaries show no contact. A contact without apiaries is deleted after the usual confirmation. Deleting never deletes an apiary. |
| AC-11 | Deleting an apiary does not delete its contact. |

### Data, Sync and Privacy
| ID | Criterion |
|---|---|
| AC-12 | Contacts are records of the beekeeping file ([sync](sync.md)) with the usual fields (`version`, `updatedAt`, `deleted`) and sync like the other records. Two devices that change the same contact merge by the rules of the sync. An apiary whose contact was deleted on another device shows no contact. |
| AC-13 | The new table is added by a Room migration; a test migrates from the old schema version, and existing apiaries have no contact. |
| AC-14 | Name, number and notes of a contact never appear in the error log or in a step of the error trail; the table is in `RecordChangeTrail.TABLES` and the changes show without content ([error report](error-report.md)). |
| AC-15 | The privacy note says that names and phone numbers of third persons, if entered, are stored on the device and in the user's own sync folder and nowhere else, and that the beekeeper is responsible for having the right to keep them. |
| AC-16 | Every device that connects the beekeeping file sees all contacts. The folders of persons ([business area](business-area.md)) hold only hours and trips and are not affected. |

### Navigation
| ID | Criterion |
|---|---|
| AC-17 | The contacts are reached from the apiary list (menu "Contacts") and from the apiary's edit; the bottom bar gets no new entry. |

## Out of Scope
- More fields such as e-mail, address or lease terms (open question)
- Several contacts per apiary (decided against, 2026-11-15)
- Calling, messaging or reading the phone's contacts beyond the single chosen entry
- Contacts for other purposes (buyers, breeders): the business area may reuse the record later

## Open Points
See [open questions – EXT-21](../08-delivery/open-questions.md#ext-21-contacts-of-the-apiaries).
