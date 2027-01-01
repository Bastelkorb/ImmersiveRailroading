import net.fabricmc.loom.task.prod.ClientProductionRunTask
import net.fabricmc.loom.task.prod.ServerProductionRunTask

plugins {
    id("dev.kikugie.loom-back-compat")
    id("xyz.wagyourtail.jvmdowngrader") version "2.0.1"
}

val minecraft = sc.current.version
val mc = sc.current.parsed
/** The entry of this version in version-matrix.json. */
@Suppress("UNCHECKED_CAST")
val target = extra["target"] as Map<String, Any>
fun prop(name: String): String = target.getValue(name) as String
@Suppress("UNCHECKED_CAST")
fun java(name: String): Int = (target["java"] as Map<String, Int>).getValue(name)
@Suppress("UNCHECKED_CAST")
fun dependency(name: String): String? = (target["dependencies"] as Map<String, String>)[name]

version = extra["mod_version"] as String
group = "cam72cam.immersiverailroading"
base.archivesName = "ImmersiveRailroading-Fabric-$minecraft"

/** What the game itself runs on. */
val gameJava = java("game")
/** What the sources are compiled with. The finished JAR of older versions is brought down to [gameJava] afterwards. */
val sourceJava = java("compile")
val downgraded = gameJava < sourceJava
/** Set by `-Pintegrations`: starts the game together with the supported optional mods. */
val integrations = providers.gradleProperty("integrations").isPresent

