pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
rootProject.name = "GoreeCloudLauncher"
include(":app")

include(":qa-fixture")

include(":gc-ui-compose")
project(":gc-ui-compose").projectDir = file("vendor/gc-ui/gc-ui-compose")
