#!/usr/bin/env python3
"""Check that web/ and the website repository (hivedirector.app) say the same (#261).

Read-only. Compares every file of web/ with the website, and checks that privacy/index.html of the website is what
tools/privacy-html.py writes from PRIVACY.md. Files that belong to one side only are on a short list.

The website comes from, in this order: the first argument, the variable HIVEDIRECTOR_WEBSITE, or a shallow clone of the
public repository oswin02/HiveDirector_website. A local checkout shows commits that are not pushed yet; the clone shows
what GitHub has.

Run from the repository root:  python3 tools/web-check.py [<website checkout>]
Exit code 1 if anything differs, 2 if the website cannot be read.
"""
import filecmp
import os
import shutil
import subprocess
import sys
import tempfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
REPOSITORY = "https://github.com/oswin02/HiveDirector_website.git"
# Belong to one side only: the website's own README and domain file, its git folder, and the privacy page, which is
# written from PRIVACY.md and checked on its own.
EXCEPTIONS = {"README.md", "CNAME", ".git", "privacy"}


def website_path(args, environment):
    """The checkout named by the first argument or by HIVEDIRECTOR_WEBSITE; None when neither is set."""
    return args[0] if args else environment.get("HIVEDIRECTOR_WEBSITE")


def files(root):
    found = set()
    for folder, names, filenames in os.walk(root):
        names[:] = [n for n in names if n != ".git"]
        for name in filenames:
            found.add(os.path.relpath(os.path.join(folder, name), root).replace(os.sep, "/"))
    return {f for f in found if f.split("/")[0] not in EXCEPTIONS}


def differences(web, site):
    """What differs between the two folders, as lines for the report."""
    web_files, site_files = files(web), files(site)
    found = [f"{f} only in web/" for f in sorted(web_files - site_files)]
    found += [f"{f} only in the website" for f in sorted(site_files - web_files)]
    found += [f"{f} differs" for f in sorted(web_files & site_files)
              if not filecmp.cmp(os.path.join(web, f), os.path.join(site, f), shallow=False)]
    return sorted(found)


def privacy_differences(site, write):
    """The privacy page of the website against the page [write] makes (write(target) creates the file)."""
    path = os.path.join(site, "privacy", "index.html")
    expected = tempfile.NamedTemporaryFile(suffix=".html", delete=False)
    expected.close()
    try:
        write(expected.name)
        if not os.path.exists(path):
            return ["privacy/index.html only in what tools/privacy-html.py writes"]
        if not filecmp.cmp(path, expected.name, shallow=False):
            return ["privacy/index.html differs from what tools/privacy-html.py writes"]
        return []
    finally:
        os.unlink(expected.name)


def write_privacy_page(target):
    with tempfile.TemporaryDirectory() as scratch:
        subprocess.run([sys.executable, os.path.join(ROOT, "tools", "privacy-html.py"), scratch],
                       check=True, capture_output=True)
        shutil.copyfile(os.path.join(scratch, "privacy", "index.html"), target)


def main():
    site = website_path(sys.argv[1:], os.environ)
    scratch = None
    if site is None:
        scratch = tempfile.mkdtemp()
        site = os.path.join(scratch, "website")
        clone = subprocess.run(["git", "clone", "--quiet", "--depth", "1", REPOSITORY, site], capture_output=True, text=True)
        if clone.returncode != 0:
            print("Website not readable (no path given and no clone possible): " + clone.stderr.strip())
            sys.exit(2)
    try:
        found = differences(os.path.join(ROOT, "web"), site)
        try:
            found += privacy_differences(site, write_privacy_page)
        except (subprocess.CalledProcessError, OSError) as error:
            found.append(f"privacy page not checked: {error}")
    finally:
        if scratch:
            shutil.rmtree(scratch, ignore_errors=True)
    if found:
        print("web/ and the website differ:")
        for line in found:
            print("  - " + line)
        sys.exit(1)
    print("web/ and the website are in sync.")


if __name__ == "__main__":
    main()
