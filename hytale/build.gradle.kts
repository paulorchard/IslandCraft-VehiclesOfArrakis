plugins {
    java
}

group = "com.paulorchard.islandcraft"
version = "0.1.0"

// Compile against the server jar the installed game runs, so the build always matches
// the game on this machine (Hytale changes internals between releases).
// Override with -PhytaleServerJar=<path>.
val appData: String = System.getenv("APPDATA") ?: ""
val hytaleGame = "$appData/Hytale/install/release/package/game/latest"
val hytaleServerJar = (findProperty("hytaleServerJar") as String?) ?: "$hytaleGame/Server/HytaleServer.jar"
val modsDir = file("$appData/Hytale/UserData/Mods")

repositories {
    mavenCentral()
}

dependencies {
    compileOnly(files(hytaleServerJar))
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

// The version is set once, above; manifest.json takes it from here.
tasks.processResources {
    val modVersion = project.version.toString()
    inputs.property("version", modVersion)
    filesMatching("manifest.json") {
        expand("version" to modVersion)
    }
}

tasks.jar {
    archiveBaseName.set("IslandCraft-VehiclesOfArrakis")
}

tasks.register<Copy>("deployMod") {
    group = "hytale"
    description = "Copies the built jar into the Hytale Mods folder, replacing any earlier build of this mod."
    from(tasks.jar)
    into(modsDir)
    doFirst {
        delete(fileTree(modsDir) { include("IslandCraft-VehiclesOfArrakis-*.jar") })
    }
}
