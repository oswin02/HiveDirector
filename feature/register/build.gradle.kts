plugins {
    alias(libs.plugins.hivedirector.android.feature)
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.ui)
    // Only for the Hilt bindings of the repositories; code uses the interfaces from :core:model.
    implementation(projects.core.data)
    // The file picker for receipts (TR-02).
    implementation(libs.androidx.activity.compose)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
