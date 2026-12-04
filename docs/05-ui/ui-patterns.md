# HiveDirector – Rules for Recurring UI Elements

As of: 2026-12-04. Status: binding, confirmed by the owner on 2026-11-17; written after the review of the features since 0.15. The rules marked with an LF number are criteria of [look and feel](../02-features/look-and-feel.md); the others are binding as written here and get an LF number when a screen is brought in line with them.

The same thing looks the same and sits in the same place on every screen. A new screen is built from the parts named here; a part that is missing is added to `:core:ui`, not rebuilt in a feature. Every rule names the part to use.

## Screen Frame
| Element | Rule | Part |
|---|---|---|
| Frame | Every screen uses the scaffold with the readable width (LS-01 to LS-05) and the tinted top bar (LF-02). | `ReadableScaffold`, `AppTopBar` |
| Title | The title names what the screen shows, in one or two words. No two screens have the same title: "Stock" is the material, "Honey stock" the honey. | `AppTopBar` |
| States | Loading, content and empty are three separate states. Empty says what is missing in one sentence, without an instruction in the imperative of another screen. | `LoadingIndicator`, `EmptyMessage` |
| Scanning screens | A screen that scans labels has the same top bar, the camera behind the permission request, and at the bottom of the picture either one sentence or a darkened panel with the count and the button that ends the scanning. | `ScanFrame`, `ScanView`, `ScanHint`, `ScanPanel` (all in `:feature:scanner`) |
| Long pages | A page with more than three sections starts with its most used section; sections have a title in `titleMedium` and are separated by a divider. | – |

## Actions
| Element | Rule | Part |
|---|---|---|
| Add | Creating a record is the "+" in the top bar at the top right, on every list (LF-12). A list has no wide "Add …" button. | `AddAction` |
| Further pages of a list | Pages that belong to a list but are opened rarely (products, customers, subcategories, vehicles) are entries of the "⋮" menu, not buttons above the list (LF-17). | `MoreMenu`, `MenuEntry` |
| Main action | On a screen with several buttons only the main action is filled, the others are outlined (LF-15). At most two buttons stand above a list. | `Button`, `OutlinedButton` |
| Save and delete | A form ends with Save; Delete is in the edit form, never on the detail page or in a list row, and always asks first (LF-13). | `FormActions`, `ConfirmDeleteDialog` |
| Actions of a list row | A row is tapped to open or edit its record. A row carries at most one further action as a symbol; everything else is in the form of the record. No text buttons such as "Edit" or "Delete" in a row (LF-23). | `ListItem` |
| Selecting several | A long press starts selecting; the top bar shows the number and the actions (LF-19, LF-21). | selection top bar |
| Scan | The floating button is used for scanning only (LF-12). | – |

## Export and Share
| Element | Rule | Part |
|---|---|---|
| Place | Export and share are a share symbol in the top bar of the screen whose content is shared. A screen with several tables has one share entry per table in the "⋮" menu of its section, not a button under every table (LF-22). | `ShareAction`, `ShareMenu` |
| Words | The action is called "Share" with the kind of file: "Share as CSV", "Share as PDF", "Share as ZIP". "Export" is not used for the button (LF-22). | `ShareAction`, `ShareMenu`, `ShareFormat` |
| Way | Files go through the Android share sheet from the cache, written off the main thread, with a progress indicator; the log gets a step without content. | `CacheFileSharing` |

## Lists and Navigation in Time
| Element | Rule | Part |
|---|---|---|
| Month or year | Lists by period show "‹ Previous", the period, "Next ›" in one row; "Next" is disabled in the current period (LF-26); only the calendar looks ahead and never disables it (CA-08). In the month of the calendar a swipe sideways does the same as these two (CA-19). | `PeriodRow`, `Modifier.horizontalSwipe` |
| Month grid | The calendar shows the weeks of a month, Monday first, with today marked, the selected day highlighted and up to three dots in the colour of the kinds of entries (CA-08). | `MonthGrid`, `colour` |
| Sums | The sum of the period stands directly under the period row, the label left and the amount right (LF-26). | – |
| Search and filter | Search comes first, then the filters, then the list. A filter over records that can grow (apiaries, customers, colonies) is the searchable picker. | `SearchField`, `ListFilters`, `PickerField` |
| Long lists | A list builds only its visible rows. A table inside a page shows at most 20 rows and "Show all". | `LazyColumn`, `ShowAllButton` |
| Deleted references | A record that names a deleted one shows "Deleted …" in its place, never an empty field (SA-13). | – |

