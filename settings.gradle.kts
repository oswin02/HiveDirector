pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "HiveDirector"

// Lets modules reference each other as projects.core.model instead of project(":core:model").
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")
include(":core:model")
include(":core:data")
include(":core:ui")
include(":core:testing")
include(":feature:hives")
include(":feature:queens")
include(":feature:formation")
include(":feature:rearing")
include(":feature:inspections")
include(":feature:reminders")
include(":feature:calendar")
include(":feature:settings")
include(":feature:harvest")
include(":feature:labels")
include(":feature:scanner")
include(":feature:templates")
include(":feature:register")
include(":feature:time")
include(":feature:logbook")
include(":feature:stock")
include(":feature:money")
include(":feature:sales")
include(":feature:evaluations")
include(":feature:sync")
include(":feature:about")
include(":feature:weather")
include(":feature:map")
