import java.util.Properties
import java.util.UUID
import java.util.zip.ZipFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import io.github.zct_studio.erbium.buildlogic.PublishProductJar
import net.fabricmc.loom.LoomGradleExtension
import net.fabricmc.loom.task.RemapJarTask
import net.fabricmc.mappingio.MappingReader
import net.fabricmc.mappingio.MappingWriter
import net.fabricmc.mappingio.adapter.MappingDstNsReorder
import net.fabricmc.mappingio.adapter.MappingNsRenamer
import net.fabricmc.mappingio.adapter.MappingSourceNsSwitch
import net.fabricmc.mappingio.format.MappingFormat
import net.fabricmc.mappingio.tree.MemoryMappingTree
import net.fabricmc.tinyremapper.NonClassCopyMode
import net.fabricmc.tinyremapper.OutputConsumerPath
import net.fabricmc.tinyremapper.TinyRemapper
import net.fabricmc.tinyremapper.TinyUtils

plugins {
    alias(libs.plugins.fabric.remapping)
    id("erbium.minecraft-sources")
}

val game = parent!!.name.removePrefix("mc").replace('_', '.')
val loader = name
@Suppress("UNCHECKED_CAST")
val supportedGames = (rootProject.extra["modSeries"] as Map<String, List<String>>)[game] ?: listOf(game)
val gameRange = supportedGames.joinToString(",") { "[$it]" }
val forge = loader == "forge"
val fabric = loader == "fabric"
val versions = Properties().apply {
    rootProject.file("gradle/compatibility-targets.properties").inputStream().use { load(it) }
}
val loaderVersion = versions.getProperty(if (fabric) "fabric.runtime.loader.$game" else "fml.runtime.$loader.$game")
val mcpConfigVersion = if (forge) when (game) {
    "1.20" -> "1.20-20230608.053357"
    else -> null
} else null
val srgMappings = if (mcpConfigVersion != null) configurations.create("srgMappings") else null

repositories {
    maven("https://maven.minecraftforge.net/")
    maven("https://maven.neoforged.net/releases/")
}

java { toolchain.languageVersion.set(JavaLanguageVersion.of(21)) }

dependencies {
    minecraft("com.mojang:minecraft:$game")
    mappings(loom.officialMojangMappings())
    if (fabric) {
        modImplementation("net.fabricmc:fabric-loader:${libs.versions.fabric.loader.get()}")
    } else {
        compileOnly("org.spongepowered:mixin:0.8.7") { isTransitive = false }
        compileOnly("org.ow2.asm:asm-tree:9.7")
        compileOnly("net.fabricmc:fabric-loader:${libs.versions.fabric.loader.get()}")
        if (forge) {
            compileOnly("net.minecraftforge:javafmllanguage:$loaderVersion") { isTransitive = false }
            if (mcpConfigVersion != null) {
                srgMappings!!("de.oceanlabs.mcp:mcp_config:$mcpConfigVersion@zip")
                annotationProcessor("org.spongepowered:mixin:0.8.7:processor")
            }
        } else {
            compileOnly("net.neoforged.fancymodloader:loader:${versions.getProperty("fml.loader.neoforge.$game")}") { isTransitive = false }
            compileOnly("net.neoforged:mergetool:2.0.7:api") { isTransitive = false }
        }
    }
    implementation(project(":api:common"))
    implementation(project(":engine:core"))
}

val fmlDescriptor = if (fabric) null else layout.buildDirectory.file(
    if (forge) "generated/metadata/mods.toml" else "generated/metadata/neoforge.mods.toml"
)
val generateFmlMetadata = fmlDescriptor?.let { descriptor ->
    val metadata = buildString {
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
        if (forge) appendLine("displayTest=\"IGNORE_ALL_VERSION\"")
        for ((dependency, range) in listOf("minecraft" to gameRange, loader to "[1.0,)")) {
            appendLine("[[dependencies.erbium]]")
            appendLine("modId=\"$dependency\"")
            appendLine(if (forge) "mandatory=true" else "type=\"required\"")
            appendLine("versionRange=\"$range\"")
            appendLine("ordering=\"NONE\"")
            appendLine("side=\"BOTH\"")
        }
        if (!forge) {
            appendLine("[[mixins]]")
            appendLine("config=\"erbium.mixins.json\"")
        }
    }
    tasks.register("generateFmlMetadata") {
        inputs.property("content", metadata)
        outputs.file(descriptor)
        doLast {
            descriptor.get().asFile.apply {
                parentFile.mkdirs()
                writeText(metadata)
            }
        }
    }
}

