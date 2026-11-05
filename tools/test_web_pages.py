"""Checks the pages of hivedirector.app in web/ (QR-34). Run: python3 -m unittest discover -s tools"""
import os
import re
import unittest

WEB = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "web")
PLAY = "https://play.google.com/store/apps/details?id=de.oswaldpitscheider.hivedirector"


def page(name):
    with open(os.path.join(WEB, name), encoding="utf-8") as f:
        return f.read()


class WebPagesTest(unittest.TestCase):

    def test_qr_34_the_start_page_says_what_hivedirector_is_in_german_and_english_with_the_play_link(self):
        start = page("index.html")
        self.assertIn(PLAY, start)
        self.assertIn('lang="de"', start)
        self.assertIn('lang="en"', start)
        self.assertIn("Bienenvölker", start)
        self.assertIn("bee colonies", start)

    def test_qr_34_a_label_link_without_the_app_explains_the_label_in_german_and_english_with_the_play_link(self):
        # Static hosting serves 404.html for every unknown path, also /h/<UUID>; the page tells label links apart.
        label = page("404.html")
        self.assertIn(PLAY, label)
        self.assertIn("/h/", label)
        self.assertIn("Beutenetikett", label)
        self.assertIn("hive label", label)

    def test_the_pages_load_nothing_from_other_hosts(self):
        for name in ("index.html", "404.html"):
            sources = re.findall(r'(?:src|href)="([^"]+)"', page(name))
            self.assertEqual([], [s for s in sources if s.startswith("http") and not s.startswith(PLAY)], name)


if __name__ == "__main__":
    unittest.main()
