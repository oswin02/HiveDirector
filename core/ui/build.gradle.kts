plugins {
    alias(libs.plugins.hivedirector.android.library)
    alias(libs.plugins.hivedirector.android.compose)
}

android {
    namespace = "de.oswaldpitscheider.hivedirector.core.ui"
}

dependencies {
    implementation(projects.core.model)
    implementation(libs.zxing.core)
    implementation(libs.androidx.activity.compose)
    // FileProvider for sharing files from the cache; in debug builds it only comes in through the Compose tooling.
    implementation(libs.androidx.core)
    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
