pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "financial-core-lab"

include("transfer-service")
include("wallet-service")
include("account-service")
