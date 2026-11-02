plugins {
    alias(libs.plugins.hivedirector.android.library)
    alias(libs.plugins.hivedirector.android.compose)
    alias(libs.plugins.hivedirector.hilt)
}

android {
    namespace = "de.oswaldpitscheider.hivedirector.feature.labels"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.ui)
    // Only for the Hilt bindings of the repositories; code uses the interfaces from :core:model.
    implementation(projects.core.data)
    implementation(libs.androidx.core)
    api(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    // Saving the PDF through the system file dialog (QR-16).
    implementation(libs.androidx.activity.compose)

    testImplementation(projects.core.testing)
    // Reads the printed QR codes back in the tests.
    testImplementation(libs.zxing.core)
}
