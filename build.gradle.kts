// Puts the plugins on the build classpath once; modules apply them via convention plugins.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.androidx.room) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.aboutlibraries.android) apply false
    alias(libs.plugins.cyclonedx) apply false
}

// ADR 0065: with -Pcoverage, one report over all modules, so that a class counts as run by the tests of any module.
if (providers.gradleProperty("coverage").isPresent) {
    apply(plugin = "jacoco")
    tasks.register<JacocoReport>("coverageReport") {
        dependsOn(subprojects.filter { it.buildFile.exists() }.map { "${it.path}:coverageReport" })
        val generated = listOf(
            "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*", "**/*_Factory*", "**/*_MembersInjector*",
            "**/Hilt_*", "**/*_HiltModules*", "**/dagger/**", "**/hilt_aggregated_deps/**", "**/*_Impl*",
            "**/ComposableSingletons*", "**/*\$serializer*", "**/*_ComponentTreeDeps*", "**/*_GeneratedInjector*",
        )
        executionData.setFrom(
            fileTree(rootDir) { include("*/build/outputs/unit_test_code_coverage/**/*.exec", "*/*/build/outputs/unit_test_code_coverage/**/*.exec", "*/*/build/jacoco/test.exec") },
        )
        classDirectories.setFrom(
            fileTree(rootDir) {
                include("*/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes/**", "*/*/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes/**")
                include("core/*/build/classes/kotlin/main/**")
                exclude(generated)
            },
        )
        reports {
            xml.required.set(true)
            xml.outputLocation.set(layout.buildDirectory.file("reports/coverage/report.xml"))
            html.required.set(true)
            html.outputLocation.set(layout.buildDirectory.dir("reports/coverage/html"))
        }
    }
}
