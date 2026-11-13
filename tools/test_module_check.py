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

    def repo(self, modules, sources=None):
        root = tempfile.mkdtemp()
        for module, text in modules.items():
            os.makedirs(os.path.join(root, module))
            with open(os.path.join(root, module, "build.gradle.kts"), "w", encoding="utf-8") as f:
                f.write(text)
        for path, text in (sources or {}).items():
            full = os.path.join(root, path)
            os.makedirs(os.path.dirname(full), exist_ok=True)
            with open(full, "w", encoding="utf-8") as f:
                f.write(text)
        return root

    def test_BU_03_a_beekeeping_module_that_depends_on_a_business_module_is_listed(self):
        root = self.repo({
            "feature/hives": "dependencies { implementation(projects.feature.time) }",
            "feature/time": "dependencies { implementation(projects.core.model) }",
            "app": "dependencies { implementation(projects.feature.time) }",
        })

        self.assertEqual(["feature/hives depends on the business module feature/time"], module_check.problems(root))

    def test_BU_03_the_app_may_depend_on_business_modules(self):
        root = self.repo({
            "feature/logbook": "dependencies { implementation(projects.core.model) }",
            "app": "dependencies { implementation(projects.feature.logbook) }",
        })

        self.assertEqual([], module_check.problems(root))

    def test_AR_01_feature_modules_never_depend_on_each_other(self):
        root = self.repo({
            "feature/logbook": "dependencies { implementation(projects.feature.time) }",
            "feature/time": "dependencies { implementation(projects.core.model) }",
        })

        self.assertEqual(["feature/logbook depends on feature/time"], module_check.problems(root))

    def test_AR_02_core_model_depends_on_no_module_and_no_android_library(self):
        root = self.repo(
            {"core/model": "dependencies { implementation(projects.core.ui); implementation(libs.androidx.core) }"},
            {"core/model/src/main/kotlin/A.kt": "import android.content.Context\nimport androidx.core.content.FileProvider\nimport java.util.UUID\n"},
        )

        self.assertEqual(
            [
                "core/model depends on projects.core.ui",
                "core/model depends on the Android library libs.androidx.core",
                "core/model/src/main/kotlin/A.kt imports android.content.Context",
                "core/model/src/main/kotlin/A.kt imports androidx.core.content.FileProvider",
            ],
            module_check.problems(root),
        )

    def test_AR_03_core_ui_and_core_testing_depend_on_core_model_only(self):
        root = self.repo(
            {
                "core/ui": "dependencies { implementation(projects.core.model); implementation(projects.core.data) }",
                "core/testing": "dependencies { implementation(projects.core.model); implementation(projects.core.ui) }",
            },
            {"core/ui/src/main/kotlin/B.kt": "import de.oswaldpitscheider.hivedirector.core.data.di.X\n"},
        )

        self.assertEqual(
            [
                "core/testing depends on projects.core.ui",
                "core/ui depends on projects.core.data",
                "core/ui/src/main/kotlin/B.kt imports de.oswaldpitscheider.hivedirector.core.data.di.X",
            ],
            module_check.problems(root),
        )

    def test_AR_04_other_modules_use_core_testing_only_for_tests(self):
        root = self.repo({
            "feature/hives": "dependencies { implementation(projects.core.testing); testImplementation(projects.core.testing) }",
            "feature/harvest": "dependencies { testImplementation(projects.core.testing) }",
        })

        self.assertEqual(["feature/hives uses projects.core.testing outside of the tests"], module_check.problems(root))

    def test_AR_05_features_use_core_data_only_for_hilt_wiring(self):
        root = self.repo(
            {"feature/hives": "dependencies { implementation(projects.core.data) }", "app": "dependencies { implementation(projects.core.data) }"},
            {
                "feature/hives/src/main/kotlin/A.kt": "import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher\n",
                "feature/hives/src/main/kotlin/B.kt": "import de.oswaldpitscheider.hivedirector.core.data.sync.SyncRunner\n",
                "feature/hives/src/test/kotlin/C.kt": "import de.oswaldpitscheider.hivedirector.core.data.sync.SyncRunner\n",
                "app/src/main/kotlin/D.kt": "import de.oswaldpitscheider.hivedirector.core.data.sync.SyncRunner\n",
            },
        )

        self.assertEqual(
            ["feature/hives/src/main/kotlin/B.kt imports de.oswaldpitscheider.hivedirector.core.data.sync.SyncRunner"],
            module_check.problems(root),
        )

    def test_AR_00_the_modules_of_this_repository_are_clean(self):
        self.assertEqual([], module_check.problems())


if __name__ == "__main__":
    unittest.main()