repositories {
    fun only(url: String, alias: String, vararg groups: String) = exclusiveContent {
        forRepository { maven(url) { name = alias } }
        filter { groups.forEach(::includeGroup) }
    }
    only("https://maven.modmuss50.me/", "TechReborn", "teamreborn")
    only("https://maven.squiddev.cc", "SquidDev", "cc.tweaked", "org.squiddev")
    maven("https://maven.gegy.dev/releases") {
        name = "Gegy"
        content {
            includeGroupByRegex("dev\\.lambdaurora.*")
            includeGroupByRegex("dev\\.yumi.*")
            includeGroup("io.github.queerbric")
        }
    }
    only("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
}

// The part of the mod that knows nothing about Minecraft is the same for all versions
val common = rootProject.file("common/src/main")
/** Mixins for parts of the game that do not exist in this version. They are neither compiled nor listed in mixins.*.json. */
val absent = listOfNotNull(
    "always_shown_tab.MixinCreativeModeTab".takeIf { mc < "1.19.3" },
    "data_registry.MixinSpriteResourceLoader".takeIf { mc < "1.19.3" },
    "block_replacement.MixinBlockStatePredictionHandler".takeIf { mc < "1.19" },
    "iris_pbr.MixinNewWorldRenderingPipeline".takeIf { mc < "1.16" || mc >= "1.17" && mc < "1.18" },
    "iris_vertices.MixinVertexArrayCache".takeIf { mc < "1.21.11" || mc >= "26.3" },
    // Only 1.18 and newer lose the entities of old chunks
    "entity_data_migration.MixinChunkStorage".takeIf { mc < "1.18" },
    "MixinGameRenderer".takeIf { mc >= "1.18" || mc < "1.17" },
    // The levels keep track of their entities themselves before 1.17
    "large_entity_collision.MixinEntitySectionStorage".takeIf { mc < "1.17" },
    "MixinPersistentEntities".takeIf { mc < "1.17" },
    "MixinPersistentEntitiesCallback".takeIf { mc < "1.17" },
    "MixinTransientEntities".takeIf { mc < "1.17" },
    "MixinTransientEntitiesCallback".takeIf { mc < "1.17" },
    "direct_draw_call.MixinLevelRenderer".takeIf { mc < "1.17" || mc >= "26.3" },
    "large_entity_collision.MixinLevel".takeIf { mc >= "1.17" },
    "MixinServerLevelEntities".takeIf { mc >= "1.17" },
    "MixinClientLevelEntities".takeIf { mc >= "1.17" },
    "data_registry.MixinReloadableServerResources".takeIf { mc < "1.16" },
    "MixinItemRenderer".takeIf { mc >= "1.16" },
    "MixinLevelRenderer".takeIf { mc >= "1.16" },
    "MixinLivingEntity".takeIf { mc >= "1.16" },
    "MixinEntityBlockRenderer".takeIf { mc >= "1.15" },
    "MixinMouseHandlerScreens".takeIf { mc >= "1.16" },
    // Recipes are prepared in another way since 1.21.2
    "data_registry.MixinRecipeManager".takeIf { mc >= "1.21.4" },
    "data_registry.MixinReloadableServerResources".takeIf { mc >= "1.21.4" },
    "accessor.ARecipeManager".takeIf { mc >= "1.21.4" },
    "data_registry.MixinRecipePreparation".takeIf { mc < "1.21.4" },
    // Recipes and advancements are registries of their own since 26.3
    "data_registry.MixinRecipePreparation".takeIf { mc >= "26.3" },
    "data_registry.MixinAdvancement".takeIf { mc >= "26.3" },
    "data_registry.MixinRegistryDataLoader".takeIf { mc < "26.3" },
    "data_registry.MixinMappedRegistry".takeIf { mc < "1.21.4" },
    "direct_draw_call.MixinWeatherRenderer".takeIf { mc < "1.21.4" || mc >= "26.3" },
    "MixinKeyMappingCategory".takeIf { mc < "1.21.11" },
    // The blocks tell the color of their particles themselves
    "MixinTerrainParticle".takeIf { mc >= "26.1" },
    // Models are added with the events of Fabric, see BlockRender
    "MixinModelBakery".takeIf { mc >= "1.21.11" },
    // The events of Fabric are enough since the game collects everything before it draws, see UMCFabricClient
    "global_renderer.MixinRenderGlobal".takeIf { mc >= "26.3" },
)
/** Classes which are entirely different in older versions, by the first version that does not need them. The later ones win. */
val older = listOf("1.17", "1.16", "1.15").filter { mc < it }
/** Classes which are entirely different from this version on. */
val newer = listOf("1.21.11", "26.3").filter { mc >= it }
/** What only the classes for older versions need. */
val obsolete = listOf("render/opengl/Shaders", "render/opengl/Vertices", "render/EmittedModel").map { "cam72cam/mod/$it.java" }
/** Connect our storages to Fabric's transfer API, which does not exist before 1.16. */
val transfer = listOf("FluidHandlerStorage", "ItemHandlerStorage", "StorageFluidHandler").map { "cam72cam/mod/platform/transfer/$it.java" }
sourceSets.main {
    java.srcDir(common.resolve("java"))
    resources.srcDir(common.resolve("resources"))
    java.exclude { file -> file.path.startsWith("cam72cam/mod/mixin/") && absent.any {
        // Without a package it is one of the list for Fabric, others have the same name
        file.path.endsWith("/${(if ('.' in it) it else "fabric.$it").replace('.', '/')}.java")
    } }
    if (mc < "1.16") java.exclude { it.path in transfer }
    // Graphics without shaders and the like. They take the place of the classes with the same name.
    // The latter also have conditions, for the versions after the first one.
    val folders = older.map { rootProject.file("src/before$it/java") } + newer.map { since ->
        val folder = rootProject.file("src/since$since/java")
        val processed = file("build/processed/since$since")
        processed.deleteRecursively()
        folder.walk().filter { it.isFile }.forEach {
            sc.process(it, "build/processed/since$since/${it.relativeTo(folder).invariantSeparatorsPath}")
        }
        processed
    }
    if (newer.isNotEmpty()) java.exclude { it.path in obsolete }
    if (mc >= "26.3") java.exclude { it.path == "cam72cam/mod/render/opengl/ExtendedVertices.java" }
    val assets = newer.map { rootProject.file("src/since$it/resources") }
    val assetOrigin = assets.flatMap { folder -> folder.walk().filter { it.isFile }.map { it.relativeTo(folder).invariantSeparatorsPath to folder } }.toMap()
    resources.srcDirs(assets)
    resources.exclude { file -> !file.isDirectory && assetOrigin[file.path]?.let { !file.file.startsWith(it) } == true }
    val origin = folders.flatMap { folder -> folder.walk().filter { it.isFile }.map { it.relativeTo(folder).invariantSeparatorsPath to folder } }.toMap()
    java.srcDirs(folders)
    java.exclude { file -> !file.isDirectory && origin[file.path]?.let { !file.file.startsWith(it) } == true }
}
// Automated tests, which run inside of the real game
val gametest: SourceSet = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().compileClasspath + sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().runtimeClasspath + sourceSets.main.get().output
    // The game has no game tests of its own there
    if (mc < "1.17") java.srcDir(rootProject.file("src/before1.17/gametest"))
}

