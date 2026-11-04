# 0045 – The Label Preview Is Built in the Background While Typing, Without a Button

Date: 2026-11-04. Status: accepted. Adds QR-35 and QR-36.

## Context
The label export rebuilt and redrew the whole preview on the main thread after every keystroke. Typing the range "200" of labels in advance (QR-19) built 2, then 20, then 200 labels, and the app froze between the keystrokes. All pages were drawn at once, and every label encoded its QR code again whenever it was drawn. A progress indicator alone would not help: it would freeze with the rest of the screen. Writing the PDF already ran in the background, but showed nothing and could be started twice.

## Decision
- The QR codes and the pages of the preview are prepared once on the computation dispatcher, never on the main thread. The screen draws only the pages it shows.
- While the prefix or range is typed, the preview is built once the typing pauses for half a second; a build still running is dropped when the input changes. Labels for selected hives are built at once.
- While the preview is built or the PDF is written, a progress indicator says so and sharing and saving are disabled, so the PDF always holds the labels of the preview (QR-10).

## Alternatives
- **A button "Create preview" after typing the range:** avoids the work during typing, but helps only labels in advance; labels for many selected hives (LO-13) have nothing to type and would still freeze. The preview could also differ from the typed range until the button is pressed. Rejected.
- **Only a progress indicator:** freezes together with the screen as long as the work stays on the main thread. Rejected.
- **Drawing the pages into bitmaps in the background:** moves the drawing off the main thread too, but needs memory per page and cannot be tested on the JVM; drawing only the visible pages with prepared QR codes is fast enough. Not chosen.

## Consequences
- The summary and the validation messages follow the typing at once; the pages follow after the pause.
- The screen is a lazy list, so the pages off the screen cost nothing.
