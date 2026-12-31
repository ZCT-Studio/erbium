import groovy.json.JsonOutput
import io.github.zct_studio.erbium.buildlogic.MinecraftSourcesPlugin
import io.github.zct_studio.erbium.buildlogic.PublishProductJar
import java.nio.file.Files
import java.util.Properties
import java.util.UUID
import org.gradle.api.tasks.SourceSetContainer

plugins {
    alias(libs.plugins.fabric.loom)
    id("erbium.minecraft-sources")
}

val game = parent!!.name.removePrefix("mc").replace('_', '.')
val loader = name
@Suppress("UNCHECKED_CAST")
val supportedGames = (rootProject.extra["modSeries"] as Map<String, List<String>>)[game] ?: listOf(game)
val gameRange = supportedGames.joinToString(",") { "[$it]" }
val newestGame = game == rootProject.extra["latestMinecraftGame"]
val properties = Properties().apply {
    rootProject.file("gradle/compatibility-targets.properties").inputStream().use { load(it) }
}
val loaderVersion = properties.getProperty(if (loader == "fabric") "fabric.runtime.loader.$game" else "fml.runtime.$loader.$game")
val mixin = MinecraftSourcesPlugin.target(project, MinecraftSourcesPlugin.load(project)).mixinConfigName()

repositories {
    maven("https://maven.minecraftforge.net/")
    maven("https://maven.neoforged.net/releases/")
}
dependencies {
    minecraft("com.mojang:minecraft:$game")
    compileOnly("org.spongepowered:mixin:0.8.7") { isTransitive = false }
    if (loader != "fabric") compileOnly("net.fabricmc:fabric-loader:${libs.versions.fabric.loader.get()}") { isTransitive = false }
    implementation(project(":api:common"))
    implementation(project(":engine:core"))
    when (loader) {
        "fabric" -> implementation("net.fabricmc:fabric-loader:${libs.versions.fabric.loader.get()}")
        "forge" -> compileOnly("net.minecraftforge:javafmllanguage:$loaderVersion") { isTransitive = false }
        "neoforge" -> { compileOnly("net.neoforged.fancymodloader:loader:${properties.getProperty("fml.loader.neoforge.$game")}") { isTransitive = false }; compileOnly("net.neoforged:mergetool:2.0.7:api") { isTransitive = false } }
    }
}

configurations.named("compileClasspath") { exclude(group = "net.fabricmc", module = "sponge-mixin") }

