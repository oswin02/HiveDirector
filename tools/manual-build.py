#!/usr/bin/env python3
"""Builds the PDFs of the user manual from the Markdown chapters (docs/02-features/user-manual.md, UM-02, UM-10; ADR 0079).

One PDF per language folder in docs/manual/<language>/ with chapters `NN-name.md`, written to docs/manual/pdf/manual-<language>.pdf:
title page (app name, version, date), table of contents with page numbers, the chapters with their pictures. The version and date
are the newest released section of CHANGELOG.md (so run it after the changelog was renamed at the release), or --version/--date.
The title page words come from docs/manual/<language>/title.txt (title=, version=, date=, contents=), else English.
Only the release needs WeasyPrint (pip install -r tools/requirements-manual.txt); the Markdown is converted here, so the tests
need nothing.
Run: python3 tools/manual-build.py [--version X.Y.Z] [--date YYYY-MM-DD]
"""
import argparse
import glob
import html
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
APP_NAME = "HiveDirector"
ENGLISH = {"title": "User manual", "version": "Version", "date": "As of", "contents": "Contents"}
CHAPTER = re.compile(r"^\d\d-[a-z0-9-]+\.md$")
VERSION_HEADING = re.compile(r"^## \[(\d+\.\d+\.\d+)\]\s*[–-]\s*(\d{4}-\d{2}-\d{2})")


class ManualError(Exception):
    pass


def latest_version(changelog):
    """(version, date) of the newest released section; [Unreleased] does not count."""
    for line in changelog.splitlines():
        match = VERSION_HEADING.match(line)
        if match:
            return match.group(1), match.group(2)
    raise ManualError("CHANGELOG.md has no released version.")


def _inline(text):
    text = html.escape(text, quote=False)
    text = re.sub(r"`([^`]+)`", r"<code>\1</code>", text)
    text = re.sub(r"\*\*([^*]+)\*\*", r"<strong>\1</strong>", text)
    return re.sub(r"(?<![*\w])\*([^*]+)\*(?!\w)", r"<em>\1</em>", text)


def _cells(line):
    return [c.strip() for c in re.split(r"(?<!\\)\|", line.strip().strip("|"))]


def markdown_to_html(text, folder):
    """The small Markdown the manual uses: headings, paragraphs, lists, tables, pictures, bold, italic and code. [folder] is where pictures are relative to."""
    text = re.sub(r"<!--.*?-->", "", text, flags=re.S)
    out, lines, i = [], text.splitlines(), 0
    while i < len(lines):
        line = lines[i]
        if not line.strip():
            i += 1
        elif line.startswith("#"):
            level = len(line) - len(line.lstrip("#"))
            out.append(f"<h{level}>{_inline(line[level:].strip())}</h{level}>")
            i += 1
        elif re.match(r"^!\[[^\]]*\]\([^)]+\)\s*$", line):
            alt, target = re.match(r"^!\[([^\]]*)\]\(([^)]+)\)", line).groups()
            src = "file://" + os.path.normpath(os.path.join(folder, target)).replace(os.sep, "/")
            caption = html.escape(alt, quote=True)
            out.append(f'<figure><img src="{src}" alt="{caption}"><figcaption>{caption}</figcaption></figure>')
            i += 1
        elif line.startswith("|"):
            rows = []
            while i < len(lines) and lines[i].startswith("|"):
                rows.append(lines[i])
                i += 1
            head, body = _cells(rows[0]), [_cells(r) for r in rows[2:]]
            table = "<table><thead><tr>" + "".join(f"<th>{_inline(c)}</th>" for c in head) + "</tr></thead><tbody>"
            table += "".join("<tr>" + "".join(f"<td>{_inline(c)}</td>" for c in row) + "</tr>" for row in body)
            out.append(table + "</tbody></table>")
        elif re.match(r"^(- |\d+\. )", line):
            ordered = line[0].isdigit()
            items = []
            while i < len(lines) and re.match(r"^(- |\d+\. )", lines[i]):
                items.append(re.sub(r"^(- |\d+\. )", "", lines[i]))
                i += 1
            tag = "ol" if ordered else "ul"
            out.append(f"<{tag}>" + "".join(f"<li>{_inline(item)}</li>" for item in items) + f"</{tag}>")
        else:
            para = []
            while i < len(lines) and lines[i].strip() and not re.match(r"^(#|\||- |\d+\. |!\[)", lines[i]):
                para.append(lines[i].strip())
                i += 1
            out.append(f"<p>{_inline(' '.join(para))}</p>")
    return "".join(out)


