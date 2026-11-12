plugins {
    alias(libs.plugins.hivedirector.android.library)
    alias(libs.plugins.hivedirector.android.compose)
    alias(libs.plugins.hivedirector.hilt)
}

android {
    namespace = "de.oswaldpitscheider.hivedirector.feature.register"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.ui)
    // Only for the Hilt bindings of the repositories; code uses the interfaces from :core:model.
    implementation(projects.core.data)
    api(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    // The file picker for receipts (TR-02).
    implementation(libs.androidx.activity.compose)
    // TR-05: the register PDF is shared as a file.
    implementation(libs.androidx.core)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
