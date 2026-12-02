import importlib.util
import json
import os
import tempfile
import unittest
import zipfile

spec = importlib.util.spec_from_file_location("dex_check", os.path.join(os.path.dirname(__file__), "dex-check.py"))
dex_check = importlib.util.module_from_spec(spec)
spec.loader.exec_module(dex_check)

PACKAGE = "de.oswaldpitscheider.hivedirector.navigation"
KEPT = f"{PACKAGE}.MoreRoute -> {PACKAGE}.MoreRoute:\n    int a -> a\nother.Thing -> a:\n"


class DexCheckTest(unittest.TestCase):
    def bundle(self, obfuscation=4.0, optimisation=5.0, shrinking=4.0, mapping=KEPT, statistics=True):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        path = os.path.join(folder.name, "app.aab")
        with zipfile.ZipFile(path, "w") as bundle:
            if statistics:
                bundle.writestr(dex_check.STATISTICS, json.dumps({"stats": {
                    "noObfuscationPercentage": obfuscation,
                    "noOptimizationPercentage": optimisation,
                    "noShrinkingPercentage": shrinking,
                }}))
            if mapping is not None:
                bundle.writestr(dex_check.MAPPING, mapping)
        return path

    def test_good_bundle_has_no_problems(self):
        self.assertEqual([], dex_check.problems(self.bundle()))

    def test_values_are_the_share_not_excluded_by_rules(self):
        self.assertEqual({"obfuscation": 96.0, "optimisation": 95.0, "shrinking": 96.0},
                         dex_check.values(self.bundle()))

    def test_each_value_below_25_fails(self):
        for name in ("obfuscation", "optimisation", "shrinking"):
            found = dex_check.problems(self.bundle(**{name: 75.1}))
            self.assertEqual(1, len(found), found)
            self.assertIn(name, found[0])

    def test_exactly_25_passes(self):
        self.assertEqual([], dex_check.problems(self.bundle(obfuscation=75.0)))

    def test_bundle_without_r8_fails(self):
        self.assertTrue(dex_check.problems(self.bundle(statistics=False, mapping=None)))

    def test_renamed_screen_key_fails(self):
        found = dex_check.problems(self.bundle(mapping=KEPT + f"{PACKAGE}.SyncRoute -> a1:\n"))
        self.assertEqual(1, len(found), found)
        self.assertIn("SyncRoute", found[0])

    def test_mapping_without_screen_keys_fails(self):
        self.assertTrue(dex_check.problems(self.bundle(mapping="other.Thing -> a:\n")))


if __name__ == "__main__":
    unittest.main()