tasks.processResources {
    val releaseBuild = providers.gradleProperty("erbiumRelease").orNull == "true"
    inputs.property("erbiumRelease", releaseBuild)
    if (!releaseBuild) exclude("erbium.release")
    if (fabric) {
        from(rootProject.file("platforms/fabric-legacy/src/main/resources/fabric.mod.json"))
    } else {
        from(requireNotNull(generateFmlMetadata)) { into("META-INF") }
    }
    filesMatching("pack.mcmeta") {
        val packFormat = when (game) {
            "1.20", "1.20.1" -> 15
            "1.21", "1.21.1" -> 34
            else -> 75
        }
        filter { _: String ->
            """{"pack":{"description":"Erbium resources","pack_format":$packFormat,"supported_formats":[15,999],"min_format":[15,0],"max_format":[999,0]}}"""
        }
    }
    filesMatching("erbium.mixins.json") {
        val preConfig = game == "1.20" || game == "1.20.1"
        val needsForgeRefmap = mcpConfigVersion != null
        if (preConfig || needsForgeRefmap) {
            filter { line: String ->
                var out = line
                if (preConfig) out = out.replace("\"CustomPayloadCodecMixin\", ", "")
                    .replace("\"ServerBindingConfigurationMixin\", ", "")
                    .replace("\"ServerBindingConnectionMixin\", ", "")
                if (needsForgeRefmap && out.contains("\"package\":")) {
                    out = out + "\n  \"refmap\": \"erbium.forge.refmap.json\","
                }
                out
            }
        }
    }
    val javaRelease = if (game == "1.20" || game == "1.20.1") "17" else "21"
    inputs.property("erbiumVersion", project.version.toString())
    inputs.property("minecraftVersion", supportedGames)
    inputs.property("loaderVersion", loaderVersion)
    inputs.property("javaVersion", javaRelease)
    filesMatching(listOf("fabric.mod.json", "erbium.version")) {
        expand("erbiumVersion" to project.version.toString(), "minecraftVersion" to supportedGames.joinToString(",") { "\"$it\"" }, "fabricLoaderVersion" to "0.14.0", "javaVersion" to javaRelease)
    }
    val tables = rootProject.fileTree("compats/context") { include("**/*.json", "**/*.json5") }
    from(tables) { into("assets/erbium/compats") }
    doLast {
        val index = destinationDir.resolve("assets/erbium/compats/index.txt")
        index.parentFile.mkdirs()
        index.writeText(tables.files.map { it.relativeTo(tables.dir).invariantSeparatorsPath }.sorted().joinToString("\n", postfix = "\n"))
    }
}

