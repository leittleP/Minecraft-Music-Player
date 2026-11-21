#!/usr/bin/env python3
"""生成各 Minecraft 版本的独立 Gradle 工程（共享源码目录）。"""
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

# id, mc, fabric-api, java, family, hud, loom, mc predicate
MATRIX = [
    ("1.20.1", "1.20.1", "0.92.12+1.20.1", 17, "legacy1201", "hud-legacy", "remap", "~1.20.1"),
    ("1.20.4", "1.20.4", "0.97.3+1.20.4", 17, "classic", "hud-legacy", "remap", "~1.20.4"),
    ("1.20.6", "1.20.6", "0.100.8+1.20.6", 21, "classic", "hud-legacy", "remap", "~1.20.6"),
    ("1.21.1", "1.21.1", "0.116.18+1.21.1", 21, "classic", "hud-modern", "remap", "~1.21.1"),
    ("1.21.4", "1.21.4", "0.119.4+1.21.4", 21, "classic", "hud-modern", "remap", "~1.21.4"),
    ("1.21.5", "1.21.5", "0.128.2+1.21.5", 21, "classic", "hud-modern", "remap", "~1.21.5"),
    ("1.21.8", "1.21.8", "0.136.1+1.21.8", 21, "classic", "hud-modern", "remap", "~1.21.8"),
    ("1.21.11", "1.21.11", "0.141.6+1.21.11", 21, "modern11", "hud-modern", "remap", "~1.21.11"),
    ("26.1.2", "26.1.2", "0.155.3+26.1.2", 25, "v26", None, "plain", "*"),
    ("26.3", "26.3", "0.166.2+26.3", 25, "v26", None, "plain", "*"),
    ("26.4-snapshot-10", "26.4-snapshot-10", "0.166.4+26.4", 25, "v264", None, "plain", "*"),
    ("24w14potato", "24w14potato", "0.96.14+24w14potato", 21, "classic", "hud-legacy", "remap", "*"),
    ("25w14craftmine", "25w14craftmine", "0.119.10+25w14craftmine", 21, "classic", "hud-modern", "remap", "*"),
    ("26w14a", "26w14a", "0.145.2+26w14a", 25, "v26", None, "plain", "*"),
]

FAMILY_DIRS = {
    "legacy1201": ["platform/mc-shared-gfx", "platform/legacy1201"],
    "classic": ["platform/mc-shared-gfx", "platform/classic"],
    "modern11": ["platform/mc-shared-gfx", "platform/modern11"],
    "v26": ["platform/v26-shared", "platform/v26"],
    "v264": ["platform/v26-shared", "platform/v264"],
}

SETTINGS = """pluginManagement {{
    repositories {{
        maven("https://maven.fabricmc.net/")
        maven("https://maven.fabricmc.net/releases")
        gradlePluginPortal()
        mavenCentral()
    }}
}}

rootProject.name = "lm-{id}"
"""


def build_gradle(mc, api, java, family, hud, loom, mod_id):
    plugin = "net.fabricmc.fabric-loom-remap" if loom == "remap" else "net.fabricmc.fabric-loom"
    dep_kind = "modImplementation" if loom == "remap" else "implementation"
    dirs = ["core", "platform/mc-shared", "platform/client-shared"] if family not in ("v26", "v264") else ["core", "platform/mc-shared"]
    dirs += FAMILY_DIRS[family]
    if hud:
        dirs.append("platform/" + hud)
    src = ",\n            ".join('lm.resolve("%s/src/main/java")' % d for d in dirs)
    mappings = '    mappings(loom.officialMojangMappings())\n' if loom == "remap" else ""
    return """plugins {{
    id("{plugin}") version "1.19-SNAPSHOT"
    java
}}

version = "1.0.0"
group = "dev.liquidmusic"
base {{ archivesName.set("liquid-music-{mod_id}") }}

repositories {{
    mavenCentral()
    maven("https://maven.fabricmc.net/")
}}

val lm = rootDir.parentFile.parentFile

dependencies {{
    minecraft("com.mojang:minecraft:{mc}")
{mappings}    {dep_kind}("net.fabricmc:fabric-loader:0.20.1")
    {dep_kind}("net.fabricmc.fabric-api:fabric-api:{api}")
    implementation(files(lm.resolve("libs/jorbis.jar")))
    implementation(files(lm.resolve("libs/jlayer.jar")))
}}

sourceSets {{
    main {{
        java.setSrcDirs(listOf(
            {src}
        ))
        resources.setSrcDirs(listOf(rootDir.resolve("src/main/resources")))
    }}
}}

java {{
    toolchain {{
        languageVersion.set(JavaLanguageVersion.of({java}))
    }}
}}

tasks.withType<JavaCompile>().configureEach {{
    options.release.set({java})
}}

tasks.withType<Jar>().configureEach {{
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(zipTree(lm.resolve("libs/jorbis.jar")))
    from(zipTree(lm.resolve("libs/jlayer.jar")))
    exclude("META-INF/MANIFEST.MF", "META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
}}
""".format(plugin=plugin, mod_id=mod_id, mc=mc, mappings=mappings, dep_kind=dep_kind,
           api=api, src=src, java=java)


def mod_json(mc_pred, java, mod_id):
    return """{{
  "schemaVersion": 1,
  "id": "liquid_music",
  "version": "1.0.0",
  "name": "Liquid Music",
  "description": "液态玻璃风格的全指令音乐播放器：支持游戏内置音乐、本地文件与在线链接。零按键占用。",
  "authors": ["Liquid Music"],
  "license": "MIT",
  "environment": "client",
  "entrypoints": {{
    "client": ["dev.liquidmusic.mc.LiquidMusicClient"]
  }},
  "depends": {{
    "fabricloader": ">=0.15.0",
    "minecraft": "{mc}",
    "java": ">={java}",
    "fabric-api": "*"
  }}
}}
""".format(mc=mc_pred, java=java)


def main():
    for mid, mc, api, java, family, hud, loom, pred in MATRIX:
        base = os.path.join(ROOT, "versions", mid)
        res = os.path.join(base, "src", "main", "resources")
        os.makedirs(res, exist_ok=True)
        with open(os.path.join(base, "settings.gradle.kts"), "w") as f:
            f.write(SETTINGS.format(id=mid))
        with open(os.path.join(base, "build.gradle.kts"), "w") as f:
            f.write(build_gradle(mc, api, java, family, hud, loom, mid))
        with open(os.path.join(res, "fabric.mod.json"), "w") as f:
            f.write(mod_json(pred, java, mid))
        print("generated", mid)


if __name__ == "__main__":
    main()
