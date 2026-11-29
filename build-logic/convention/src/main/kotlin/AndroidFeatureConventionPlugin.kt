import com.android.build.api.dsl.LibraryExtension
import de.oswaldpitscheider.hivedirector.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * A module under `feature/` (ADR 0106): library, Compose and Hilt, the namespace from the module name and the libraries
 * every screen needs. Dependencies on other modules stay in the build file, where tools/module-check.py reads them.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("hivedirector.android.library")
        pluginManager.apply("hivedirector.android.compose")
        pluginManager.apply("hivedirector.hilt")

        extensions.configure<LibraryExtension> {
            namespace = "de.oswaldpitscheider.hivedirector.feature.${target.name}"
        }

        dependencies {
            add("api", libs.findLibrary("androidx-navigation3-runtime").get())
            add("implementation", libs.findLibrary("androidx-lifecycle-runtime-compose").get())
            add("implementation", libs.findLibrary("androidx-hilt-lifecycle-viewmodel-compose").get())
        }
    }
}
