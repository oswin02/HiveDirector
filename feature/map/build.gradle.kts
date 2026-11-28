plugins {
    alias(libs.plugins.hivedirector.android.library)
    alias(libs.plugins.hivedirector.android.compose)
    alias(libs.plugins.hivedirector.hilt)
}

android {
    namespace = "de.oswaldpitscheider.hivedirector.feature.map"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.ui)
    // Only for the Hilt bindings of the repositories and the map; code uses the types from :core:model.
    implementation(projects.core.data)
    // Only the map view; start-up, tile requests and the cache are in :core:data (ADR 0104).
    implementation(libs.maplibre.android)
    implementation(libs.androidx.core)
    api(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
