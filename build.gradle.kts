import io.github.zct_studio.erbium.buildlogic.ActivateTarget
import io.github.zct_studio.erbium.buildlogic.BuildTargets
import io.github.zct_studio.erbium.buildlogic.Json5
import io.github.zct_studio.erbium.buildlogic.LayerResolver
import io.github.zct_studio.erbium.buildlogic.ConditionalProcessor

plugins {
    base
    id("erbium.java17-library") apply false
    id("io.github.pacifistmc.forgix") version "2.0.0" apply false
}

val components = Json5.parseObject(file(";lists/version.json5").readText(), true)
fun componentVersion(component: String) = requireNotNull((components.getValue(component) as Map<*, *>)["version"]).toString()

allprojects {
    group = "io.github.zct_studio.erbium"
    version = componentVersion(if (path == ":platforms:bukkit") "plugin" else "mod")
    tasks.withType<AbstractArchiveTask>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }
}

val targets = BuildTargets.load(rootDir.toPath(), file("gradle/compatibility-targets.properties").toPath())

@Suppress("UNCHECKED_CAST")
val modSeries = gradle.extensions.extraProperties["modSeries"] as Map<String, List<String>>
extra["modSeries"] = modSeries
val patchBases = modSeries.flatMap { (base, versions) -> versions.drop(1).map { it to base } }.toMap()

val bukkitFamily = setOf("bukkit", "spigot", "paper", "purpur", "folia")
fun normalizeLoader(loader: String) = when (loader.lowercase()) {
    "quilt" -> "fabric"
    in bukkitFamily -> "bukkit"
    else -> loader.lowercase()
}

val compatibility = java.util.Properties().apply {
    file("gradle/compatibility-targets.properties").inputStream().use { load(it) }
}
val targetWrapper = if (System.getProperty("os.name").startsWith("Windows")) "./gradlew.bat" else "./gradlew"
for (target in project(":targets").childProjects.values) {
    val game = target.name
    val loaders = listOf("fabric", "forge", "neoforge").filter {
        game !in patchBases && compatibility.containsKey(if (it == "fabric") "fabric.runtime.loader.$game" else "fml.runtime.$it.$game")
    } + listOf("bukkit").filter { compatibility.containsKey("bukkit.runtime.$game") }
    if (game == "1.20.1") {
        target.tasks.register("neoforge") {
            group = "build"
            dependsOn(":targets:1.20:forge")
        }
    }
    val aliases = buildMap {
        if ("fabric" in loaders) put("quilt", "fabric")
    }
    for ((alias, loader) in aliases) {
        target.tasks.register(alias) {
            group = "build"
            description = "Builds Erbium for Minecraft $game on $alias using the $loader target"
            dependsOn(loader)
        }
    }
    for (loader in loaders) {
        target.tasks.register<Exec>(loader) {
            group = "build"
            description = "Builds Erbium for Minecraft $game on $loader"
            workingDir = rootDir
            commandLine(targetWrapper, "-PgameVersion=$game", "-Ploaders=$loader", "buildProducts")
        }
        if (loader == "bukkit") continue
        target.tasks.register<ActivateTarget>("activate${loader.replaceFirstChar { it.uppercase() }}") {
            group = "ide"
            description = "Selects $loader on Minecraft $game for the IDE"
            this.game.set(game)
            this.loader.set(loader)
            rootDirectory.set(rootProject.layout.projectDirectory)
        }
    }
}

val gameOrder = compareBy<String>({ it.substringBefore('.').toInt() }, { it.split('.')[1].toInt() },
    { it.split('.').getOrNull(2)?.toInt() ?: 0 })
val latestGame = targets.targets().values.filter { it.loader() != "bukkit" }.map { it.game() }.maxWithOrNull(gameOrder)
    ?: error("No Minecraft build targets")
extra.set("latestMinecraftGame", latestGame)

val releaseCatalog = Json5.parseObject(file(";lists/release.json5").readText(), true)
val platformGroups = releaseCatalog.getValue("platformGroups") as Map<*, *>
fun expandPlatforms(names: List<*>): List<String> = names.flatMap { name ->
    val group = platformGroups[name] as? List<*>
    if (group == null) listOf(name.toString()) else expandPlatforms(group)
}
for (entry in releaseCatalog.getValue("merges") as List<*>) {
    val pkg = entry as Map<*, *>
    val games = (pkg["games"] as List<*>).map { it.toString() }.sortedWith(gameOrder)
    val loaders = expandPlatforms(pkg["loaders"] as List<*>)
        .map(::normalizeLoader).distinct()
    val name = when {
        loaders.size == 1 -> loaders.single()
        "fabric" in loaders -> "universal"
        else -> "fml"
    }
    if (games.size == 1 && loaders.size == 1) continue
    val target = project(":targets:${games.first()}")
    val groupLoaders = if (name == "universal" && loaders.containsAll(listOf("forge", "neoforge"))) {
        mapOf(name to loaders, "fml" to listOf("forge", "neoforge"))
    } else mapOf(name to loaders)
    for ((kind, selected) in groupLoaders) {
        val taskName = if (games.size > 1 && selected.size == 1) "${kind}Merged" else kind
        target.tasks.register<Exec>(taskName) {
            group = "build"
            description = "Builds the $kind JAR for Minecraft ${games.joinToString(", ")}"
            workingDir = rootDir
            commandLine(targetWrapper, "-PgameVersion=${games.joinToString(",")}",
                "-Ploaders=${selected.joinToString(",")}", "mergeJars")
        }
    }
}

