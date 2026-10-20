import com.android.build.api.dsl.ApplicationExtension
import de.oswaldpitscheider.hivedirector.buildlogic.ProjectConfig
import de.oswaldpitscheider.hivedirector.buildlogic.configureAndroidUnitTesting
import de.oswaldpitscheider.hivedirector.buildlogic.configureKotlinJvmTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")

        extensions.configure<ApplicationExtension> {
            compileSdk = ProjectConfig.COMPILE_SDK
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
    }
}
