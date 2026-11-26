"""Checks what the store texts in fastlane/metadata/android/ say (AB-09). Run: python3 -m unittest discover -s tools"""
import os
import unittest

LISTING = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "fastlane", "metadata", "android")


def full_description(locale):
    with open(os.path.join(LISTING, locale, "full_description.txt"), encoding="utf-8") as f:
        return f.read()


class StoreListingTest(unittest.TestCase):

    def test_the_store_listing_promises_no_length_of_security_updates(self):
        self.assertNotIn("fünf Jahre", full_description("de-DE"))
        self.assertNotIn("Sicherheitsupdates", full_description("de-DE"))
        self.assertNotIn("five years", full_description("en-US"))
        self.assertNotIn("security updates", full_description("en-US"))

    def test_ab_09_the_store_listing_says_the_treatments_are_not_the_official_register(self):
        self.assertIn("nicht das amtliche Register", full_description("de-DE"))
        self.assertIn("not the official record", full_description("en-US"))


if __name__ == "__main__":
    unittest.main()