/** Every version has its own port, so that the scenarios of several versions can run at the same time. */
val testPort = 25700 + stonecutter.versions.map { it.project }.indexOf(sc.current.project)

loom {
    accessWidenerPath = sc.process(rootProject.file("src/main/resources/immersiverailroading.accesswidener"), "build/processed.accesswidener")

    mods {
        create("immersiverailroading") { sourceSet(sourceSets.main.get()) }
        create("immersiverailroading-gametest") { sourceSet(gametest) }
    }

    fun runDir(name: String) = "../../run/$minecraft/$name"
    runs {
        named("client") { runDir = runDir("client") }
        named("server") { runDir = runDir("server") }
        /** A client that is driven by ClientScenario. */
        fun scenario(task: String, title: String, scenario: String, vararg arguments: String) = create(task) {
            client()
            configName = title
            source(gametest)
            runDir = runDir(task.lowercase())
            vmArg("-Dimmersiverailroading.scenario=$scenario")
            vmArg("-Dimmersiverailroading.port=$testPort")
            programArgs(*arguments)
        }
        scenario("clientTest", "Client Test", "true")
        scenario("hostTest", "Host Test", "host")
        scenario("guestTest", "Guest Test", "guest", "--username", "Driver")
        // Joins the same game and only looks at it
        scenario("watcherTest", "Watcher Test", "watcher", "--username", "Watcher")
        // Walks through a moving train and measures every frame
        scenario("walkTest", "Walk Test", "walk")
        scenario("hillTest", "Hill Test", "hill")
        // Windows of vehicles from outside and inside
        scenario("glassTest", "Glass Test", "glass")
        // Keys, levers and the remote control
        scenario("inputTest", "Input Test", "input")
        // Applies all mixins and ends again, takes a few seconds
        scenario("mixinTest", "Mixin Test", "mixins")
        // Pictures of all stock with every texture, or only of some: -Pgallery=class_38,br01
        scenario("galleryTest", "Gallery Test", "gallery")
        named("galleryTest") { vmArg("-Dimmersiverailroading.gallery=${findProperty("gallery") ?: ""}") }
        if (mc >= "1.17") create("gametest") {
            server()
            configName = "Game Tests"
            source(gametest)
            runDir = runDir("gametest")
            vmArg("-Dfabric-api.gametest")
            vmArg("-Dfabric-api.gametest.report-file=${layout.buildDirectory.file("gametest-report.xml").get().asFile}")
        }
    }
}

/** Other mods must not replace the version of Fabric API that belongs to this Minecraft version. */
fun Dependency?.ownFabricApi(): Dependency {
    (this as ModuleDependency).exclude(group = "net.fabricmc.fabric-api").exclude(group = "net.fabricmc", module = "fabric-loader")
        // Only pulled in by some of them, and in a repository of its own
        .exclude(group = "com.terraformersmc")
    return this
}

