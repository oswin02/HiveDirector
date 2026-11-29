plugins {
    alias(libs.plugins.hivedirector.jvm.library)
    // Fakes that the tests of this module and, through :core:testing, of other modules share.
    `java-test-fixtures`
}

dependencies {
    // Repository interfaces expose Flow.
    api(libs.kotlinx.coroutines.core)
    // Sync file codec (ADR 0006).
    implementation(libs.kotlinx.serialization.json)
}