val metadataName = when (loader) {
    "fabric" -> "fabric.mod.json"
    "forge" -> "META-INF/mods.toml"
    else -> "META-INF/neoforge.mods.toml"
}
val metadata = if (loader == "fabric") {
    JsonOutput.prettyPrint(JsonOutput.toJson(mapOf(
        "schemaVersion" to 1, "id" to "erbium", "version" to version.toString(),
        "name" to "Erbium", "icon" to "assets/erbium/proprietary/icon.png", "environment" to "*", "license" to "MPL-2.0",
        "description" to "Make Minecraft adapt to your keyboard, not the other way around.",
        "authors" to listOf(mapOf("name" to "WJiangzhi", "contact" to mapOf("email" to "wanjiangzhi@outlook.com"))), "contributors" to listOf("Sodium"),
        "contact" to mapOf("homepage" to "https://er-gl.zct-studio.cn", "sources" to "https://github.com/ZCT-Studio/erbium", "issues" to "https://github.com/ZCT-Studio/erbium/issues"),
        "custom" to mapOf("modmenu" to mapOf("links" to mapOf(
            "modmenu.wiki" to "https://wiki.er.zct-studio.cn", "modmenu.github_releases" to "https://github.com/ZCT-Studio/erbium/releases", "modmenu.curseforge" to "https://www.curseforge.com/minecraft/mc-mods/erbium-ukm", "erbium.modmenu.modrinth" to "https://modrinth.com/project/erbium-ukm"
        ))),
        "entrypoints" to mapOf("client" to listOf("io.github.zct_studio.erbium.fabric.FabricEntrypoint")),
        "mixins" to listOf(mixin),
        "depends" to mapOf("minecraft" to (if (newestGame) ">=$game" else supportedGames), "fabricloader" to ">=0.14.0", "java" to ">=25")
    )))
} else buildString {
    val neo = loader == "neoforge"
    appendLine("modLoader=\"javafml\"")
    appendLine("loaderVersion=\"[1,)\"")
    appendLine("license=\"MPL-2.0\"")
    appendLine("issueTrackerURL=\"https://github.com/ZCT-Studio/erbium/issues\"")
    appendLine("[[mods]]")
    appendLine("modId=\"erbium\"")
    appendLine("version=\"${project.version}\"")
    appendLine("displayName=\"Erbium\"")
    appendLine("displayURL=\"https://er-gl.zct-studio.cn\"")
    appendLine("logoFile=\"assets/erbium/proprietary/banner.png\"")
    appendLine("description=\"Make Minecraft adapt to your keyboard, not the other way around.\"")
    appendLine("authors=\"WJiangzhi\"")
    appendLine("credits=\"Sodium\"")
    if (neo) {
        appendLine("bannerFile=\"assets/erbium/proprietary/banner.png\"")
        appendLine("iconFile=\"assets/erbium/proprietary/icon.png\"")
    }
    if (!neo) appendLine("displayTest=\"IGNORE_ALL_VERSION\"")
    for ((dependency, range) in listOf("minecraft" to (if (newestGame) "[$game,)" else gameRange), loader to "[1.0,)")) {
        appendLine("[[dependencies.erbium]]")
        appendLine("modId=\"$dependency\"")
        appendLine(if (neo) "type=\"required\"" else "mandatory=true")
        appendLine("versionRange=\"$range\"")
        appendLine("ordering=\"NONE\"")
        appendLine("side=\"BOTH\"")
    }
    if (neo) {
        appendLine("[[mixins]]")
        appendLine("config=\"$mixin\"")
    }
}
val descriptor = layout.buildDirectory.file("generated/metadata/$metadataName")
val generateLoaderMetadata = tasks.register("generateLoaderMetadata") {
    inputs.property("content", metadata)
    outputs.file(descriptor)
    doLast {
        val file = descriptor.get().asFile
        file.parentFile.mkdirs()
        file.writeText(metadata + "\n")
    }
}
val compatTables = rootProject.fileTree("compats/context") { include("**/*.json", "**/*.json5") }
tasks.processResources {
    val releaseBuild = providers.gradleProperty("erbiumRelease").orNull == "true"
    inputs.property("erbiumRelease", releaseBuild)
    if (!releaseBuild) exclude("erbium.release")
    from(compatTables) { into("assets/erbium/compats") }
    doLast {
        val index = destinationDir.resolve("assets/erbium/compats/index.txt")
        index.parentFile.mkdirs()
        index.writeText(compatTables.files.map { it.relativeTo(compatTables.dir).invariantSeparatorsPath }
            .sorted().joinToString("\n", postfix = "\n"))
    }
    inputs.property("erbiumVersion", project.version.toString())
    filesMatching("erbium.version") { expand(mapOf("erbiumVersion" to project.version.toString())) }
    from(generateLoaderMetadata) { into(metadataName.substringBeforeLast('/', "")) }
}

val productJar = tasks.named<Jar>("jar") {
    archiveBaseName.set("erbium-$loader$game")
    manifest.attributes("Automatic-Module-Name" to "io.github.zct_studio.erbium")
    if (loader == "forge") manifest.attributes("MixinConfigs" to mixin)
    from(rootProject.file("LICENSE.md")) { into("META-INF") }
    for (module in listOf(":api:common", ":engine:core")) {
        val runtime = project(module)
        evaluationDependsOn(module)
        from(runtime.extensions.getByType<SourceSetContainer>().named("main").map { it.output })
    }
}
PublishProductJar.register(project, "publishProduct", "mod", "erbium", "$loader$game", productJar.flatMap { it.archiveFile })

