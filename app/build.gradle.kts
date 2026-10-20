plugins {
    alias(libs.plugins.hivedirector.android.application)
    alias(libs.plugins.hivedirector.android.compose)
    alias(libs.plugins.hivedirector.hilt)
}

// Release signing is read from ~/.gradle/gradle.properties and never stored in the repo.
// Without these properties, release builds are left unsigned.
val keystoreFile: String? = providers.gradleProperty("HIVEDIRECTOR_KEYSTORE_FILE").orNull

android {
    namespace = "de.oswaldpitscheider.hivedirector"

    defaultConfig {
        applicationId = "de.oswaldpitscheider.hivedirector"
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        if (keystoreFile != null) {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = providers.gradleProperty("HIVEDIRECTOR_STORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("HIVEDIRECTOR_KEY_ALIAS").get()
                keyPassword = providers.gradleProperty("HIVEDIRECTOR_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.data)
    implementation(libs.androidx.activity.compose)
}
