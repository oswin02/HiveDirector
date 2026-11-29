plugins {
    alias(libs.plugins.hivedirector.jvm.library)
}

// Fakes and helpers for the tests of other modules; they add this module as testImplementation only.
dependencies {
    api(projects.core.model)
    api(testFixtures(projects.core.model))
    api(libs.kotlinx.coroutines.test)
    api(platform(libs.junit.bom))
    api(libs.junit.jupiter)
}
