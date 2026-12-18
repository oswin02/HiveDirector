# User Manual – Writing Rules

The manual of the app, one folder per language (`de/`, `en/`), one file per chapter (`NN-name.md`, the same English file names in every language, for example `04-colonies.md`). Specification: [user manual](../02-features/user-manual.md), decision: [ADR 0079](../07-decisions/0079-user-manual-as-markdown-and-pdf-per-release.md). The PDFs in `pdf/` are made by every release with `python3 tools/manual-build.py` and are not committed ([ADR 0114](../07-decisions/0114-less-repository-growth.md)); `python3 tools/manual-check.py` keeps the languages complete.

## Rules
- Write for beekeepers, not for developers: what the screen is for, then the steps, one action per step. No module names, class names, criterion IDs or issue numbers.
- Use the words of the app: the names of screens, buttons and fields exactly as the app shows them in that language, in **bold**.
- Every screen of the [screens list](../05-ui/screens-and-navigation.md) is marked where a chapter describes it: `<!-- screen: Colony detail -->` (the English name of the screens list, in every language).
- Tips and warnings are quotes that start with a bold word: `> **Tipp:** …`, `> **Achtung:** …`.
- Pictures are the screenshots of the release in the language of the chapter: `![Caption](../../screenshots/de/phone/6-colonies.png)`.
- Describe the app as it is, with both views; do not promise what is only planned.
- A change that users notice changes the chapter in every language in the same task (CLAUDE.md).
