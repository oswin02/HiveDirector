plugins {
    alias(libs.plugins.hivedirector.android.feature)
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.ui)
    // Only for the Hilt bindings of the repositories; code uses the interfaces from :core:model.
    implementation(projects.core.data)
    // The system folder dialog (SY-02).
    implementation(libs.androidx.activity.compose)

    testImplementation(projects.core.testing)
}