dependencies {
    "minecraft"("com.mojang:minecraft:$minecraft")
    loomx.applyMojangMappings()
    modImplementation("net.fabricmc:fabric-loader:${prop("loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${prop("fabric_api")}")

    // Bundled libraries (jar-in-jar)
    implementation("org.luaj:luaj-jse:3.0.1")?.let { "include"(it) }
    implementation("javax.vecmath:vecmath:1.5.2")?.let { "include"(it) }
    // Part of the game since 1.20.5
    if (mc < "1.20.5") implementation("org.lz4:lz4-java:1.8.0")?.let { "include"(it) }
    // Minecraft had its own matrices before
    if (mc < "1.19.3") implementation("org.joml:joml:1.10.5")?.let { "include"(it) }
    dependency("energy")?.let { "include"(modImplementation("teamreborn:energy:$it").ownFabricApi()) }
    dependency("permissions")?.let { "include"(modImplementation("me.lucko:fabric-permissions-api:$it").ownFabricApi()) }

    "productionRuntimeMods"("net.fabricmc.fabric-api:fabric-api:${prop("fabric_api")}")

    // Optional integrations, never required at runtime
    dependency("cc_tweaked")?.let {
        modCompileOnly("cc.tweaked:cc-tweaked-$minecraft-fabric-api:$it").ownFabricApi()
        if (integrations) "modLocalRuntime"("cc.tweaked:cc-tweaked-$minecraft-fabric:$it").ownFabricApi()
    }
    dependency("iris")?.let {
        modCompileOnly("maven.modrinth:iris:$it").ownFabricApi()
        if (integrations) "modLocalRuntime"("maven.modrinth:iris:$it").ownFabricApi()
        if (integrations) "productionRuntimeMods"("maven.modrinth:iris:$it").ownFabricApi()
    }
    dependency("sodium")?.let {
        if (integrations) "modLocalRuntime"("maven.modrinth:sodium:$it").ownFabricApi()
        if (integrations) "productionRuntimeMods"("maven.modrinth:sodium:$it").ownFabricApi()
    }
    dependency("lambdynlights")?.let {
        // The API has not been published on its own for versions before 1.20.1
        modCompileOnly(if (it.startsWith("2.")) "maven.modrinth:lambdynamiclights:$it" else "dev.lambdaurora.lambdynamiclights:lambdynamiclights-api:$it").ownFabricApi()
        if (integrations) "modLocalRuntime"(if (it.startsWith("2.")) "maven.modrinth:lambdynamiclights:$it" else "dev.lambdaurora.lambdynamiclights:lambdynamiclights-runtime:$it").ownFabricApi()
    }
}

sc.constants["computercraft"] = dependency("cc_tweaked") != null
sc.constants["iris"] = dependency("iris") != null
// The classes of Iris moved to another package with 1.7
sc.constants["iris_old"] = dependency("iris")?.matches(Regex("1\\.[0-6]\\..*|.*-v1\\..*")) == true
sc.constants["lambdynlights"] = dependency("lambdynlights") != null
sc.constants["lambdynlights_old"] = dependency("lambdynlights")?.startsWith("2.") == true

// Tests of the calculations, which need no running game. They are the same for all versions.
sourceSets.test { java.srcDir(rootProject.file("common/src/test/java")) }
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
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "2000"))
}

tasks.named<ProcessResources>("processResources") {
    // In a format which only old versions of Forge know, BlockRender provides the ones that are used
    if (mc >= "1.21.11") exclude("assets/immersiverailroading/blockstates/block_rail*.json")
    val values = mapOf(
        "version" to project.version.toString(),
        "minecraft" to (project.extra["releases"] as List<*>).joinToString("\", \""),
        "java" to gameJava.toString(),
        "loader" to prop("min_loader_version"),
        "fabric_api" to prop("min_fabric_api"),
        // Fabric API was called "fabric" before 1.19.2
        "fabric_api_id" to if (mc >= "1.19.2") "fabric-api" else "fabric",
    )
    inputs.properties(values)
    val dynamicLights = dependency("lambdynlights") != null
    inputs.property("dynamicLights", dynamicLights)
    filesMatching("fabric.mod.json") {
        // LambDynamicLights has no API for others in the other versions
        if (!dynamicLights) filter { line -> if ("lambdynlights" in line) "" else line.replace("UMCFabricServer\"],", "UMCFabricServer\"]").replace("\"iris\": \"*\",", "\"iris\": \"*\"") }
        filter { line -> values.entries.fold(line) { text, (key, value) -> text.replace("\${$key}", value) } }
    }
    val level = "JAVA_$gameJava"
    inputs.property("mixinLevel", level)
    // The rules below are not an input on their own
    inputs.file(buildFile)
    if (mc < "1.18") {
        // The game always fills in 16 numbers there, no matter how large the matrix is
        filesMatching("assets/minecraft/shaders/core/umc_core.json") {
            filter {
                it.replace(
                    "\"type\": \"matrix3x3\", \"count\": 9, \"values\": [ 1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0 ]",
                    "\"type\": \"matrix3x3\", \"count\": 16, \"values\": [ 1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0 ]"
                )
            }
            filter { line -> if ("\"FogShape\"" in line) "" else line }
        }
    }
    if (mc >= "1.21.4") {
        // Shaders are found by their full path and blend the way the render type wants
        filesMatching("assets/minecraft/shaders/core/umc_core.json") {
            filter { it.replace(": \"umc_core\"", ": \"minecraft:core/umc_core\"") }
        }
    }
    filesMatching("mixins.*.json") {
        filter { it.replace("JAVA_21", level) }
        filter { line -> if (absent.any { "\"$it\"" in line }) "" else line }
    }
    doLast {
        // The last one of a list may be one of them
        destinationDir.listFiles { file -> file.name.startsWith("mixins.") }!!.forEach { it.writeText(it.readText().replace(Regex(",(\\s*])"), "$1")) }
    }
}

