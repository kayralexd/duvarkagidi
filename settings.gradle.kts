pluginManagement {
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
rootProject.name = "CanliDuvarKagidi"
// -PdesktopOnly: Android SDK olmayan makinede yalnızca masaüstü sürümünü derle
if (!providers.gradleProperty("desktopOnly").isPresent) include(":app")
include(":desktop")
