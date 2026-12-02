"""Tests for tools/web-check.py (#261). Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location(
    "web_check", os.path.join(os.path.dirname(os.path.abspath(__file__)), "web-check.py"))
web_check = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(web_check)


def tree(files):
    root = tempfile.mkdtemp()
    for path, text in files.items():
        full = os.path.join(root, path)
        os.makedirs(os.path.dirname(full), exist_ok=True)
        with open(full, "w", encoding="utf-8") as f:
            f.write(text)
    return root


class WebCheckTest(unittest.TestCase):

    def test_equal_folders_have_no_findings(self):
        web = tree({"index.html": "a", ".well-known/security.txt": "x"})
        site = tree({"index.html": "a", ".well-known/security.txt": "x"})
        self.assertEqual([], web_check.differences(web, site))

    def test_a_changed_file_is_named(self):
        web = tree({"index.html": "a"})
        site = tree({"index.html": "b"})
        self.assertEqual(["index.html differs"], web_check.differences(web, site))

    def test_a_file_on_one_side_only_is_named(self):
        web = tree({"index.html": "a", "extra.html": "x"})
        site = tree({"index.html": "a", "other.html": "y"})
        self.assertEqual(["extra.html only in web/", "other.html only in the website"],
                         web_check.differences(web, site))

    def test_files_of_one_side_on_the_list_of_exceptions_are_left_out(self):
        web = tree({"index.html": "a", "README.md": "app"})
        site = tree({"index.html": "a", "README.md": "site", "CNAME": "hivedirector.app", ".git/HEAD": "x", "privacy/index.html": "p"})
        self.assertEqual([], web_check.differences(web, site))

    def test_the_privacy_page_must_be_the_one_written_from_the_policy(self):
        site = tree({"privacy/index.html": "old"})
        self.assertEqual(["privacy/index.html differs from what tools/privacy-html.py writes"],
                         web_check.privacy_differences(site, lambda target: open(target, "w").write("new")))
        site = tree({"privacy/index.html": "new"})
        self.assertEqual([], web_check.privacy_differences(site, lambda target: open(target, "w").write("new")))

    def test_the_website_is_taken_from_the_argument_then_the_variable(self):
        self.assertEqual("/a", web_check.website_path(["/a"], {"HIVEDIRECTOR_WEBSITE": "/b"}))
        self.assertEqual("/b", web_check.website_path([], {"HIVEDIRECTOR_WEBSITE": "/b"}))
        self.assertIsNone(web_check.website_path([], {}))
