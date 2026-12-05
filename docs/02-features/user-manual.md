# Feature – User Manual

As of: 2026-12-05. Status: binding for the scope, approved by the project owner on 2026-11-19. Taken up for milestone M31. The way the PDF is made is [ADR 0079](../07-decisions/0079-user-manual-as-markdown-and-pdf-per-release.md), changed by [ADR 0114](../07-decisions/0114-less-repository-growth.md).

A complete operating manual for the app, written for beekeepers, in every language the app has, opened as a PDF from inside the app and kept up to date with every change that users can notice. It explains what the app does and how to do each task, from the first start to the harvest, the queens and the sync.

## User Stories
- As a beekeeper, I open the manual from the app, also in the field without a connection, and read it in the language of my phone.
- As a beekeeper, I find every part of the app in the manual with the steps to take, in the words the app uses.
- As a beekeeper, I can trust that the manual describes the version I have installed.
- As the developer, I cannot forget the manual: a change that users notice fails a check until the manual says it, in every language.

## Acceptance Criteria

### In the App
| ID | Criterion |
|---|---|
| UM-01 | "More" has the entry "User manual". It opens the PDF of the manual in the language of the app, or in English if the app has a language for which no manual exists yet, with the PDF viewer of the phone. It works offline. |
| UM-02 | The manual is part of the app (an asset), so it matches the installed version. Its title page shows the app name, the version and the date of the version; the file is opened from a read-only copy that the app makes in its cache. A build outside the release without the PDFs says that this version has no manual yet ([ADR 0114](../07-decisions/0114-less-repository-growth.md)). |
| UM-03 | A phone without a PDF viewer shows a message that says so (not an error screen); the failed attempt reaches the error log (ER-01). |
| UM-04 | The manual and its entry are part of both views (BU-03). *Changed 2026-11-20:* "both views" instead of "whatever the gate says" (ADR 0083). |

### Content
| ID | Criterion |
|---|---|
| UM-05 | The manual has the chapters: first steps; apiaries and hives; labels and QR codes; colonies; inspections; tasks and due items; queens and breeding (with colony formation); honey harvest; business (money, stock, sales, time, logbook, evaluations); sync and backup; settings; error report; data protection and legal notes; troubleshooting. Each chapter explains what it is for, then the steps for each task, with the names of the screens, buttons and fields as the app shows them. |
| UM-06 | Every screen of the [screens list](../05-ui/screens-and-navigation.md) is named in at least one chapter, by its name in that language. The manual describes the app as it is, including the simplified and the extended view (BU-02; *changed 2026-11-20*); it does not promise what is only planned. |
| UM-07 | The manual shows the screenshots of the release in the language of the manual ([ADR 0020](../07-decisions/0020-screenshots-per-release.md)) where they help, with a caption; it does not depend on them for a step. |

### Languages and Keeping Current
| ID | Criterion |
|---|---|
| UM-08 | There is one manual per language of the app, today German and English. Every language has the same chapters in the same order with the same chapter numbers; a new language is a new folder of translated chapters, without a change in code. |
| UM-09 | The source of the manual is Markdown, one file per chapter, in `docs/manual/<language>/`. Every screen of the screens list is marked where a chapter describes it, with `<!-- screen: Colony detail -->` (the English name of the screens list). A check (`tools/manual-check.py`) fails when the app has a language without a manual or a manual folder is no language of the app, when a language lacks a chapter or has one more, when a chapter has no title or no number in its file name (`NN-name.md`), when a screen of the screens list is marked in no chapter of a language or a mark names no screen, or when a picture does not exist or is not in the language of its chapter (`<language>-...`). The CI runs it. |
| UM-10 | Every change that users can notice changes the manual in every language in the same task, like the changelog ([ADR 0014](../07-decisions/0014-release-notes-from-changelog.md)); the milestone check includes the manual. *Changed 2026-12-05:* every release builds the PDFs again from the source (`tools/manual-build.py`) under `docs/manual/pdf/`, from where the build copies them into the app, and attaches them to the GitHub release; they are not committed ([ADR 0114](../07-decisions/0114-less-repository-growth.md)). |

## Out of Scope
- A manual on a website or a help page inside the app that is not a PDF; the PDF is the manual.
- Context help from a single screen to its chapter (a later extension)
- Video tutorials ([#138](https://github.com/oswin02/HiveDirector/issues/138) is the launch video, not a tutorial)
