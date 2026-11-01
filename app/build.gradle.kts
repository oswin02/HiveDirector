plugins {
    alias(libs.plugins.hivedirector.android.application)
    alias(libs.plugins.hivedirector.android.compose)
    alias(libs.plugins.hivedirector.hilt)
    alias(libs.plugins.roborazzi)
}

// Release signing is read from ~/.gradle/gradle.properties and never stored in the repo.
// Without these properties, release builds are left unsigned.
val keystoreFile: String? = providers.gradleProperty("HIVEDIRECTOR_KEYSTORE_FILE").orNull

android {
    namespace = "de.oswaldpitscheider.hivedirector"

    defaultConfig {
        applicationId = "de.oswaldpitscheider.hivedirector"
        // The release workflow sets both from the tag vX.Y.Z (docs/07-decisions/0013-release-apk-from-ci.md).
        versionCode = providers.gradleProperty("HIVEDIRECTOR_VERSION_CODE").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("HIVEDIRECTOR_VERSION_NAME").orNull ?: "0.1.0"
    }

    signingConfigs {
        if (keystoreFile != null) {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = providers.gradleProperty("HIVEDIRECTOR_STORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("HIVEDIRECTOR_KEY_ALIAS").get()
                keyPassword = providers.gradleProperty("HIVEDIRECTOR_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        // Installs next to a release build on the same device (docs/04-architecture/tech-stack-and-build.md#debug-build).
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.data)
    implementation(projects.core.ui)
    implementation(projects.feature.hives)
    implementation(projects.feature.inspections)
    implementation(projects.feature.reminders)
    implementation(projects.feature.settings)
    implementation(projects.feature.harvest)
    implementation(projects.feature.labels)
    implementation(projects.feature.scanner)
    implementation(projects.feature.sync)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    // SY-04: a sync whenever the app comes to the foreground.
    implementation(libs.androidx.lifecycle.process)

    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso.core)
    testImplementation(libs.roborazzi)
}

// README screenshots (docs/07-decisions/0020-screenshots-per-release.md): `test` only renders them,
// `recordScreenshots` writes them to docs/screenshots/ before every tag.
val screenshotDir = rootProject.layout.projectDirectory.dir("docs/screenshots").asFile
tasks.withType<Test>().configureEach {
    systemProperty("hivedirector.screenshotDir", screenshotDir.path)
}
tasks.register("recordScreenshots") {
    group = "verification"
    description = "Writes the README screenshots to docs/screenshots/."
    dependsOn("recordRoborazziDebug")
}
