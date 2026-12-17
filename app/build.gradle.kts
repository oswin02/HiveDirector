plugins {
    alias(libs.plugins.hivedirector.android.application)
    alias(libs.plugins.hivedirector.android.compose)
    alias(libs.plugins.hivedirector.hilt)
    alias(libs.plugins.roborazzi)
    // ADR 0027: writes the third-party library list into R.raw.aboutlibraries.
    alias(libs.plugins.aboutlibraries.android)
    // ADR 0068: the SBOM attached to every release.
    alias(libs.plugins.cyclonedx)
}

// ADR 0068: the SBOM of the release build: what the release app is made of, without the test tools. Its path is
// build/reports/cyclonedx-direct/bom.json; the release workflow attaches it to the GitHub release.
tasks.named<org.cyclonedx.gradle.CyclonedxDirectTask>("cyclonedxDirectBom") {
    includeConfigs.set(listOf("releaseRuntimeClasspath"))
    projectType.set(org.cyclonedx.model.Component.Type.APPLICATION)
    componentName.set("HiveDirector")
    componentVersion.set(providers.gradleProperty("HIVEDIRECTOR_VERSION_NAME").orElse("unspecified"))
}

// Release signing is read from ~/.gradle/gradle.properties and never stored in the repo.
// Without these properties, release builds are left unsigned.
val keystoreFile: String? = providers.gradleProperty("HIVEDIRECTOR_KEYSTORE_FILE").orNull
// ADR 0111: signs a release build with the debug key, to try the shrunk app on a test device.
val signWithDebugKey = providers.gradleProperty("HIVEDIRECTOR_SIGN_WITH_DEBUG_KEY").orNull.toBoolean()

android {
    namespace = "de.oswaldpitscheider.hivedirector"

    defaultConfig {
        applicationId = "de.oswaldpitscheider.hivedirector"
        // The release workflow sets both from the tag vX.Y.Z (docs/07-decisions/0013-release-apk-from-ci.md).
        versionCode = providers.gradleProperty("HIVEDIRECTOR_VERSION_CODE").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("HIVEDIRECTOR_VERSION_NAME").orNull ?: "0.1.0"
    }

    // UM-02: the PDFs of the user manual, built before every release (ADR 0079), are the assets `manual-<language>.pdf`.
    sourceSets {
        getByName("main") {
            assets.srcDir(rootProject.layout.projectDirectory.dir("docs/manual/pdf"))
        }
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
            // ADR 0111: Google Play asks for shrinking, optimisation and obfuscation.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName(if (signWithDebugKey) "debug" else "release")
            // Native debug symbols go into the App Bundle so Google Play can read crashes in native code (ADR 0088).
            ndk.debugSymbolLevel = "SYMBOL_TABLE"
        }
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.data)
    implementation(projects.core.ui)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(projects.feature.hives)
    implementation(projects.feature.queens)
    implementation(projects.feature.formation)
    implementation(projects.feature.rearing)
    implementation(projects.feature.inspections)
    implementation(projects.feature.reminders)
    implementation(projects.feature.calendar)
    implementation(projects.feature.settings)
    implementation(projects.feature.harvest)
    implementation(projects.feature.labels)
    implementation(projects.feature.scanner)
    implementation(projects.feature.templates)
    implementation(projects.feature.register)
    implementation(projects.feature.time)
    implementation(projects.feature.logbook)
    implementation(projects.feature.stock)
    implementation(projects.feature.money)
    implementation(projects.feature.sales)
    implementation(projects.feature.evaluations)
    implementation(projects.feature.sync)
    implementation(projects.feature.about)
    implementation(projects.feature.weather)
    implementation(projects.feature.map)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    // SY-04: a sync whenever the app comes to the foreground.
    implementation(libs.androidx.lifecycle.process)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso.core)
    testImplementation(libs.roborazzi)
    // The screenshot tour backdates the stays of its hives in the database (the repositories always start a stay today).
    testImplementation(libs.androidx.room.runtime)
}

// Screenshots (docs/07-decisions/0020-screenshots-per-release.md): `test` only renders them,
// `recordScreenshots` writes them to docs/screenshots/<language>/<device>/ (docs/07-decisions/0124-screenshot-folders.md).
val screenshotDir = rootProject.layout.projectDirectory.dir("docs/screenshots").asFile
// The store listing shows a selection of them, in this order (docs/07-decisions/0028-play-upload-by-hand.md).
val storeScreenshots = listOf(
    "6-colonies", "7-colony-detail", "8-inspection-edit", "9-due",
    "5-hive-detail", "12-labels-in-advance", "11-harvest-batch", "13-sync",
)
tasks.withType<Test>().configureEach {
    systemProperty("hivedirector.screenshotDir", screenshotDir.path)
    // LS-06: the tablet tours render only this selection.
    systemProperty("hivedirector.storeScreenshots", storeScreenshots.joinToString(","))
}
val storeLocales = mapOf("de" to "de-DE", "en" to "en-US")
val storeImageDir = rootProject.layout.projectDirectory.dir("fastlane/metadata/android").asFile
val copyStoreScreenshots = tasks.register("storeScreenshots") {
    group = "verification"
    description = "Copies the store selection of docs/screenshots/ to fastlane/metadata/android/<locale>/images/ for phones and tablets."
    mustRunAfter("recordRoborazziDebug")
    // Local copies, because the configuration cache cannot keep references to the build script.
    val names = storeScreenshots
    val locales = storeLocales
    val source = screenshotDir
    val images = storeImageDir
    doLast {
        // LS-06: the tablets get the same selection, rendered with the navigation rail.
        val devices = mapOf("phoneScreenshots" to "phone", "sevenInchScreenshots" to "tablet7", "tenInchScreenshots" to "tablet10")
        for ((language, locale) in locales) {
            for ((folder, device) in devices) {
                val target = images.resolve("$locale/images/$folder")
                target.deleteRecursively()
                target.mkdirs()
                names.forEachIndexed { index, name ->
                    source.resolve("$language/$device/$name.png").copyTo(target.resolve("${index + 1}.png"))
                }
            }
        }
    }
}
tasks.register("recordScreenshots") {
    group = "verification"
    description = "Writes the screenshots to docs/screenshots/ and the store selection to fastlane/."
    dependsOn("recordRoborazziDebug", copyStoreScreenshots)
}
