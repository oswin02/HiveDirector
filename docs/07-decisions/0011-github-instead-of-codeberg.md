# 0011 – GitHub Instead of Codeberg

Date: 2026-10-29. Status: accepted.

## Context
The repository, its issues and milestones were hosted on Codeberg. In July 2026 Codeberg changed its Terms of Use after a member vote: it no longer hosts projects that are mostly written by generative AI, and names Claude explicitly. HiveDirector is written mainly with Claude Code, so it falls under this rule.

## Decision
The repository moves to a private repository on GitHub. Issues, milestones and labels move with it and keep their numbers. The `gh` CLI replaces `tea`, and `tools/issue-check.py` replaces `tools/codeberg-check.py`. The working rules for issues stay the same.

## Alternatives
- **Self-hosted Forgejo:** same software as Codeberg, so `tea` and the check script would keep working, and it can run in the EU. Rejected because it needs a server to pay for, update and back up.
- **GitLab.com:** comparable to GitHub, with the `glab` CLI. No advantage for this project that would outweigh GitHub's wider tooling.
- **SourceHut:** mailing-list workflow, no issue checklists in the form the working rules use. Does not fit.
- **Private repository on Codeberg:** Codeberg is meant for free, public projects. Not a lasting option.

## Consequences
- No server to run; CI for Android is available on GitHub when it is needed.
- GitHub may use data for AI training unless the account opts out. The owner sets this in the GitHub account settings.
- Milestones have no dedicated `gh` subcommand; they are read and closed through `gh api`.
- The Codeberg repository stays as it is until the owner archives or deletes it.
