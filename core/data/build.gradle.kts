plugins {
    alias(libs.plugins.hivedirector.android.library)
    // Add alias(libs.plugins.hivedirector.hilt) together with the first injected class and its tests.
}

android {
    namespace = "de.oswaldpitscheider.hivedirector.core.data"
}

dependencies {
    api(projects.core.model)
}
