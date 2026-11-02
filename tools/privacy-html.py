#!/usr/bin/env python3
"""Writes PRIVACY.md as the page privacy/index.html of the website hivedirector.app (issue #70).

Usage: python3 tools/privacy-html.py <website checkout>
"""
import pathlib
import sys

import markdown

ROOT = pathlib.Path(__file__).resolve().parent.parent
PAGE = """<!DOCTYPE html>
<html lang="de">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>HiveDirector – Datenschutzerklärung / Privacy Policy</title>
<style>
  body {{ font-family: system-ui, sans-serif; line-height: 1.55; max-width: 46rem; margin: 0 auto; padding: 1.5rem 1rem 3rem; color: #2b2116; background: #fffaf2; }}
  h1 {{ font-size: 1.6rem; }} h2 {{ margin-top: 2.5rem; border-bottom: 2px solid #f2c46d; }} h3 {{ margin-top: 1.6rem; }}
  a {{ color: #7a4f00; }} code {{ background: #f5ead6; padding: 0 .25em; border-radius: 3px; }}
  @media (prefers-color-scheme: dark) {{ body {{ color: #f3e9d8; background: #1d1810; }} a {{ color: #f2c46d; }} code {{ background: #3a2f1f; }} }}
</style>
</head>
<body>
{body}
</body>
</html>
"""


def main() -> None:
    site = pathlib.Path(sys.argv[1])
    text = (ROOT / "PRIVACY.md").read_text(encoding="utf-8")
    body = markdown.markdown(text, extensions=["toc"])
    target = site / "privacy" / "index.html"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(PAGE.format(body=body), encoding="utf-8")
    print(f"wrote {target}")


if __name__ == "__main__":
    main()
