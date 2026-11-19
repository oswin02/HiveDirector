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
        elif line.startswith(">"):
            quote = []
            while i < len(lines) and lines[i].startswith(">"):
                quote.append(lines[i][1:].strip())
                i += 1
            out.append(f'<blockquote>{_inline(" ".join(quote))}</blockquote>')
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
            items = []  # (text, [sub-items])
            ordered = line[0].isdigit()
            while i < len(lines) and re.match(r"^\s*(- |\d+\. )", lines[i]):
                entry = lines[i]
                text = re.sub(r"^\s*(- |\d+\. )", "", entry)
                if entry[0].isspace() and items:
                    items[-1][1].append(text)
                else:
                    items.append((text, []))
                i += 1
            tag = "ol" if ordered else "ul"
            def render(item):
                text, subs = item
                inner = "".join(f"<li>{_inline(sub)}</li>" for sub in subs)
                return f"<li>{_inline(text)}" + (f"<ul>{inner}</ul>" if subs else "") + "</li>"
            out.append(f"<{tag}>" + "".join(render(item) for item in items) + f"</{tag}>")
        else:
            para = []
            while i < len(lines) and lines[i].strip() and not re.match(r"^(#|\||>|- |\d+\. |!\[)", lines[i]):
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
@page { size: A4; margin: 24mm 18mm 22mm 18mm;
  @top-left { content: string(chapter); font-size: 8.5pt; color: #9a7a2a; letter-spacing: .04em; text-transform: uppercase; }
  @top-right { content: "HiveDirector"; font-size: 8.5pt; color: #9a7a2a; letter-spacing: .04em; }
  @bottom-center { content: counter(page); font-size: 9pt; color: #7a5a00; }
  @bottom-left { content: string(version); font-size: 8pt; color: #aaa; } }
@page :first { margin: 0; @top-left { content: none; } @top-right { content: none; } @bottom-center { content: none; } @bottom-left { content: none; } }
@page toc { @top-left { content: none; } }
html { font-family: "DejaVu Sans", sans-serif; }
body { font-size: 10.5pt; line-height: 1.5; color: #3b2a00; }
.cover { height: 297mm; background: #f5b02e; position: relative; page-break-after: always;
  background-image: radial-gradient(circle at 85% 12%, #fbd177 0, #fbd177 38mm, transparent 38.3mm), radial-gradient(circle at 10% 95%, #f9c458 0, #f9c458 55mm, transparent 55.3mm); }
.cover .box { position: absolute; left: 22mm; right: 22mm; top: 78mm; }
.cover img { width: 46mm; height: 46mm; border-radius: 50%; box-shadow: 0 2mm 6mm rgba(59,42,0,.3); }
.cover h1 { border: none; margin: 14mm 0 2mm; padding: 0; font-size: 44pt; line-height: 1.05; color: #3b2a00; break-before: auto; string-set: chapter ""; }
.cover .sub { font-size: 22pt; color: #5a3f00; margin: 0 0 18mm; }
.cover .meta { font-size: 12pt; color: #5a3f00; border-top: 1.2mm solid #3b2a00; padding-top: 5mm; display: inline-block; }
.contents h1 { break-before: page; string-set: chapter ""; }
.contents ul { list-style: none; padding: 0; margin-top: 10mm; }
.contents li { margin: 0; padding: 5px 0; border-bottom: 1px solid #f0e2bc; font-size: 11.5pt; }
.contents a { color: #3b2a00; text-decoration: none; }
.contents a .no { display: inline-block; width: 9mm; color: #c88a00; font-weight: bold; }
.contents a::after { content: leader('.') target-counter(attr(href), page); color: #7a5a00; }
section { break-before: page; }
h1 { font-size: 24pt; color: #3b2a00; margin: 0 0 8mm; padding: 0 0 4mm 0; border-bottom: 1.2mm solid #f5b02e; }
h1 .t { string-set: chapter content(text); }
h1 .no { display: block; font-size: 10pt; letter-spacing: .12em; text-transform: uppercase; color: #c88a00; margin-bottom: 2mm; }
h2 { font-size: 14.5pt; color: #3b2a00; margin: 9mm 0 3mm; padding-left: 3.5mm; border-left: 1.6mm solid #f5b02e; break-after: avoid; }
h3 { font-size: 11.5pt; color: #7a5a00; margin: 6mm 0 2mm; break-after: avoid; }
p { margin: 0 0 3mm; orphans: 3; widows: 3; }
ol { list-style: none; counter-reset: step; padding: 0; margin: 3mm 0 4mm; }
ol > li { counter-increment: step; position: relative; padding: 1mm 0 1.5mm 10mm; }
ol > li::before { content: counter(step); position: absolute; left: 0; top: .6mm; width: 6.4mm; height: 6.4mm; line-height: 6.4mm; text-align: center; border-radius: 50%; background: #f5b02e; color: #3b2a00; font-weight: bold; font-size: 9pt; }
ul { padding-left: 6mm; margin: 3mm 0 4mm; } ul li { margin: .8mm 0; } ol > li > ul { margin: 1.5mm 0 1mm; } ul li::marker { color: #f5b02e; }
table { border-collapse: separate; border-spacing: 0; width: 100%; margin: 4mm 0 5mm; border: 1px solid #ecd9a6; border-radius: 3mm; overflow: hidden; font-size: 9.8pt; }
th { background: #f5b02e; color: #3b2a00; text-align: left; padding: 2.2mm 3mm; }
td { padding: 2mm 3mm; vertical-align: top; border-top: 1px solid #f0e2bc; } tr:nth-child(even) td { background: #fff8e6; }
blockquote { margin: 4mm 0 5mm; padding: 3mm 4mm; background: #fff4d6; border-left: 1.6mm solid #f5b02e; border-radius: 0 2.5mm 2.5mm 0; break-inside: avoid; }
blockquote strong:first-child { color: #9a6a00; }
code { font-family: "DejaVu Sans Mono", monospace; font-size: 9pt; background: #f6efe0; padding: .2mm 1.2mm; border-radius: 1mm; }
figure { margin: 5mm 0; text-align: center; break-inside: avoid; }
figure img { max-width: 44%; max-height: 92mm; border-radius: 4mm; border: 1px solid #e3d3a4; box-shadow: 0 1.2mm 3.5mm rgba(59,42,0,.18); }
figcaption { font-size: 8.8pt; color: #8a7a52; margin-top: 2mm; font-style: italic; }
strong { color: #2a1d00; }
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
        heading = f'<h1 id="ch-{number}"><span class="no">{int(number)}</span><span class="t">{_inline(title)}</span></h1>'
        converted = converted.replace(f"<h1>{_inline(title)}</h1>", heading, 1)
        toc.append(f'<li><a href="#ch-{number}"><span class="no">{int(number)}</span>{html.escape(title)}</a></li>')
        body.append(f"<section>{converted}</section>")
    icon = os.path.join(root, "fastlane", "metadata", "android", "en-US", "images", "icon.png")
    picture = f'<img src="file://{icon}" alt="">' if os.path.isfile(icon) else ""
    stamp = f"{words['version']} {version}"
    head = (
        f'<div class="cover" style="string-set: version \'{html.escape(stamp)}\'"><div class="box">{picture}<h1>{APP_NAME}</h1>'
        f'<p class="sub">{html.escape(words["title"])}</p>'
        f'<p class="meta">{html.escape(stamp)}<br>{html.escape(words["date"])} {html.escape(date)}</p></div></div>'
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
