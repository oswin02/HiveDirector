# HiveDirector – Rules for Recurring UI Elements

As of: 2026-11-17. Status: binding, confirmed by the owner on 2026-11-17; written after the review of the features since 0.15. The rules marked with an LF number are criteria of [look and feel](../02-features/look-and-feel.md); the others are binding as written here and get an LF number when a screen is brought in line with them.

The same thing looks the same and sits in the same place on every screen. A new screen is built from the parts named here; a part that is missing is added to `:core:ui`, not rebuilt in a feature. Every rule names the part to use.

## Screen Frame
| Element | Rule | Part |
|---|---|---|
| Frame | Every screen uses the scaffold with the readable width (LS-01 to LS-05) and the tinted top bar (LF-02). | `ReadableScaffold`, `AppTopBar` |
| Title | The title names what the screen shows, in one or two words. No two screens have the same title: "Stock" is the material, "Honey stock" the honey. | `AppTopBar` |
| States | Loading, content and empty are three separate states. Empty says what is missing in one sentence, without an instruction in the imperative of another screen. | `LoadingIndicator`, `EmptyMessage` |
| Long pages | A page with more than three sections starts with its most used section; sections have a title in `titleMedium` and are separated by a divider. | – |

## Actions
| Element | Rule | Part |
|---|---|---|
| Add | Creating a record is the "+" in the top bar at the top right, on every list (LF-12). A list has no wide "Add …" button. | `AppTopBar` action |
| Further pages of a list | Pages that belong to a list but are opened rarely (products, customers, subcategories, vehicles) are entries of the "⋮" menu, not buttons above the list (LF-17). | `AppTopBar` menu |
| Main action | On a screen with several buttons only the main action is filled, the others are outlined (LF-15). At most two buttons stand above a list. | `Button`, `OutlinedButton` |
| Save and delete | A form ends with Save; Delete is in the edit form, never on the detail page or in a list row, and always asks first (LF-13). | `FormActions`, `ConfirmDeleteDialog` |
| Actions of a list row | A row is tapped to open or edit its record. A row carries at most one further action as a symbol; everything else is in the form of the record. No text buttons such as "Edit" or "Delete" in a row. | `ListItem` |
| Selecting several | A long press starts selecting; the top bar shows the number and the actions (LF-19, LF-21). | selection top bar |
| Scan | The floating button is used for scanning only (LF-12). | – |

## Export and Share
| Element | Rule | Part |
|---|---|---|
| Place | Export and share are a share symbol in the top bar of the screen whose content is shared. A screen with several tables has one share entry per table in the "⋮" menu of its section, not a button under every table. | `AppTopBar` action |
| Words | The action is called "Share" with the kind of file: "Share as CSV", "Share as PDF", "Share as ZIP". "Export" is not used for the button. | shared texts in `:core:ui` |
| Way | Files go through the Android share sheet from the cache, written off the main thread, with a progress indicator; the log gets a step without content. | `CacheFileSharing` |

## Lists and Navigation in Time
| Element | Rule | Part |
|---|---|---|
| Month or year | Lists by period show "‹ Previous", the period, "Next ›" in one row; "Next" is disabled in the current period. | one shared row in `:core:ui` |
| Sums | The sum of the period stands directly under the period row, the label left and the amount right. | – |
| Search and filter | Search comes first, then the filters, then the list. A filter over records that can grow (apiaries, customers, colonies) is the searchable picker. | `SearchField`, `ListFilters`, `PickerField` |
| Long lists | A list builds only its visible rows. A table inside a page shows at most 20 rows and "Show all". | `LazyColumn`, `ShowAllButton` |
| Deleted references | A record that names a deleted one shows "Deleted …" in its place, never an empty field (SA-13). | – |

## Forms
| Element | Rule | Part |
|---|---|---|
| Picking | A choice among fixed values is a dropdown. A choice among records is the searchable picker, which searches from 16 entries on (LO-12). | `DropdownField`, `PickerField` |
| Dates | Dates are picked, not typed; a date that must not be in the future offers no later day. | `DateField` |
| Numbers | Decimal fields accept `,` and `.`. An amount of money is shown with two decimals when it has cents ("6.50"), also in a field that is edited. | `FormTextField`, `formatEuroInput` |
| Repeated blocks | A form with repeated blocks (the lines of a sale) keeps a block short: related fields share a row where the width allows it, so two blocks fit on a screen. | – |
| Dialog or screen | Records of the operation are edited on a screen (LF-14); a dialog is for small lists of the settings kind with up to three fields. | – |
| Keyboard | The keyboard never covers the field or the buttons (LF-10). | – |

## Messages and Colours
| Element | Rule | Part |
|---|---|---|
| Error | The error colour means: this cannot be saved, or something is wrong and needs the beekeeper. It stands at the field it concerns. | field error |
| Warning | A warning that does not stop saving (more sold than on stock, label numbers differ) is not shown in the error colour; it uses the tertiary colour and says that saving stays possible. | one shared warning text in `:core:ui` |
| Hint | A lasting hint (the business folder is not connected) is one line with one action, in the normal text colour, at the top of the screen. It is shown on the start page of the area, not on every screen of it. | one shared hint row in `:core:ui` |
| Negative values | A value that cannot be negative in the real world (a stock) stays visible when it is negative and gets a sentence that says what it means (SA-08). | – |
| Repeating | The same message appears once on a screen. | – |

## Links Between Records
| Element | Rule | Part |
|---|---|---|
| Tappable fact | A label with a value that opens another record stands on a card with an icon and an arrow (LF-11). | link card |
| Both ways | When two pages show the same record from two sides (a batch in the honey harvest and in the sales), each opens the other. | – |
| Business parts in bees screens | A part of the business area inside a screen of the bees area is put there by `:app` and shown only while the business area is open (BU-02, BU-03). | `BusinessGated` |

## Tables and Charts
| Element | Rule | Part |
|---|---|---|
| Table | The first column is wider and holds the name; number columns hold short headers of one word. | one shared table in `:core:ui` |
| Chart | A chart is drawn in the colours of the theme, has its table next to it and a description for screen readers (EV-09). It shows at most 12 groups; with more it shows the largest and says so. | `BarChart`, `LineChart` |

## Words
- Buttons name the action and the thing: "Record filling", "Add correction". Shared words (Save, Delete, Cancel, Edit, Search, Show all) come from `:core:ui`.
- String names start with the name of their module (`sales_`, `stock_`, `evaluations_`), because the resources of all modules are merged and a name used twice silently shows the wrong text.
- Dates, amounts and quantities are written by the shared formatters, never by hand in a screen.

## Known Deviations (2026-11-17)
Found in the review; to be brought in line in an issue of their own.
- Wide "Add …" buttons in the lists of Time, Logbook, Income and expenses, Sales and Stock instead of "+" in the top bar.
- Sales: "Honey stock", "Products" and "Customers" as buttons above the list; Income and expenses: "Subcategories" and "Export".
- Export is called "Export", "Export CSV", "Share sales as CSV" and "Share as CSV", and sits in the top bar or in the list.
- Customers and products: text buttons "Sales", "Edit", "Mark inactive", "Delete" in every row.
- The hint about the business folder in the error colour on Sales and Income and expenses.
- The stock warning of a sale in the error colour; the price of a saved sale shown as "6.5".
- A line of a sale fills a whole screen.
- The evaluations: one "Share as CSV" button under every table; string names without the module prefix (`activity_`, `category_`); the chart, the table and the month row are not shared parts yet.
- The batch of the honey harvest shows the same message about the analysis twice.