def languages(root=ROOT):
    manual = os.path.join(root, "docs", "manual")
    if not os.path.isdir(manual):
        return []
    return sorted(d for d in os.listdir(manual) if d != "pdf" and glob.glob(os.path.join(manual, d, "*.md")))


def _words(root, language):
    words = dict(ENGLISH)
    path = os.path.join(root, "docs", "manual", language, "title.txt")
    if os.path.isfile(path):
        with open(path, encoding="utf-8") as f:
            for line in f:
                key, _, value = line.strip().partition("=")
                if key in words and value:
                    words[key] = value
    return words


STYLE = """
@page { size: A4; margin: 22mm 18mm 22mm 18mm; @bottom-center { content: counter(page); font-size: 9pt; color: #555; } }
@page :first { @bottom-center { content: none; } }
body { font-family: sans-serif; font-size: 10.5pt; line-height: 1.45; color: #222; }
h1 { font-size: 20pt; color: #7a5a00; border-bottom: 2px solid #f5b02e; padding-bottom: 4px; break-before: page; }
h2 { font-size: 14pt; color: #4a3600; } h3 { font-size: 11.5pt; }
table { border-collapse: collapse; width: 100%; margin: 8px 0; } th, td { border: 1px solid #ccc; padding: 4px 6px; text-align: left; vertical-align: top; }
th { background: #fdf0d0; } code { font-family: monospace; background: #f3f0e8; padding: 0 2px; }
figure { margin: 10px 0; text-align: center; break-inside: avoid; } figure img { max-width: 55%; max-height: 120mm; border: 1px solid #ccc; }
figcaption { font-size: 9pt; color: #555; }
.title { text-align: center; padding-top: 70mm; } .title h1 { border: none; break-before: auto; font-size: 34pt; margin-bottom: 6mm; }
.title p { font-size: 14pt; } .contents h1 { break-before: page; } .contents ul { list-style: none; padding: 0; }
.contents li { margin: 4px 0; } .contents a { color: #222; text-decoration: none; }
.contents a::after { content: leader('.') target-counter(attr(href), page); }
"""


def document_html(root, language, version, date):
    words = _words(root, language)
    folder = os.path.join(root, "docs", "manual", language)
    names = sorted(n for n in os.listdir(folder) if CHAPTER.match(n))
    toc, body = [], []
    for name in names:
        number = name[:2]
        with open(os.path.join(folder, name), encoding="utf-8") as f:
            text = f.read()
        title = text.splitlines()[0][2:].strip()
        converted = markdown_to_html(text, folder)
        converted = converted.replace(f"<h1>{_inline(title)}</h1>", f'<h1 id="ch-{number}">{_inline(title)}</h1>', 1)
        toc.append(f'<li><a href="#ch-{number}">{number}. {html.escape(title)}</a></li>')
        body.append(f"<section>{converted}</section>")
    head = (
        f'<div class="title"><h1>{APP_NAME}</h1><p>{html.escape(words["title"])}</p>'
        f'<p>{html.escape(words["version"])} {html.escape(version)}<br>{html.escape(words["date"])} {html.escape(date)}</p></div>'
    )
    contents = f'<div class="contents"><h1>{html.escape(words["contents"])}</h1><ul>{"".join(toc)}</ul></div>'
    return (
        f'<!DOCTYPE html><html lang="{language}"><head><meta charset="utf-8"><title>{APP_NAME} – {html.escape(words["title"])}</title>'
        f"<style>{STYLE}</style></head><body>{head}{contents}{''.join(body)}</body></html>"
    )


def build(root, language, version, date):
    try:
        from weasyprint import HTML
    except ImportError:
        raise ManualError("WeasyPrint is not installed: pip install -r tools/requirements-manual.txt") from None
    out = os.path.join(root, "docs", "manual", "pdf", f"manual-{language}.pdf")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    HTML(string=document_html(root, language, version, date), base_url=root).write_pdf(out, optimize_images=True)
    return out


def main(argv):
    parser = argparse.ArgumentParser(description="Builds the PDFs of the user manual.")
    parser.add_argument("--version")
    parser.add_argument("--date")
    args = parser.parse_args(argv)
    try:
        version, date = args.version, args.date
        if not (version and date):
            with open(os.path.join(ROOT, "CHANGELOG.md"), encoding="utf-8") as f:
                found = latest_version(f.read())
            version, date = version or found[0], date or found[1]
        built = languages()
        if not built:
            raise ManualError("docs/manual has no chapters yet.")
        for language in built:
            print(build(ROOT, language, version, date))
    except ManualError as error:
        print(error, file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
