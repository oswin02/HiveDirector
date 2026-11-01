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
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
