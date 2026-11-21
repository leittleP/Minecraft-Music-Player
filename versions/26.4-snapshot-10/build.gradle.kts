plugins {
    id("net.fabricmc.fabric-loom") version "1.19-SNAPSHOT"
    java
}

version = "1.0.0"
group = "dev.liquidmusic"
base { archivesName.set("liquid-music-26.4-snapshot-10") }

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
}

val lm = rootDir.parentFile.parentFile

dependencies {
    minecraft("com.mojang:minecraft:26.4-snapshot-10")
    implementation("net.fabricmc:fabric-loader:0.20.1")
    implementation("net.fabricmc.fabric-api:fabric-api:0.166.4+26.4")
    implementation(files(lm.resolve("libs/jorbis.jar")))
    implementation(files(lm.resolve("libs/jlayer.jar")))
}

sourceSets {
    main {
        java.setSrcDirs(listOf(
            lm.resolve("core/src/main/java"),
            lm.resolve("platform/mc-shared/src/main/java"),
            lm.resolve("platform/v26-shared/src/main/java"),
            lm.resolve("platform/v264/src/main/java")
        ))
        resources.setSrcDirs(listOf(rootDir.resolve("src/main/resources")))
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(25)
}

tasks.withType<Jar>().configureEach {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(zipTree(lm.resolve("libs/jorbis.jar")))
    from(zipTree(lm.resolve("libs/jlayer.jar")))
    exclude("META-INF/MANIFEST.MF", "META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
}