val localTarget = java.util.Properties().apply {
    val file = rootProject.file("gradle/local-target.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}
val buildGames = providers.gradleProperty("gameVersion").orElse(localTarget.getProperty("gameVersion", ""))
val buildLoaders = providers.gradleProperty("loaders").orElse(localTarget.getProperty("loaders", ""))
val selectedGames = buildGames.get().split(',').map(String::trim).filter(String::isNotEmpty)
val selectedLoaders = buildLoaders.get().split(',').map(String::trim).filter(String::isNotEmpty)
    .map(::normalizeLoader).distinct().ifEmpty {
        listOf("fabric", "forge", "neoforge").filter { loader ->
            selectedGames.all { game ->
                compatibility.containsKey(if (loader == "fabric") "fabric.runtime.loader.$game" else "fml.runtime.$loader.$game")
            }
        }
    }

val mergeInputs = gradle.startParameter.taskNames.any { it.substringAfterLast(':') == "mergeJars" }
val productRoot = if (mergeInputs) {
    val component = if (selectedLoaders == listOf("bukkit")) "plugin" else "mod"
    "build/merge-inputs/${componentVersion(component)}"
} else "build_product"
extra["productRoot"] = productRoot

val buildProducts = tasks.register("buildProducts") {
    group = "build"
    doFirst {
        val hasModTarget = project.subprojects.any { it.path.startsWith(":app:") && it.childProjects.isEmpty() }
        val hasBukkitTarget = "bukkit" in selectedLoaders && selectedGames.isNotEmpty()
        require(hasModTarget || hasBukkitTarget) {
            "Select Minecraft and loaders with -PgameVersion and -Ploaders"
        }
    }
}

if ("bukkit" in selectedLoaders && selectedGames.isNotEmpty()) {
    evaluationDependsOn(":platforms:bukkit")
    val bukkitJar = project(":platforms:bukkit").tasks.named<Jar>("jar")
    for (game in selectedGames) {
        val safeGame = game.replace('.', '_')
        val publishBukkit = tasks.register<Copy>("publishBukkit_$safeGame") {
            group = "build"
            description = "Publishes the Erbium Bukkit-family plugin JAR for Minecraft $game"
            dependsOn(bukkitJar)
            from(bukkitJar.flatMap { it.archiveFile })
            into(layout.projectDirectory.dir("$productRoot/plugin"))
            rename { "erbium-v${project(":platforms:bukkit").version}+bukkit$game.jar" }
        }
        buildProducts.configure { dependsOn(publishBukkit) }
    }
}

tasks.register<ActivateTarget>("activateTarget") {
    group = "ide"
    game.set(providers.gradleProperty("gameVersion").map { patchBases[it] ?: it })
    loader.set(providers.gradleProperty("loaders").map { if (it == "quilt") "fabric" else it })
    rootDirectory.set(layout.projectDirectory)
}

val checkTargetSources = tasks.register("checkTargetSources") {
    group = "verification"
    doLast {
        for (target in targets.targets().values) {
            val resolved = LayerResolver.resolve(targets, target)
            val issues = resolved.warnings() + resolved.javaFiles().values.flatMap { source ->
                ConditionalProcessor.validate(source.toFile().readText()).map { "$source: $it" }
            }
            require(issues.isEmpty()) { issues.joinToString("\n") }
        }
    }
}

tasks.check {
    dependsOn(checkTargetSources, ":api:common:check", ":engine:core:check", ":platforms:bukkit:check")
}

val isBukkitPackage = selectedLoaders == listOf("bukkit")
val defaultPackageDir = if (isBukkitPackage) "build_product/plugin" else "build_product/mod"
val packageDirectory = providers.gradleProperty("packageOutput").orElse(defaultPackageDir)
if (selectedGames.isNotEmpty() && selectedGames.all { it.startsWith("1.") } && "fabric" in selectedLoaders && selectedLoaders.size > 1) {
    extra.set("forgixGames", selectedGames.sortedWith(gameOrder))
    extra.set("forgixLoaders", selectedLoaders)
    extra.set("packageDirectory", packageDirectory.get())
    apply(from = "gradle/merge-jars.gradle")
} else tasks.register<Exec>("mergeJars") {
    group = "build"
    description = "Builds selected targets and packages identical runtime implementations into one JAR"
    dependsOn("buildProducts")
    val python = if (System.getProperty("os.name").startsWith("Windows")) listOf("py", "-3") else listOf("python3")
    commandLine(python + listOf("-B", ".github/scripts/package_mod.py",
        "--inputs", "$productRoot/" + if (isBukkitPackage) "plugin" else "mod",
        "--games", selectedGames.joinToString(","),
        "--loaders", selectedLoaders.joinToString(","),
        "--output", packageDirectory.get(),
        "--latest", latestGame))
}

tasks.register<Copy>("buildBukkit") {
    group = "build"
    description = "Builds the Erbium Bukkit plugin distribution"
    evaluationDependsOn(":platforms:bukkit")
    val bukkitJar = project(":platforms:bukkit").tasks.named<Jar>("jar")
    dependsOn(bukkitJar)
    from(bukkitJar.flatMap { it.archiveFile })
    into(layout.projectDirectory.dir("build_product/plugin"))
}

apply(from = "gradle/changelog.gradle")
