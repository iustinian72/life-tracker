pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "LifeTracker"
include(":app")
// The iOS engine, tested on this computer. Only there when asked for: -PltCheck
if (providers.gradleProperty("ltCheck").isPresent) { include(":check"); project(":check").projectDir = file("ios/check") }
