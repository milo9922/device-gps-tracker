pluginManagement {
    val quarkusVersion = providers.gradleProperty("quarkusVersion").get()
    val quarkusPluginId = providers.gradleProperty("quarkusPluginId").get()
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
    plugins {
        id(quarkusPluginId) version quarkusVersion
    }
}
rootProject.name = "device-gps-tracker"

include("contracts", "ingest-api", "writer-service")
