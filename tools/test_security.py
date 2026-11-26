"""Checks the security files (cyber resilience, ADR 0068). Run: python3 -m unittest discover -s tools"""
import datetime
import glob
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ADDRESS = "hivedirector@proton.me"


def read(*path):
    with open(os.path.join(ROOT, *path), encoding="utf-8") as f:
        return f.read()


class SecurityContactTest(unittest.TestCase):

    def test_security_txt_names_the_contact_the_policy_and_the_languages(self):
        txt = read("web", ".well-known", "security.txt")
        self.assertIn(f"Contact: mailto:{ADDRESS}", txt)
        self.assertIn("Policy: https://hivedirector.app/security/", txt)
        self.assertIn("Canonical: https://hivedirector.app/.well-known/security.txt", txt)
        self.assertIn("Preferred-Languages: de, en, it", txt)

    def test_security_txt_expires_in_the_future_but_within_a_year(self):
        # Fails when the date is not renewed at a release: the upkeep of docs/06-quality/cyber-resilience.md.
        expires = re.search(r"^Expires: (\S+)$", read("web", ".well-known", "security.txt"), re.M).group(1)
        when = datetime.datetime.fromisoformat(expires.replace("Z", "+00:00"))
        now = datetime.datetime.now(datetime.timezone.utc)
        self.assertGreater(when, now)
        self.assertLess(when, now + datetime.timedelta(days=366))

    def test_the_website_has_a_security_page_in_german_and_english(self):
        page = read("web", "security", "index.html")
        self.assertIn(ADDRESS, page)
        self.assertIn('lang="de"', page)
        self.assertIn('lang="en"', page)
        self.assertIn("Sicherheitslücke", page)
        self.assertIn("vulnerability", page)

    def test_the_security_page_loads_nothing_from_other_hosts(self):
        sources = re.findall(r'(?:src|href)="([^"]+)"', read("web", "security", "index.html"))
        self.assertEqual([], [s for s in sources if s.startswith("http")])

    def test_security_md_names_the_contact_and_the_website_page(self):
        text = read("SECURITY.md")
        self.assertIn(ADDRESS, text)
        self.assertIn("https://hivedirector.app/security/", text)


class SupplyChainTest(unittest.TestCase):

    def test_dependabot_watches_gradle_and_the_github_actions_weekly(self):
        config = read(".github", "dependabot.yml")
        for ecosystem in ("gradle", "github-actions"):
            self.assertRegex(config, rf'package-ecosystem: "{ecosystem}"')
        self.assertEqual(2, len(re.findall(r'interval: "weekly"', config)))

    def test_every_github_action_is_pinned_by_commit_sha(self):
        uses = []
        for path in glob.glob(os.path.join(ROOT, ".github", "workflows", "*.yml")):
            with open(path, encoding="utf-8") as f:
                uses += [(os.path.basename(path), line.strip()) for line in f if re.match(r"\s*(- )?uses:", line)]
        self.assertGreater(len(uses), 0)
        for name, line in uses:
            # A workflow of this repository (./.github/workflows/...) has no commit to pin.
            if re.match(r"(- )?uses: \./\.github/workflows/[\w.-]+\.yml$", line):
                continue
            self.assertRegex(line, r"uses: [\w./-]+@[0-9a-f]{40}( #.*)?$", f"{name}: {line}")

    def test_the_release_attaches_a_cyclonedx_sbom(self):
        release = read(".github", "workflows", "release.yml")
        self.assertIn("cyclonedxDirectBom", release)
        self.assertIn(".cdx.json", release)


if __name__ == "__main__":
    unittest.main()