if (loader == "fabric" && game in listOf("26.1", "26.3")) {
    val acceptance = rootProject.layout.projectDirectory.dir("tests/server-bindings/fabric/src/main")
    val harnessClasses = layout.buildDirectory.dir("server-binding-acceptance/classes")
    val harnessJava = tasks.register<JavaCompile>("compileServerBindingAcceptance") {
        dependsOn(tasks.classes)
        source(acceptance.dir("java"))
        classpath = sourceSets.main.get().output + sourceSets.main.get().compileClasspath
        destinationDirectory.set(harnessClasses)
        javaCompiler.set(tasks.compileJava.flatMap { it.javaCompiler })
        options.release.set(25)
    }
    val harnessJar = tasks.register<Jar>("serverBindingAcceptanceJar") {
        archiveFileName.set("erbium-server-binding-acceptance.jar")
        destinationDirectory.set(layout.buildDirectory.dir("server-binding-acceptance"))
        from(harnessJava)
        from(acceptance.dir("resources"))
    }
    val acceptanceRoot = layout.buildDirectory.dir("server-binding-acceptance").get().asFile
    val acceptanceRun = acceptanceRoot.resolve("runs").resolve(UUID.randomUUID().toString())
    val dedicatedRoot = providers.gradleProperty("erbiumAcceptanceServerRoot").orNull?.let(::file)
    val dedicatedAddress = providers.gradleProperty("erbiumAcceptanceAddress").orNull
    if (dedicatedRoot != null) {
        loom.runs.create("dedicatedBindingAcceptance") {
            server()
            generateRunConfig.set(false)
            runDirectory.set(dedicatedRoot)
            programArg("nogui")
        }
        tasks.named<JavaExec>("runDedicatedBindingAcceptance") {
            dependsOn(harnessJar)
            systemProperty("fabric.addMods", harnessJar.flatMap { it.archiveFile }.get().asFile.absolutePath)
            systemProperty("erbium.serverBindingAcceptance", "true")
        }
    }
    loom.runs.create("serverBindingAcceptance") {
        client()
        generateRunConfig.set(false)
        runDirectory.set(acceptanceRun)
    }
    tasks.named<JavaExec>("runServerBindingAcceptance") {
        dependsOn(harnessJar)
        systemProperty("fabric.addMods", harnessJar.flatMap { it.archiveFile }.get().asFile.absolutePath)
        systemProperty("erbium.serverBindingAcceptance", "true")
        systemProperty("erbium.bukkitAcceptance", providers.gradleProperty("erbiumBukkitAcceptance").orElse("false").get())
        systemProperty("erbium.acceptanceKeepServer", providers.gradleProperty("erbiumAcceptanceKeepServer").orElse("false").get())
        if (dedicatedRoot != null && dedicatedAddress != null) {
            systemProperty("erbium.acceptanceServerRoot", dedicatedRoot.absolutePath)
            systemProperty("erbium.acceptanceAddress", dedicatedAddress)
        }
        doFirst {
            Files.deleteIfExists(acceptanceRoot.resolve("result.txt").toPath())
            Files.createDirectories(acceptanceRun.toPath())
            acceptanceRun.resolve("options.txt").writeText("onboardAccessibility:false\npauseOnLostFocus:false\n")
        }
        doLast {
            val result = acceptanceRun.resolve("acceptance-passed.txt")
            check(result.isFile) { "Erbium server binding acceptance did not finish. See ${acceptanceRun.resolve("logs/latest.log")}" }
            result.copyTo(acceptanceRoot.resolve("result.txt"), overwrite = true)
            project.delete(acceptanceRun)
        }
    }
}
