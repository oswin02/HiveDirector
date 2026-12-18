package de.oswaldpitscheider.hivedirector.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import java.time.Duration

/** Shared SDK and JVM levels for all modules. */
object ProjectConfig {
    const val COMPILE_SDK = 37

    /** Compose 1.13 needs the minor API level 37.1 to compile against. */
    const val COMPILE_SDK_MINOR = 1
    const val TARGET_SDK = 37
    const val MIN_SDK = 31
    val JAVA_VERSION = org.gradle.api.JavaVersion.VERSION_17
    val JVM_TARGET = JvmTarget.JVM_17
}

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun Project.configureKotlinJvmTarget() {
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions.jvmTarget.set(ProjectConfig.JVM_TARGET)
        // A warning is fixed or suppressed narrowly, never left (ADR 0117).
        compilerOptions.allWarningsAsErrors.set(true)
        // The test scheduler of kotlinx-coroutines-test is experimental API; only tests opt in, once here.
        if (name.contains("test", ignoreCase = true)) {
            compilerOptions.optIn.add("kotlinx.coroutines.ExperimentalCoroutinesApi")
        }
    }
}

/** JUnit 5 platform plus the shared test libraries, for every module. */
internal fun Project.configureUnitTesting() {
    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        // A hanging test must fail long before the job limit of the CI (ADR 0116).
        timeout.set(Duration.ofMinutes(20))
        // Many tests expect German number formats ("1,5"); the language of the machine must not decide (the CI is English).
        systemProperty("user.language", "de")
        systemProperty("user.country", "DE")
    }
    dependencies {
        add("testImplementation", platform(libs.findLibrary("junit-bom").get()))
        add("testImplementation", libs.findLibrary("junit-jupiter").get())
        add("testImplementation", libs.findLibrary("turbine").get())
        add("testImplementation", libs.findLibrary("kotlinx-coroutines-test").get())
        add("testRuntimeOnly", libs.findLibrary("junit-platform-launcher").get())
    }
}

/** Robolectric runs on the JUnit 4 runner, so Android modules also get the vintage engine. */
internal fun Project.configureAndroidUnitTesting() {
    configureUnitTesting()
    tasks.withType<Test>().configureEach {
        // Robolectric's SDK sandbox uses JDK internals that newer JDKs no longer export by default.
        jvmArgs(
            "--add-exports=java.base/jdk.internal.access=ALL-UNNAMED",
            "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
        )
    }
    dependencies {
        add("testImplementation", libs.findLibrary("robolectric").get())
        add("testImplementation", libs.findLibrary("androidx-test-core").get())
        add("testImplementation", libs.findLibrary("androidx-test-ext-junit").get())
        add("testRuntimeOnly", libs.findLibrary("junit-vintage-engine").get())
    }
}
