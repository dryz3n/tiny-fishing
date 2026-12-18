import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import java.util.jar.JarFile

plugins {
    java
}

group = "com.tinyfishing"
version = "1.1.0"

val userHome = System.getProperty("user.home")
val hytaleDir = when {
    System.getProperty("os.name").startsWith("Windows") -> "${System.getenv("APPDATA")}/Hytale"
    System.getProperty("os.name").startsWith("Mac") -> "$userHome/Library/Application Support/Hytale"
    else -> "${System.getenv("XDG_DATA_HOME") ?: "$userHome/.local/share"}/Hytale"
}

val hytaleServerJar = file(
    System.getProperty("hytale.server.jar")
        ?: "$hytaleDir/install/release/package/game/latest/Server/HytaleServer.jar"
)

val hytaleSaveModsDir = file(
    System.getProperty("hytale.save.mods.dir")
        ?: "$hytaleDir/UserData/Saves/TestWorld/mods"
)

fun readHytaleServerVersion(serverJar: File): String {
    require(serverJar.exists()) {
        "Missing Hytale server jar at $serverJar. Set -Dhytale.server.jar=/path/to/HytaleServer.jar"
    }

    JarFile(serverJar).use { jar ->
        return jar.manifest.mainAttributes.getValue("Implementation-Version")
            ?: error("Missing Hytale server version in $serverJar")
    }
}

val hytaleServerVersion = readHytaleServerVersion(hytaleServerJar)

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
}

dependencies {
    compileOnly(files(hytaleServerJar))
    testImplementation(files(hytaleServerJar))
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.processResources {
    val releaseVersion = project.version.toString()
    inputs.property("version", releaseVersion)
    inputs.property("serverVersion", hytaleServerVersion)
    filesMatching("manifest.json") {
        expand(
            "version" to releaseVersion,
            "serverVersion" to hytaleServerVersion
        )
    }
}

tasks.test {
    useJUnitPlatform()
    systemProperty("hytale.server.version", hytaleServerVersion)
    val assets = file(System.getProperty("hytale.assets")
        ?: hytaleServerJar.parentFile.parentFile.resolve("Assets.zip").absolutePath)
    if (assets.isFile) {
        systemProperty("hytale.assets", assets.absolutePath)
        inputs.property("assetsModified", assets.lastModified())
    }
    systemProperty("java.util.logging.manager", "com.hypixel.hytale.logger.backend.HytaleLogManager")
    testLogging {
        exceptionFormat = TestExceptionFormat.FULL
    }
}

tasks.jar {
    archiveBaseName.set("tiny-fishing")
    archiveVersion.set(project.version.toString())
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.register<Copy>("deployToHytaleSaveMods") {
    dependsOn(tasks.jar)
    val jarTask = tasks.jar.get()
    val targetArchiveName = jarTask.archiveFileName.get()
    val existingTinyFishingJars = hytaleSaveModsDir.listFiles { _, name ->
        name.startsWith("tiny-fishing-") && name.endsWith(".jar") && name != targetArchiveName
    } ?: emptyArray()
    doFirst {
        require(hytaleServerJar.exists()) {
            "Missing Hytale server jar: ${hytaleServerJar.absolutePath}"
        }
        if (!hytaleSaveModsDir.exists()) {
            hytaleSaveModsDir.mkdirs()
        }
        existingTinyFishingJars.forEach { existingJar ->
            if (existingJar.exists()) {
                existingJar.delete()
            }
        }
    }
    from(jarTask.archiveFile)
    into(hytaleSaveModsDir)
}
