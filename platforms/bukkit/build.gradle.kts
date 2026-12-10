import java.util.Properties

plugins { id("erbium.java17-library") }

val compatibility = Properties().apply {
    rootProject.file("gradle/compatibility-targets.properties").inputStream().use { load(it) }
}
val bukkitApiVersion = compatibility.getProperty("bukkit.api.version")
    ?: "1.21.11-R0.1-20260511.115010-91"
val bukkitPluginApiVersion = compatibility.getProperty("bukkit.plugin.apiVersion") ?: "1.20"

repositories { maven("https://repo.papermc.io/repository/maven-public/") }

dependencies {
    compileOnly("io.papermc.paper:paper-api:$bukkitApiVersion")
    implementation(project(":engine:core"))
    testImplementation("io.papermc.paper:paper-api:$bukkitApiVersion")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java { toolchain.languageVersion.set(JavaLanguageVersion.of(21)) }
tasks.compileJava { options.release.set(17) }
tasks.compileTestJava { options.release.set(21) }

// The compiler reads the host API at Java 21 while emitting Java 17 bytecode for the plugin.
configurations.compileClasspath {
    attributes.attribute(org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 21)
}
configurations.testCompileClasspath {
    attributes.attribute(org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 21)
}
configurations.testRuntimeClasspath {
    attributes.attribute(org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 21)
}

tasks.test {
    useJUnitPlatform()
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
}

tasks.processResources {
    inputs.property("version", project.version.toString())
    inputs.property("apiVersion", bukkitPluginApiVersion)
    filesMatching("plugin.yml") {
        expand(
            "version" to project.version,
            "apiVersion" to bukkitPluginApiVersion,
        )
    }
    from(rootProject.file("platforms/minecraft/src/main/resources/assets/erbium")) {
        include("LICENSE", "proprietary/icon.png")
        into("assets/erbium")
    }
}

tasks.jar {
    archiveFileName.set("erbium-v${project.version}+bukkit.jar")
    destinationDirectory.set(layout.buildDirectory.dir("libs"))
    manifest {
        attributes("Automatic-Module-Name" to "io.github.zct_studio.erbium")
    }
    from(rootProject.file("LICENSE")) { into("META-INF") }
    for (path in listOf(":api:common", ":engine:core")) {
        evaluationDependsOn(path)
        from(project(path).extensions.getByType<SourceSetContainer>().named("main").map { it.output })
    }
}
