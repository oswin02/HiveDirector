plugins {
    alias(libs.plugins.hivedirector.android.feature)
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.ui)
    // Only for the Hilt bindings of the repositories and the dispatcher qualifier; code uses the interfaces from :core:model.
    implementation(projects.core.data)

    testImplementation(projects.core.testing)
}
