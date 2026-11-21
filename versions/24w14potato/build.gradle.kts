plugins {
    id("net.fabricmc.fabric-loom-remap") version "1.19-SNAPSHOT"
    java
}

version = "1.0.0"
group = "dev.liquidmusic"
base { archivesName.set("liquid-music-24w14potato") }

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
}

val lm = rootDir.parentFile.parentFile

dependencies {
    minecraft("com.mojang:minecraft:24w14potato")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:0.20.1")
    modImplementation("net.fabricmc.fabric-api:fabric-api:0.96.14+24w14potato")
    implementation(files(lm.resolve("libs/jorbis.jar")))
    implementation(files(lm.resolve("libs/jlayer.jar")))
}

sourceSets {
    main {
        java.setSrcDirs(listOf(
            lm.resolve("core/src/main/java"),
            lm.resolve("platform/mc-shared/src/main/java"),
            lm.resolve("platform/client-shared/src/main/java"),
            lm.resolve("platform/mc-shared-gfx/src/main/java"),
            lm.resolve("platform/classic/src/main/java"),
            lm.resolve("platform/hud-legacy/src/main/java")
        ))
        resources.setSrcDirs(listOf(rootDir.resolve("src/main/resources")))
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
}

tasks.withType<Jar>().configureEach {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(zipTree(lm.resolve("libs/jorbis.jar")))
    from(zipTree(lm.resolve("libs/jlayer.jar")))
    exclude("META-INF/MANIFEST.MF", "META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
}
