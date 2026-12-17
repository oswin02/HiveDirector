import de.oswaldpitscheider.hivedirector.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Hilt with KSP, including Hilt's test support for Robolectric tests. */
class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.google.devtools.ksp")
        pluginManager.apply("com.google.dagger.hilt.android")

        dependencies {
            add("implementation", libs.findLibrary("hilt-android").get())
            add("ksp", libs.findLibrary("hilt-compiler").get())
            add("testImplementation", libs.findLibrary("hilt-android-testing").get())
            add("kspTest", libs.findLibrary("hilt-compiler").get())
        }
        // Hilt's processors read the Kotlin metadata of the classes; their reader must know the Kotlin version we compile with.
        val kotlinVersion = libs.findVersion("kotlin").get().requiredVersion
        configurations.configureEach {
            resolutionStrategy.eachDependency {
                if (requested.group == "org.jetbrains.kotlin" && requested.name == "kotlin-metadata-jvm") {
                    useVersion(kotlinVersion)
                    because("Hilt's own version cannot read the metadata of a newer Kotlin")
                }
            }
        }
    }
}
