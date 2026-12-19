import com.android.build.api.dsl.ApplicationExtension
import de.oswaldpitscheider.hivedirector.buildlogic.ProjectConfig
import de.oswaldpitscheider.hivedirector.buildlogic.configureAndroidCoverage
import de.oswaldpitscheider.hivedirector.buildlogic.configureAndroidUnitTesting
import de.oswaldpitscheider.hivedirector.buildlogic.coverageOn
import de.oswaldpitscheider.hivedirector.buildlogic.configureKotlinJvmTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")

        extensions.configure<ApplicationExtension> {
            // ADR 0065: the JaCoCo agent for the debug unit tests, only with -Pcoverage.
            buildTypes.getByName("debug").enableUnitTestCoverage = coverageOn
            compileSdk {
                version = release(ProjectConfig.COMPILE_SDK) {
                    minorApiLevel = ProjectConfig.COMPILE_SDK_MINOR
                }
            }
            defaultConfig {
                minSdk = ProjectConfig.MIN_SDK
                targetSdk = ProjectConfig.TARGET_SDK
            }
            compileOptions {
                sourceCompatibility = ProjectConfig.JAVA_VERSION
                targetCompatibility = ProjectConfig.JAVA_VERSION
            }
            testOptions.unitTests.isIncludeAndroidResources = true
        }

        configureKotlinJvmTarget()
        configureAndroidUnitTesting()
        configureAndroidCoverage()
    }
}