val srgTinyFile = layout.buildDirectory.file("srg/named-to-srg.tiny")
val srgSrgFile = layout.buildDirectory.file("srg/named-to-srg.srg")
val forgeRefmapFile = layout.buildDirectory.file("generated/refmap/erbium.forge.refmap.json")
val generateSrgMappings = if (mcpConfigVersion != null) {
    tasks.register("generateSrgMappings") {
        inputs.files(srgMappings!!)
        outputs.files(srgTinyFile, srgSrgFile)
        doLast {
            val tinyIn = LoomGradleExtension.get(project).mappingConfiguration.tinyMappings
            val merged = MemoryMappingTree()
            MappingReader.read(tinyIn, merged)
            val mcpZip = srgMappings.singleFile
            val joinedTsrg = layout.buildDirectory.file("srg/joined.tsrg").get().asFile.toPath()
            Files.createDirectories(joinedTsrg.parent)
            ZipFile(mcpZip).use { zip ->
                val entry = zip.getEntry("config/joined.tsrg") ?: error("Missing config/joined.tsrg in $mcpZip")
                zip.getInputStream(entry).use { Files.copy(it, joinedTsrg, StandardCopyOption.REPLACE_EXISTING) }
            }
            val srgTree = MemoryMappingTree()
            MappingReader.read(joinedTsrg, srgTree)
            val srcName = srgTree.srcNamespace ?: "obf"
            val dstName = srgTree.dstNamespaces.firstOrNull() ?: "srg"
            srgTree.accept(MappingNsRenamer(merged, mapOf(srcName to "official", dstName to "srg")))

            val switched = MemoryMappingTree()
            merged.accept(MappingSourceNsSwitch(switched, "named"))
            val srgIdx = switched.getNamespaceId("srg")
            require(srgIdx >= 0) { "Failed to merge SRG namespace for $game" }

            // Forge 1.17+ runtime uses Mojang class names with SRG field/method names.
            val packetListenerDisconnect = switched.getClass("net/minecraft/network/PacketListener")
                ?.getMethod("onDisconnect", "(Lnet/minecraft/network/chat/Component;)V")
                ?.getDstName(srgIdx)
            val disconnectOwners = setOf(
                "net/minecraft/client/multiplayer/ClientPacketListener",
                "net/minecraft/client/multiplayer/ClientCommonPacketListenerImpl",
                "net/minecraft/server/network/ServerGamePacketListenerImpl",
                "net/minecraft/server/network/ServerCommonPacketListenerImpl"
            )
            val cleanSrg = MemoryMappingTree()
            cleanSrg.visitNamespaces("named", listOf("srg"))
            for (cls in switched.classes) {
                val clsName = cls.srcName
                cleanSrg.visitClass(clsName)
                cleanSrg.visitDstName(net.fabricmc.mappingio.MappedElementKind.CLASS, 0, clsName)
                for (fld in cls.fields) {
                    val dst = fld.getDstName(srgIdx) ?: continue
                    if (dst == fld.srcName) continue
                    cleanSrg.visitField(fld.srcName, fld.srcDesc)
                    cleanSrg.visitDstName(net.fabricmc.mappingio.MappedElementKind.FIELD, 0, dst)
                }
                var hasDisconnect = false
                for (mth in cls.methods) {
                    val dst = mth.getDstName(srgIdx) ?: continue
                    if (dst == mth.srcName) continue
                    if (mth.srcName == "onDisconnect") hasDisconnect = true
                    cleanSrg.visitMethod(mth.srcName, mth.srcDesc)
                    cleanSrg.visitDstName(net.fabricmc.mappingio.MappedElementKind.METHOD, 0, dst)
                }
                if (!hasDisconnect && packetListenerDisconnect != null && clsName in disconnectOwners) {
                    cleanSrg.visitMethod("onDisconnect", "(Lnet/minecraft/network/chat/Component;)V")
                    cleanSrg.visitDstName(net.fabricmc.mappingio.MappedElementKind.METHOD, 0, packetListenerDisconnect)
                }
            }
            cleanSrg.visitEnd()

            val tinyOut = srgTinyFile.get().asFile.toPath()
            Files.createDirectories(tinyOut.parent)
            MappingWriter.create(tinyOut, MappingFormat.TINY_2_FILE).use { writer ->
                cleanSrg.accept(writer)
            }
            val srgOut = srgSrgFile.get().asFile.toPath()
            MappingWriter.create(srgOut, MappingFormat.SRG_FILE).use { writer ->
                cleanSrg.accept(writer)
            }
        }
    }
} else null

if (generateSrgMappings != null) {
    tasks.compileJava.configure {
        dependsOn(generateSrgMappings)
        doFirst {
            forgeRefmapFile.get().asFile.parentFile.mkdirs()
            options.compilerArgs.addAll(listOf(
                "-AreobfSrgFile=${srgSrgFile.get().asFile.absolutePath}",
                "-AoutRefMapFile=${forgeRefmapFile.get().asFile.absolutePath}",
                "-AdefaultObfuscationEnv=searge"
            ))
        }
    }
}