tasks.named<Jar>("jar") {
    val root = rootProject.projectDir
    from(root.resolve("LICENSE")) { rename { "${it}_ImmersiveRailroading" } }
    from(root.resolve("MODEL_LICENSE"))
    from(root.resolve("AUTHORS"))
    from(root.resolve("licenses")) { into("licenses") }
    manifest.attributes(
        "Minecraft-Version" to minecraft,
        "Build-Commit" to providers.environmentVariable("GITHUB_SHA").getOrElse("local"),
    )
}

/** Runs the tests against the finished JAR, outside of the development environment and on the Java version of the game. */
val gametestJar = tasks.register<Jar>("gametestJar") {
    from(gametest.output)
    archiveClassifier = "gametest-dev"
    // Fabric cannot read the defaults of its own test annotation outside of the development environment since 1.21.5,
    // which would end the game. The scenarios are started by other entrypoints.
    inputs.property("entrypoint", mc < "1.21.5")
    if (mc >= "1.21.5") filesMatching("fabric.mod.json") { filter { it.replace("fabric-gametest", "unused-gametest") } }
    destinationDirectory = layout.buildDirectory.dir("devlibs")
}
val finishedTests: Provider<RegularFile> = if (mc < "26") {
    val remapGametestJar = tasks.register<net.fabricmc.loom.task.RemapJarTask>("remapGametestJar") {
        inputFile = gametestJar.flatMap { it.archiveFile }
        archiveClassifier = "gametest"
        destinationDirectory = layout.buildDirectory.dir("devlibs")
        addNestedDependencies = false
        classpath.from(gametest.compileClasspath)
    }
    remapGametestJar.flatMap { it.archiveFile }
} else {
    gametestJar.flatMap { it.archiveFile }
}

if (downgraded) {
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
    val lowMod = downgrade("Mod", tasks.named<Jar>("jar"), "mod")
    val lowTests = downgrade("Gametest", gametestJar, "gametest")
    tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar") { inputFile = lowMod.flatMap { it.archiveFile } }
    tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapGametestJar") { inputFile = lowTests.flatMap { it.archiveFile } }
}

// Others may be installed for 32 bit only, the game has no libraries for them
val gameLauncher = javaToolchains.launcherFor {
    languageVersion = JavaLanguageVersion.of(gameJava)
    vendor = JvmVendorSpec.ADOPTIUM
}

/**
 * 1.14.4 crashes on Windows after it has been closed, even without this mod: 0xC0000409 while the native libraries are
 * unloaded. Then the result of the tests in the log decides, everything else is still an error.
 */
abstract class TestedClient : ClientProductionRunTask() {
    @get:Input
    abstract val crashesAtExit: Property<Boolean>

    /** With a shader mod the class path can get too long for Windows, Java 9 and later read it from a file */
    override fun configureClasspath(exec: ExecSpec) {
        if (javaLauncher.get().metadata.languageVersion.asInt() < 9) {
            super.configureClasspath(exec)
            return
        }
        val arguments = temporaryDir.resolve("classpath")
        val path = streamClasspath().map { it.absolutePath }.toList().joinToString(File.pathSeparator)
        arguments.writeText("-cp\n\"" + path.replace("\\", "\\\\") + "\"\n")
        exec.args("@" + arguments.absolutePath)
    }

    override fun run() {
        val log = runDir.file("logs/latest.log").get().asFile
        log.delete()
        try {
            super.run()
        } catch (e: org.gradle.process.ProcessExecutionException) {
            val known = crashesAtExit.get() && e.message.orEmpty().contains("" + 0xC0000409.toInt())
            if (!known || !log.exists() || !log.readText().contains("SCENARIO finished with 0 failures")) {
                throw e
            }
            logger.lifecycle("The tests passed, the game crashed when it was closed as Minecraft 1.14.4 does on Windows")
        }
    }
}
tasks.withType<TestedClient>().configureEach {
    crashesAtExit = mc < "1.15"
    // As the launcher does. The game itself often crashes without, as graphics drivers need more of the stack than Java expects.
    if (mc >= "26.3") jvmArgs.addAll("-XX:StackShadowPages=32", "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED")
}