## Forms
| Element | Rule | Part |
|---|---|---|
| Picking | A choice among fixed values is a dropdown. A choice among records is the searchable picker, which searches from 16 entries on (LO-12). | `DropdownField`, `PickerField` |
| Scores | A score with a described scale (the breeding traits, BT-02, and the breeding assessment, BT-06) is not a dropdown: its scale shows each score with its description on the right, with a point for the half step between two scores; one tap picks. The 1 to 5 scale of the inspection without descriptions keeps its chips. | `ScoreField` |
| Dates | Dates are picked, not typed; a date that must not be in the future offers no later day. | `DateField` |
| Times | A time of day is picked from a clock, never typed; an optional time can be emptied again. | `TimeField` |
| Numbers | Decimal fields accept `,` and `.`. An amount of money is shown with two decimals when it has cents ("6.50"), also in a field that is edited. | `FormTextField`, `formatEuroInput` |
| Counts given and taken | A number that is given (+) or taken (−) is changed with "−" and "+" only and shown with its sign ("+2", "−1"); the rows of a group stand together in the order of the form (CB-02). | `SignedCountRow` |
| Repeated blocks | A form with repeated blocks (the lines of a sale) keeps a block short: related fields share a row where the width allows it, so two blocks fit on a screen. | – |
| Dialog or screen | Records of the operation are edited on a screen (LF-14); a dialog is for small lists of the settings kind with up to three fields. | – |
| Keyboard | The keyboard never covers the field or the buttons (LF-10). | – |

## Messages and Colours
| Element | Rule | Part |
|---|---|---|
| Error | The error colour means: this cannot be saved, or something is wrong and needs the beekeeper. It stands at the field it concerns. | field error |
| Warning | A warning that does not stop saving (more sold than on stock, label numbers differ) is not shown in the error colour; it uses the tertiary colour and says that saving stays possible (LF-24). A page that shows such a warning, where nothing is saved, leaves that sentence out (RS-10). | `WarningText` |
| Hint | A lasting hint (the business folder is not connected) is one line with one action, in the normal text colour, at the top of the screen. It is shown on the start page of the area, not on every screen of it (LF-25). | `HintRow` |
| Negative values | A value that cannot be negative in the real world (a stock) stays visible when it is negative and gets a sentence that says what it means (SA-08). | – |
| Repeating | The same message appears once on a screen. | – |

## Links Between Records
| Element | Rule | Part |
|---|---|---|
| Tappable fact | A label with a value that opens another record stands on a card with an icon and an arrow (LF-11). | link card |
| Both ways | When two pages show the same record from two sides (a batch in the honey harvest and in the sales), each opens the other. | – |
| Phone numbers | A tap on the phone number of a person opens the dialer filled in; the app never calls by itself. Without an app for it, a short message says so. | `Dialer` |
| Business parts in bees screens | A part of the business area inside a screen of the bees area is put there by `:app` and shown only while the business area is open (BU-02, BU-03). | `BusinessGated` |

## Tables and Charts
| Element | Rule | Part |
|---|---|---|
| Table | The first column is wider and holds the name; number columns hold short headers of one word. | `DataTable` |
| Chart | A chart is drawn in the colours of the theme, has its table next to it and a description for screen readers (EV-09). It shows at most 12 groups; with more it shows the largest and says so. | `BarChart`, `LineChart` |

## Words
- Buttons name the action and the thing: "Record filling", "Add correction". Shared words (Save, Delete, Cancel, Edit, Search, Show all) come from `:core:ui`.
- String names start with the name of their module (`sales_`, `stock_`, `evaluations_`, `app_`; the modules under `core/` share `core_`), because the resources of all modules are merged and a name used twice silently shows the wrong text; `python3 tools/string-check.py` lists a name used by two modules and a name without the prefix of its module, and runs with the tool tests of the CI.
- Dates, amounts and quantities are written by the shared formatters, never by hand in a screen.

## Known Deviations (2026-11-18)
The deviations found in the review of 2026-11-17 are brought in line ([#194](https://github.com/oswin02/HiveDirector/issues/194)). Still open:
- String names of the sales module without the module prefix (`batch_`, `correction_`, `csv_`, `customer_`, `customers_`, `honey_`, `products_`, `sale_`); they are used by no other module, which `tools/string-check.py` checks. The check accepts exactly these prefixes for that module and no other deviation.