tasks.jar {
    archiveBaseName.set("erbium-${loader}$game")
    manifest.attributes("Automatic-Module-Name" to "io.github.zct_studio.erbium")
    if (forge) manifest.attributes("MixinConfigs" to "erbium.mixins.json")
    if (generateSrgMappings != null) {
        dependsOn(tasks.compileJava)
        from(forgeRefmapFile)
    }
    from(rootProject.file("LICENSE.md")) { into("META-INF") }
    for (path in listOf(":api:common", ":engine:core")) {
        evaluationDependsOn(path)
        from(project(path).extensions.getByType<SourceSetContainer>().named("main").map { it.output })
    }
}

val remapForgeSrgJar = if (generateSrgMappings != null) {
    val outFile = layout.buildDirectory.file("libs/erbium-forge$game-srg.jar")
    tasks.register("remapForgeSrgJar") {
        dependsOn(tasks.jar, generateSrgMappings)
        inputs.file(tasks.jar.flatMap { it.archiveFile })
        inputs.file(srgTinyFile)
        outputs.file(outFile)
        doLast {
            val inputPath = tasks.jar.get().archiveFile.get().asFile.toPath()
            val outputPath = outFile.get().asFile.toPath()
            Files.deleteIfExists(outputPath)
            val remapper = TinyRemapper.newRemapper()
                .withMappings(TinyUtils.createTinyMappingProvider(srgTinyFile.get().asFile.toPath(), "named", "srg"))
                .extension(net.fabricmc.tinyremapper.extension.mixin.MixinExtension())
                .renameInvalidLocals(false)
                .rebuildSourceFilenames(false)
                .build()
            try {
                OutputConsumerPath.Builder(outputPath).build().use { consumer ->
                    consumer.addNonClassFiles(inputPath, NonClassCopyMode.FIX_META_INF, remapper)
                    remapper.readInputs(inputPath)
                    val cp = sourceSets.main.get().compileClasspath.files.filter { it.exists() }.map { it.toPath() }
                    remapper.readClassPath(*cp.toTypedArray())
                    remapper.apply(consumer)
                }
            } finally {
                remapper.finish()
            }
        }
    }
} else null

val product = when {
    fabric -> tasks.named<RemapJarTask>("remapJar").flatMap { it.archiveFile }
    remapForgeSrgJar != null -> remapForgeSrgJar.map { layout.buildDirectory.file("libs/erbium-forge$game-srg.jar").get() }
    else -> tasks.jar.flatMap { it.archiveFile }
}
PublishProductJar.register(project, "publishProduct", "mod", "erbium", "${loader}$game", product)

if (fabric) {
    val acceptance = rootProject.layout.projectDirectory.dir("tests/server-bindings/fabric/src/main")
    val harnessClasses = layout.buildDirectory.dir("server-binding-acceptance/classes")
    val harnessSources = tasks.register<Sync>("generateLegacyAcceptanceSources") {
        from(acceptance.dir("java"))
        into(layout.buildDirectory.dir("server-binding-acceptance/sources"))
        filter { line: String ->
            line.replace("LevelSettings.DifficultySettings.DEFAULT,",
                "false, net.minecraft.world.Difficulty.NORMAL,")
                .replace("false, WorldDataConfiguration.DEFAULT), WorldOptions",
                    "false, new net.minecraft.world.level.gamerules.GameRules(net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS), WorldDataConfiguration.DEFAULT), WorldOptions")
        }
    }
    val harnessJava = tasks.register<JavaCompile>("compileServerBindingAcceptance") {
        dependsOn(tasks.classes)
        source(harnessSources)
        classpath = sourceSets.main.get().output + sourceSets.main.get().compileClasspath
        destinationDirectory.set(harnessClasses)
        javaCompiler.set(tasks.compileJava.flatMap { it.javaCompiler })
        options.release.set(21)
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
