import groovy.json.JsonSlurper
import net.fabricmc.loom.task.RemapJarTask
import net.fabricmc.loom.task.prod.ClientProductionRunTask

plugins {
    id("net.fabricmc.fabric-loom-remap") version "1.16.1"
    id("legacy-looming") version "1.16.1"
    id("xyz.wagyourtail.jvmdowngrader") version "2.0.1"
}

val fabric: File = projectDir.parentFile
val minecraft = "1.12.2"
@Suppress("UNCHECKED_CAST")
val matrix = JsonSlurper().parse(fabric.resolve("version-matrix.json")) as Map<String, Any>
/** The entry of this version in version-matrix.json. */
@Suppress("UNCHECKED_CAST")
val target = (matrix["defaults"] as Map<String, Any>) + (matrix["targets"] as List<Map<String, Any>>).single { it["minecraft"] == minecraft }
fun prop(name: String): String = target.getValue(name) as String
@Suppress("UNCHECKED_CAST")
fun java(name: String): Int = (target["java"] as Map<String, Int>).getValue(name)

version = matrix["mod_version"] as String
group = "cam72cam.immersiverailroading"
base.archivesName = "ImmersiveRailroading-Fabric-$minecraft"

/** What the game itself runs on. */
val gameJava = java("game")
/** What the sources are compiled with. The finished JAR is brought down to [gameJava] afterwards. */
val sourceJava = java("compile")

// The mod itself, which knows nothing about Minecraft, and the part of the adapter that does not either.
// This project only has the classes that touch the game, as nothing in it is called the same as in later versions.
val common = fabric.resolve("common/src/main")
val adapter = fabric.resolve("src/main/java")
val own = file("src/main/java")
val game = Regex("net\\.minecraft|net\\.fabricmc|com\\.mojang|//\\?|/\\*\\?")
val shared = adapter.walk().filter { it.extension == "java" && !game.containsMatchIn(it.readText()) }
    .map { it.relativeTo(adapter).invariantSeparatorsPath }.filter { !own.resolve(it).exists() }.toSet() -
    "cam72cam/immersiverailroading/thirdparty/Legacy.java" // Worlds of even older versions, not used anywhere
sourceSets.main {
    java.srcDirs(common.resolve("java"), adapter)
    java.exclude { !it.isDirectory && it.file.startsWith(adapter) && it.path !in shared }
    resources.srcDir(common.resolve("resources"))
}

repositories {
    // Loom looks for the names of a released game at Fabric, which has none for this version
    exclusiveContent {
        forRepository {
            ivy("https://repo.legacyfabric.net/legacyfabric/net/legacyfabric/") {
                name = "LegacyIntermediary"
                patternLayout { artifact("[module]/[revision]/[module]-[revision].[ext]") }
                metadataSources { artifact() }
            }
        }
        filter { includeModule("net.fabricmc", "intermediary") }
    }
}

// Automated tests, which run inside of the real game
val gametest: SourceSet = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().compileClasspath + sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().runtimeClasspath + sourceSets.main.get().output
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft")
    mappings(legacy.yarn(minecraft, prop("mappings").substringAfterLast('.')))
    modImplementation("net.fabricmc:fabric-loader:${prop("loader_version")}")
    modImplementation("net.legacyfabric.legacy-fabric-api:legacy-fabric-api:${prop("fabric_api")}")

    "productionRuntimeMods"("net.legacyfabric.legacy-fabric-api:legacy-fabric-api:${prop("fabric_api")}")

    // Bundled libraries (jar-in-jar)
    implementation("org.luaj:luaj-jse:3.0.1")?.let { include(it) }
    implementation("javax.vecmath:vecmath:1.5.2")?.let { include(it) }
    implementation("org.lz4:lz4-java:1.8.0")?.let { include(it) }
    compileOnly("org.jetbrains:annotations:26.1.0")
}

