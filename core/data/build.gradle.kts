plugins {
    alias(libs.plugins.hivedirector.android.library)
    alias(libs.plugins.hivedirector.hilt)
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
    implementation(libs.androidx.datastore.preferences)
    // The sync file in the folder the user chose (ADR 0002).
    implementation(libs.androidx.documentfile)
    // The answers of the Open Data Hub (ADR 0100).
    implementation(libs.kotlinx.serialization.json)
    // The map: start-up, tile requests and the tile cache (ADR 0104).
    implementation(libs.maplibre.android)
    implementation(libs.okhttp)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.androidx.room.testing)
    testImplementation(projects.core.testing)
}

// On a schema change, KSP exports the new schema; the test assets must be merged after that.
tasks.matching { it.name.matches(Regex("merge.+UnitTestAssets")) }.configureEach {
    dependsOn(tasks.named("copyRoomSchemas"))
}

// The sync scale tests hold the ten-year reference data (about 340,000 records) in memory (LO-02, LO-03).
tasks.withType<Test>().configureEach { maxHeapSize = "3g" }
