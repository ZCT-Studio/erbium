import java.util.Properties

pluginManagement {
    includeBuild("build-logic")
    repositories {
        maven("https://maven.fabricmc.net/")
        gradlePluginPortal()
        mavenCentral()
    }
    resolutionStrategy.eachPlugin {
        if (requested.id.id in setOf("net.fabricmc.fabric-loom", "net.fabricmc.fabric-loom-remap")) {
            useModule("net.fabricmc:fabric-loom:${requested.version}")
        }
    }
}
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.minecraftforge.net/")
        maven("https://maven.neoforged.net/releases/")
        maven("https://libraries.minecraft.net/")
    }
}

rootProject.name = "Erbium"
include(":api:common", ":engine:core", ":platforms:bukkit")

val compatibility = Properties().apply {
    file("gradle/compatibility-targets.properties").inputStream().use { load(it) }
}
val targetDirectory = file(".gradle/build-targets").apply { mkdirs() }
include(":targets")
project(":targets").projectDir = targetDirectory
val targetVersions = Regex("(?:fabric\\.runtime\\.loader|fml\\.runtime\\.(?:forge|neoforge)|bukkit\\.runtime)\\.(.+)")
for (game in compatibility.stringPropertyNames().mapNotNull { targetVersions.matchEntire(it)?.groupValues?.get(1) }.toSortedSet()) {
    val path = ":targets:$game"
    include(path)
    project(path).projectDir = targetDirectory.resolve(game).apply { mkdirs() }
}

val local = Properties().apply {
    val file = file("gradle/local-target.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}
fun selected(property: String) = (providers.gradleProperty(property).orNull ?: local.getProperty(property)).orEmpty()
    .split(',').map(String::trim).filter(String::isNotEmpty).distinct()

val bukkitFamily = setOf("bukkit", "spigot", "paper", "purpur", "folia")
fun normalizeLoader(loader: String) = when (loader.lowercase()) {
    "quilt" -> "fabric"
    in bukkitFamily -> "bukkit"
    else -> loader.lowercase()
}

val modSeries = Properties().apply {
    file("gradle/mod-series.properties").inputStream().use { load(it) }
}.entries.associate { it.key.toString() to it.value.toString().split(',') }
gradle.extensions.extraProperties["modSeries"] = modSeries
val bases = modSeries.flatMap { (base, versions) -> versions.map { it to base } }.toMap()
val games = selected("gameVersion")
val loaders = selected("loaders").map(::normalizeLoader).distinct()
require(games.isNotEmpty() || loaders.isEmpty()) { "Specify gameVersion when selecting loaders" }
for (game in games.map { if (loaders == listOf("bukkit")) it else bases[it] ?: it }.distinct()) {
    require(game.matches(Regex("[0-9]+(\\.[0-9]+)+"))) { "Invalid game version: $game" }
    val node = "mc" + game.replace('.', '_')
    val selectedLoaders = loaders.ifEmpty {
        listOf("fabric", "forge", "neoforge").filter { loader ->
            compatibility.containsKey(if (loader == "fabric") "fabric.runtime.loader.$game" else "fml.runtime.$loader.$game")
        }
    }
    for (loader in selectedLoaders) {
        require(loader in listOf("fabric", "forge", "neoforge", "bukkit")) { "Unknown loader: $loader" }
        val available = when (loader) {
            "fabric" -> compatibility.containsKey("fabric.runtime.loader.$game")
            "bukkit" -> compatibility.containsKey("bukkit.runtime.$game")
            else -> compatibility.containsKey("fml.runtime.$loader.$game")
        }
        require(available) { "Unsupported build target: $loader@$game" }
        if (loader == "bukkit") continue
        val gameDirectory = file("app/$node").apply { mkdirs() }
        val path = ":app:$node:$loader"
        include(path)
        project(path).projectDir = gameDirectory.resolve(loader).apply { mkdirs() }
        project(path).buildFileName = if (game.startsWith("1.")) "../../../platforms/minecraft/legacy-1.21.gradle.kts" else "../../../platforms/minecraft/26.gradle.kts"
    }
}