// Tests of the calculations, which need no running game. They are the same for all versions.
sourceSets.test { java.srcDir(fabric.resolve("common/src/test/java")) }
dependencies {
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
tasks.test {
    useJUnitPlatform()
    testLogging { events("failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}

java {
    withSourcesJar()
    toolchain { languageVersion = JavaLanguageVersion.of(sourceJava) }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = sourceJava
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "5000"))
}

loom {
    accessWidenerPath = file("src/main/resources/immersiverailroading.accesswidener")
    mods {
        create("immersiverailroading") { sourceSet(sourceSets.main.get()) }
        create("immersiverailroading-gametest") { sourceSet(gametest) }
    }
}

tasks.named<ProcessResources>("processResources") {
    val values = mapOf(
        "version" to project.version.toString(),
        "minecraft" to minecraft,
        "java" to gameJava.toString(),
        "loader" to prop("min_loader_version"),
        "fabric_api" to prop("min_fabric_api"),
        "fabric_api_id" to "legacy-fabric-api",
    )
    val level = "JAVA_$gameJava"
    inputs.properties(values)
    filesMatching("fabric.mod.json") {
        filter { line -> values.entries.fold(line) { text, (key, value) -> text.replace("\${$key}", value) } }
    }
    filesMatching("mixins.*.json") { filter { it.replace("JAVA_21", level) } }
}

fun Jar.describe() {
    from(fabric.resolve("LICENSE")) { rename { "${it}_ImmersiveRailroading" } }
    from(fabric.resolve("MODEL_LICENSE"))
    from(fabric.resolve("AUTHORS"))
    from(fabric.resolve("licenses")) { into("licenses") }
    manifest.attributes(
        "Minecraft-Version" to minecraft,
        "Build-Commit" to providers.environmentVariable("GITHUB_SHA").getOrElse("local"),
    )
}
tasks.named<Jar>("jar") { describe() }

/** The tests run against the finished JAR, outside of the development environment and on the Java version of the game. */
val gametestJar = tasks.register<Jar>("gametestJar") {
    from(gametest.output)
    archiveClassifier = "gametest-dev"
    destinationDirectory = layout.buildDirectory.dir("devlibs")
}
val remapGametestJar = tasks.register<RemapJarTask>("remapGametestJar") {
    archiveClassifier = "gametest"
    destinationDirectory = layout.buildDirectory.dir("devlibs")
    addNestedDependencies = false
    classpath.from(gametest.compileClasspath)
}

// The game runs on a much older Java version than the one the sources are written for
val lowest = JavaVersion.toVersion(gameJava)
jvmdg.downgradeTo = lowest
fun downgrade(name: String, input: TaskProvider<Jar>, into: String): TaskProvider<xyz.wagyourtail.jvmdg.gradle.task.ShadeJar> {
    val lowered = tasks.register<xyz.wagyourtail.jvmdg.gradle.task.DowngradeJar>("downgrade$name") {
        inputFile = input.flatMap { it.archiveFile }
        downgradeTo = lowest
        classpath = gametest.compileClasspath
        archiveClassifier = "$into-java$gameJava"
        destinationDirectory = layout.buildDirectory.dir("devlibs")
    }
    return tasks.register<xyz.wagyourtail.jvmdg.gradle.task.ShadeJar>("shade$name") {
        inputFile = lowered.flatMap { it.archiveFile }
        downgradeTo = lowest
        shadePath = "cam72cam/immersiverailroading/$into/jvmdg"
        archiveClassifier = "$into-java$gameJava-complete"
        destinationDirectory = layout.buildDirectory.dir("devlibs")
    }
}
// Only the classes, as it takes minutes to pass all the models through
val classesJar = tasks.register<Jar>("classesJar") {
    from(sourceSets.main.get().output.classesDirs)
    archiveClassifier = "classes"
    destinationDirectory = layout.buildDirectory.dir("devlibs")
}
val lowClasses = downgrade("Mod", classesJar, "mod")
val lowMod = tasks.register<Jar>("completeJar") {
    from(zipTree(lowClasses.flatMap { it.archiveFile })) { exclude("META-INF/MANIFEST.MF") }
    from(tasks.named("processResources"))
    describe()
    archiveClassifier = "complete"
    destinationDirectory = layout.buildDirectory.dir("devlibs")
}
val lowTests = downgrade("Gametest", gametestJar, "gametest")
tasks.named<RemapJarTask>("remapJar") {
    inputFile = lowMod.flatMap { it.archiveFile }
    // Only the finished JAR goes to libs, see collectJar
    destinationDirectory = layout.buildDirectory.dir("devlibs")
}
remapGametestJar { inputFile = lowTests.flatMap { it.archiveFile } }

// Others may be installed for 32 bit only, the game has no libraries for them
val gameLauncher = javaToolchains.launcherFor {
    languageVersion = JavaLanguageVersion.of(gameJava)
    vendor = JvmVendorSpec.ADOPTIUM
}
fun finished(task: String, folder: String, scenario: String, vararg arguments: String) = tasks.register<ClientProductionRunTask>(task) {
    mods.from(remapGametestJar.flatMap { it.archiveFile })
    javaLauncher = gameLauncher
    runDir = fabric.resolve("run/$minecraft/$folder")
    outputs.upToDateWhen { false }
    jvmArgs.add("-Dimmersiverailroading.scenario=$scenario")
    jvmArgs.addAll(*arguments)
}
finished("runFinishedJar", "finished", "true")
finished("runWalkTest", "walktest", "walk")
finished("runHillTest", "hilltest", "hill")
finished("runGlassTest", "glasstest", "glass")
finished("runInputTest", "inputtest", "input")
// Only the last part of it
finished("runMenuTest", "inputtest", "menus")
// Two players for runHostTest, runFinishedServer
finished("runHostTest", "hosttest", "host")
for ((scenario, player) in listOf("guest" to "Driver", "watcher" to "Watcher")) {
    finished("run${scenario.replaceFirstChar { it.uppercase() }}Test", "${scenario}test", scenario).configure { programArgs.addAll("--username", player) }
}
finished("runMixinTest", "mixins", "mixins")
finished("runGalleryTest", "gallerytest", "gallery", "-Dimmersiverailroading.gallery=${findProperty("gallery") ?: ""}")
val runGametest = finished("runGametest", "gametest", "gametests",
    "-Dfabric-api.gametest.report-file=${layout.buildDirectory.file("gametest-report.xml").get().asFile}")
// Trains of the previous run would still be there otherwise
val cleanGametestWorld = tasks.register<Delete>("cleanGametestWorld") {
    delete(fabric.resolve("run/$minecraft/gametest/saves"))
}
runGametest { dependsOn(cleanGametestWorld) }
// A dedicated server with the finished JAR. It only starts with an eula.txt in its folder.
// The installer that Loom starts for this does not know the game version, so the loader is started directly.
tasks.register<JavaExec>("runFinishedServer") {
    val folder = fabric.resolve("run/$minecraft/servertest")
    val game = gradle.gradleUserHomeDir.resolve("caches/fabric-loom/$minecraft/minecraft-server.jar")
    val names = configurations.detachedConfiguration(dependencies.create("net.fabricmc:intermediary:$minecraft"))
    val loader = configurations.detachedConfiguration(dependencies.create("net.fabricmc:fabric-loader:${prop("loader_version")}"))
    val mods = files(remapGametestJar.flatMap { it.archiveFile }, tasks.named<RemapJarTask>("remapJar").flatMap { it.archiveFile }, configurations["productionRuntimeMods"])
    inputs.files(mods, names, loader)
    javaLauncher = gameLauncher
    workingDir = folder
    mainClass = "net.fabricmc.loader.impl.launch.knot.KnotServer"
    classpath = files(loader, configurations["loaderLibraries"], names)
    jvmArgs("-Dfabric.gameJarPath=$game", "-Dimmersiverailroading.scenario=server")
    args("nogui")
    doFirst {
        folder.mkdirs()
        val list = temporaryDir.resolve("mods")
        list.writeText(mods.files.filter { it.extension == "jar" && !it.name.startsWith("fabric-loader") }.joinToString("\n") { it.path })
        jvmArgs("-Dfabric.addMods=@$list")
    }
}

val checkServerSide = tasks.register<Exec>("checkServerSide") {
    group = "verification"
    description = "Finds uses of methods that a dedicated server does not have"
    val tool = fabric.resolve("tools/ClientOnly.java")
    val classes = sourceSets.main.get().output.classesDirs
    val path = sourceSets.main.get().compileClasspath
    inputs.files(tool, classes, path)
    val launcher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(sourceJava) }
    dependsOn(tasks.compileJava)
    doFirst {
        executable = launcher.get().executablePath.asFile.path
        val arguments = temporaryDir.resolve("arguments")
        arguments.writeText(listOf("-cp", path.asPath, tool.path, path.asPath, *classes.map { it.path }.toTypedArray())
                .joinToString("\n") { "\"" + it.replace("\\", "\\\\") + "\"" })
        // Options and the class path are too long for a command line
        args("@" + arguments.path)
    }
}
tasks.named("check") { dependsOn(checkServerSide) }

tasks.register<Copy>("collectJar") {
    group = "build"
    description = "Builds the mod for this Minecraft version and copies it to build/libs"
    dependsOn(checkServerSide)
    from(tasks.named<RemapJarTask>("remapJar").flatMap { it.archiveFile })
    into(layout.buildDirectory.dir("libs"))
    rename { "ImmersiveRailroading-Fabric-$minecraft.jar" }
}
