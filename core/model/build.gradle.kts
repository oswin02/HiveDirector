plugins {
    alias(libs.plugins.hivedirector.jvm.library)
}

dependencies {
    // Repository interfaces expose Flow.
    api(libs.kotlinx.coroutines.core)
}
