plugins {
    alias(libs.plugins.hivedirector.android.library)
    alias(libs.plugins.hivedirector.android.compose)
    alias(libs.plugins.hivedirector.hilt)
}

android {
    namespace = "de.oswaldpitscheider.hivedirector.feature.weather"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.ui)
    // Only for the Hilt bindings of the repositories and the weather source; code uses the types from :core:model.
    implementation(projects.core.data)
    api(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
