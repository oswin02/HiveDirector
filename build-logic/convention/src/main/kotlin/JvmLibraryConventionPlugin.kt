import de.oswaldpitscheider.hivedirector.buildlogic.ProjectConfig
import de.oswaldpitscheider.hivedirector.buildlogic.configureJvmCoverage
import de.oswaldpitscheider.hivedirector.buildlogic.configureKotlinJvmTarget
import de.oswaldpitscheider.hivedirector.buildlogic.configureUnitTesting
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure

/** Pure Kotlin/JVM module: no Android dependencies, tests run on the plain JVM. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")

        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = ProjectConfig.JAVA_VERSION
            targetCompatibility = ProjectConfig.JAVA_VERSION
        }

        configureKotlinJvmTarget()
        configureUnitTesting()
        configureJvmCoverage()
    }
}