tasks.register<TestedClient>("runFinishedJar") {
    mods.from(finishedTests)
    javaLauncher = gameLauncher
    runDir = rootProject.file("run/$minecraft/finished")
    outputs.upToDateWhen { false }
    // Only track and stock with -Pscenario=stock
    jvmArgs.add("-Dimmersiverailroading.scenario=${findProperty("scenario") ?: "true"}")
}
// A dedicated server with the finished JAR. It only starts with an eula.txt in its folder.
tasks.register<ServerProductionRunTask>("runFinishedServer") {
    mods.from(finishedTests)
    javaLauncher = gameLauncher
    runDir = rootProject.file("run/$minecraft/servertest")
    outputs.upToDateWhen { false }
    installerVersion = "1.0.1"
    jvmArgs.add("-Dimmersiverailroading.scenario=server")
}

// They need a world of the client before 1.17, as there is no server for tests. The libraries of these versions
// are unstable on the Java version that the sources need, so it has to be the finished JAR.
if (mc < "1.17") tasks.register<TestedClient>("runGametest") {
    mods.from(finishedTests)
    javaLauncher = gameLauncher
    runDir = rootProject.file("run/$minecraft/gametest")
    outputs.upToDateWhen { false }
    jvmArgs.add("-Dimmersiverailroading.scenario=gametests")
    jvmArgs.add("-Dfabric-api.gametest.report-file=${layout.buildDirectory.file("gametest-report.xml").get().asFile}")
}

/** The finished JAR together with Iris and the shaders in src/gametest/shaderpack */
val prepareShaderTest = tasks.register<Copy>("prepareShaderTest") {
    from(rootProject.file("src/gametest/shaderpack")) { into("shaderpacks/universalmodcore") }
    into(rootProject.file("run/$minecraft/shadertest"))
    doLast {
        check(integrations) { "Shaders need Iris, start this with -Pintegrations" }
        destinationDir.resolve("config").mkdirs()
        destinationDir.resolve("config/iris.properties").writeText("enableShaders=true\nshaderPack=universalmodcore\n")
    }
}
tasks.register<TestedClient>("runShaderTest") {
    dependsOn(prepareShaderTest)
    mods.from(finishedTests)
    javaLauncher = gameLauncher
    runDir = rootProject.file("run/$minecraft/shadertest")
    outputs.upToDateWhen { false }
    // Only the windows with -Pscenario=glass
    jvmArgs.add("-Dimmersiverailroading.scenario=${findProperty("scenario") ?: "true"}")
    // Sodium for 1.20.1 refuses the newer LWJGL that Loom takes for the tests
    jvmArgs.add("-Dsodium.checks.issue2561=false")
}

// Trains of the previous run would still be there otherwise
val cleanGametestWorld = tasks.register<Delete>("cleanGametestWorld") {
    delete(rootProject.file("run/$minecraft/gametest/gametestworld"), rootProject.file("run/$minecraft/gametest/world"))
}
afterEvaluate { tasks.named("runGametest") { dependsOn(cleanGametestWorld) } }

/** Collects the finished JARs of all versions in build/libs of the main project. */
// Later versions of the server come with everything
if (mc < "1.17") {
    val checkServerSide = tasks.register<Exec>("checkServerSide") {
        group = "verification"
        description = "Finds uses of methods that a dedicated server does not have"
        val tool = rootProject.file("tools/ClientOnly.java")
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
    tasks.matching { it.name == "collectJar" }.configureEach { dependsOn(checkServerSide) }
}

tasks.register<Copy>("collectJar") {
    group = "build"
    description = "Builds the mod for this Minecraft version and copies it to fabric/build/libs"
    from(loomx.modJar.flatMap { it.archiveFile })
    into(rootProject.layout.buildDirectory.dir("libs"))
    rename { "ImmersiveRailroading-Fabric-$minecraft.jar" }
}
