"""Tests for tools/module-check.py. Run: python3 -m unittest discover -s tools"""
import importlib.util
import os
import tempfile
import unittest

_spec = importlib.util.spec_from_file_location(
    "module_check", os.path.join(os.path.dirname(os.path.abspath(__file__)), "module-check.py"))
module_check = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(module_check)


class ModuleCheckTest(unittest.TestCase):
    """BU-03: no beekeeping module depends on a business module."""

    def repo(self, modules):
        root = tempfile.mkdtemp()
        for module, text in modules.items():
            os.makedirs(os.path.join(root, module))
            with open(os.path.join(root, module, "build.gradle.kts"), "w", encoding="utf-8") as f:
                f.write(text)
        return root

    def test_BU_03_a_beekeeping_module_that_depends_on_a_business_module_is_listed(self):
        root = self.repo({
            "feature/hives": "dependencies { implementation(projects.feature.time) }",
            "feature/time": "dependencies { implementation(projects.core.model) }",
            "app": "dependencies { implementation(projects.feature.time) }",
        })

        self.assertEqual(["feature/hives depends on the business module feature/time"], module_check.problems(root))

    def test_BU_03_business_modules_and_the_app_may_depend_on_each_other(self):
        root = self.repo({
            "feature/logbook": "dependencies { implementation(projects.feature.time) }",
            "app": "dependencies { implementation(projects.feature.logbook) }",
        })

        self.assertEqual([], module_check.problems(root))

    def test_BU_03_the_modules_of_this_repository_are_clean(self):
        self.assertEqual([], module_check.problems())


if __name__ == "__main__":
    unittest.main()
