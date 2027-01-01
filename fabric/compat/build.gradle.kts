import groovy.json.JsonSlurper
import net.fabricmc.loom.task.prod.ClientProductionRunTask

/**
 * Plays the finished JAR of a target of version-matrix.json in another release of Minecraft, to find out whether it
 * works there as well. Nothing is built for that release. From the folder fabric, after :26.1:collectJar and
 * :26.1:gametestJar (:remapGametestJar before 26.1):
 *
 * gradlew -p compat runFinishedJar -Prelease=26.1.2
 *
 * A release that is not in compatible_releases yet needs -Ptarget=26.1 -Papi=0.155.5+26.1.2 as well.
 */
plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2" apply false
    id("net.fabricmc.fabric-loom-remap") version "1.20.2" apply false
}

val release = providers.gradleProperty("release").get()
val obfuscated = release.startsWith("1.")
apply(plugin = if (obfuscated) "net.fabricmc.fabric-loom-remap" else "net.fabricmc.fabric-loom")

val fabric: File = projectDir.parentFile
@Suppress("UNCHECKED_CAST")
val matrix = JsonSlurper().parse(fabric.resolve("version-matrix.json")) as Map<String, Any>
@Suppress("UNCHECKED_CAST")
val entry = (matrix["compatible_releases"] as Map<String, Map<String, String>>)[release]
val target = entry?.get("target") ?: providers.gradleProperty("target").get()
val api = entry?.get("fabric_api") ?: providers.gradleProperty("api").get()
@Suppress("UNCHECKED_CAST")
val row = (matrix["defaults"] as Map<String, Any>) + (matrix["targets"] as List<Map<String, Any>>).single { it["minecraft"] == target }
@Suppress("UNCHECKED_CAST")
val gameJava = (row["java"] as Map<String, Int>).getValue("game")

// There is nothing to compile, but the tasks for it want to know with what
extensions.configure<JavaPluginExtension> { toolchain { languageVersion = JavaLanguageVersion.of(25) } }

dependencies {
    "minecraft"("com.mojang:minecraft:$release")
    if (obfuscated) "mappings"(project.extensions.getByType<net.fabricmc.loom.api.LoomGradleExtensionAPI>().officialMojangMappings())
    (if (obfuscated) "modImplementation" else "implementation")("net.fabricmc:fabric-loader:${row["loader_version"]}")
    "productionRuntimeMods"("net.fabricmc.fabric-api:fabric-api:$api")
}

val folder = fabric.resolve("run/compat/$release")
// The JAR only allows releases which are known to work
val allowed = tasks.register("allowRelease") {
    val file = folder.resolve("config/fabric_loader_dependencies.json")
    val known = entry != null
    outputs.upToDateWhen { false }
    doLast {
        if (known) {
            file.delete()
            return@doLast
        }
        file.parentFile.mkdirs()
        file.writeText("""{"version": 1, "overrides": {"immersiverailroading": {"depends": {"minecraft": "*"}}}}""")
    }
}
tasks.register<ClientProductionRunTask>("runFinishedJar") {
    dependsOn(allowed)
    mods.from(fabric.resolve("build/libs/ImmersiveRailroading-Fabric-$target.jar"))
    mods.from(fabric.resolve("versions/$target/build/devlibs").listFiles().orEmpty().filter {
        it.name.endsWith(if (obfuscated) "-gametest.jar" else "-gametest-dev.jar")
    })
    javaLauncher = project.extensions.getByType<JavaToolchainService>().launcherFor {
        languageVersion = JavaLanguageVersion.of(gameJava)
        vendor = JvmVendorSpec.ADOPTIUM
    }
    runDir = folder
    outputs.upToDateWhen { false }
    jvmArgs.add("-Dimmersiverailroading.scenario=true")
    if (!obfuscated) jvmArgs.addAll("-XX:StackShadowPages=32", "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED")
}
