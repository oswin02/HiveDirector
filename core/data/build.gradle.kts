plugins {
    alias(libs.plugins.hivedirector.android.library)
    // Add alias(libs.plugins.hivedirector.hilt) together with the first injected class and its tests.
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
}

android {
    namespace = "de.oswaldpitscheider.hivedirector.core.data"
}

// MigrationTestHelper reads the exported schemas as test assets.
extensions.configure<com.android.build.api.dsl.LibraryExtension> {
    sourceSets.getByName("test").assets.directories.add("$projectDir/schemas")
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    api(projects.core.model)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.androidx.room.testing)
}

// On a schema change, KSP exports the new schema; the test assets must be merged after that.
tasks.matching { it.name.matches(Regex("merge.+UnitTestAssets")) }.configureEach {
    dependsOn(tasks.named("copyRoomSchemas"))
}
