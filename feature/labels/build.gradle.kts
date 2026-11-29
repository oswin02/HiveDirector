plugins {
    alias(libs.plugins.hivedirector.android.feature)
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.ui)
    // Only for the Hilt bindings of the repositories; code uses the interfaces from :core:model.
    implementation(projects.core.data)
    implementation(libs.androidx.core)
    // Saving the PDF through the system file dialog (QR-16).
    implementation(libs.androidx.activity.compose)

    testImplementation(projects.core.testing)
    // Reads the printed QR codes back in the tests.
    testImplementation(libs.zxing.core)
}
