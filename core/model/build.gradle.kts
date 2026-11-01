plugins {
    alias(libs.plugins.hivedirector.jvm.library)
}

dependencies {
    // Repository interfaces expose Flow.
    api(libs.kotlinx.coroutines.core)
    // Sync file codec (ADR 0006).
    implementation(libs.kotlinx.serialization.json)
}
