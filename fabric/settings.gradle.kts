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
 * version-matrix.json is the only place where the versions are configured. `-Pmc=1.20.1,1.21.1` limits a run to some
 * of them, which saves a lot of time because Loom has to set up every version that takes part.
 */
@Suppress("UNCHECKED_CAST")
val matrix = JsonSlurper().parse(file("version-matrix.json")) as Map<String, Any>
@Suppress("UNCHECKED_CAST")
val targets = (matrix["targets"] as List<Map<String, Any>>)
    .filter { it["loader"] == "Fabric" }
    .associate { it["minecraft"] as String to (matrix["defaults"] as Map<String, Any>) + it }
val base = matrix["base"] as String
@Suppress("UNCHECKED_CAST")
val compatible = matrix["compatible_releases"] as Map<String, Map<String, String>>
val known = targets.filterValues { it["status"] != "blocked" && it["build"] != "not-started" }.keys.toList()
val wanted = providers.gradleProperty("mc").orNull?.split(',')?.map(String::trim)?.filter(String::isNotEmpty)
wanted?.forEach { require(it in targets) { "Minecraft $it is not a Fabric target in version-matrix.json" } }

stonecutter {
    create(rootProject) {
        // The sources are always committed in the state of the base version
        versions((wanted.orEmpty().ifEmpty { known } + base).distinct())
        vcsVersion = base
    }
}

gradle.beforeProject {
    targets[name]?.let {
        extra["target"] = it
        extra["mod_version"] = matrix["mod_version"]
        // Every release of Minecraft its JAR is known to work in
        extra["releases"] = listOf(name) + compatible.filterValues { other -> other["target"] == name }.keys
        extra["loomx.loom_version"] = it["loom"]
    }
}

rootProject.name = "ImmersiveRailroading-fabric"
