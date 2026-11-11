plugins {
    alias(libs.plugins.hivedirector.android.library)
    alias(libs.plugins.hivedirector.android.compose)
    alias(libs.plugins.hivedirector.hilt)
}

android {
    namespace = "de.oswaldpitscheider.hivedirector.feature.about"
}

/** AB-03: the repository's LICENSE as the raw resource `license`, so the app always shows the current text. */
abstract class LicenseResource : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val license: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val raw = outputDir.get().dir("raw").asFile.apply { deleteRecursively(); mkdirs() }
        license.get().asFile.copyTo(raw.resolve("license.txt"))
    }
}

val licenseResource = tasks.register<LicenseResource>("licenseResource") {
    license = rootProject.layout.projectDirectory.file("LICENSE")
}

androidComponents {
    onVariants { variant ->
        variant.sources.res?.addGeneratedSourceDirectory(licenseResource, LicenseResource::outputDir)
    }
}

dependencies {
    implementation(projects.core.ui)
    implementation(projects.core.data)
    implementation(libs.androidx.core)
    api(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.aboutlibraries.core)
    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
