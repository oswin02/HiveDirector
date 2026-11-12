plugins {
    alias(libs.plugins.hivedirector.android.library)
    alias(libs.plugins.hivedirector.android.compose)
    alias(libs.plugins.hivedirector.hilt)
}

android {
    namespace = "de.oswaldpitscheider.hivedirector.feature.inspections"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.ui)
    // Only for the Hilt bindings of the repositories; code uses the interfaces from :core:model.
    implementation(projects.core.data)
    api(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    // WA-05: back ends a round.
    implementation(libs.androidx.activity.compose)

    // PH-03: a photo is shared as a file through a FileProvider.
    implementation(libs.androidx.core)
    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
