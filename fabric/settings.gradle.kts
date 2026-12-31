import groovy.json.JsonSlurper

pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.2"
    // Picks the Loom variant: Minecraft 26.1 and newer is not obfuscated and needs no remapping
    id("dev.kikugie.loom-back-compat") version "0.4.4"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

/**
 * versions.json lists the versions that this project builds. `-Pmc=1.20.1,1.21.1` limits a run to some of them,
 * which saves a lot of time because Loom has to set up every version that takes part.
 */
@Suppress("UNCHECKED_CAST")
val profiles = JsonSlurper().parse(file("versions.json")) as Map<String, Any>
@Suppress("UNCHECKED_CAST")
val known = (profiles["versions"] as Map<String, Map<String, Any>>)
    .filterValues { it["toolchain"] != "legacy" && it["status"] !in setOf("Not started", "Blocked") }.keys.toList()
val base = profiles["base"] as String
val wanted = providers.gradleProperty("mc").orNull?.split(',')?.map(String::trim)?.filter(String::isNotEmpty)
wanted?.forEach { require(it in known) { "Minecraft $it is not listed in versions.json" } }

stonecutter {
    create(rootProject) {
        // The sources are always committed in the state of the base version
        versions((wanted.orEmpty().ifEmpty { known } + base).distinct())
        vcsVersion = base
    }
}

rootProject.name = "ImmersiveRailroading-fabric"
