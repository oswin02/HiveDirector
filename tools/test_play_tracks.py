"""The Play upload goes to the internal and the closed test track (ADR 0110).
Run: python3 -m unittest discover -s tools"""
import os
import re
import unittest

_workflows = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".github", "workflows")


class PlayTracksTest(unittest.TestCase):
    def test_both_workflows_upload_to_internal_and_alpha_in_one_step(self):
        for name in ("release.yml", "play-upload.yml"):
            with self.subTest(name):
                with open(os.path.join(_workflows, name), encoding="utf-8") as file:
                    text = file.read()
                self.assertEqual(1, text.count("uses: r0adkll/upload-google-play@"))
                self.assertEqual(["internal,alpha"], re.findall(r"^\s+tracks:\s*(.+?)\s*$", text, re.M))
                self.assertEqual([], re.findall(r"^\s+track:", text, re.M))


if __name__ == "__main__":
    unittest.main()
