plugins { id("erbium.java17-library") }
dependencies {
    api(project(":api:common"))
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
tasks.compileJava {
    source(rootProject.file("build-logic/src/main/java/io/github/zct_studio/erbium/buildlogic/Json5.java"))
}
tasks.test {
    useJUnitPlatform()
    inputs.file(rootProject.file("compats/context/minecraft.json5"))
}
