# Liquid Music

A client-side music player mod for Minecraft. **Liquid glass UI / zero keybindings / fully command-driven**, with support for vanilla in-game music, local audio files and online streams.

Loader: **Fabric** (NeoForge is not supported yet)

---

## Features

- **Three music sources**
  - Vanilla music: dynamically scanned from the resource pack `sounds.json` (all `music.*` events), so resource pack replacements are picked up too
  - Local files: `.ogg / .wav / .mp3` dropped into `config/liquid-music/music/` (subfolders supported, up to 6 levels deep)
  - Online URLs: `/music url <direct link>`, downloaded and cached automatically
- **Full playback control**: play / pause / stop / previous / next / seek by dragging / volume / repeat one / repeat all / shuffle
- **Queue & playlists**: queue inspection, jump, removal, plus persistent playlists
- **Liquid glass UI**: rounded panels, vertical gradients, top highlights, outer shadows, accent light strip
  - Real background blur on 1.21.2+ and 26.x
  - Translucent glass fallback on 1.20.x
- **Zero keybindings**: no `KeyMapping` is registered; everything is driven by `/music` commands
- **HUD mini player**: a small glass bar at the top center, toggleable at any time (not available on 26.x)

## Supported versions

| Version | Type | Adaptation notes |
| --- | --- | --- |
| 1.20.1 | Release | Three-arg scroll callback, legacy HUD hook |
| 1.20.4 / 1.20.6 | Release | Four-arg scroll callback |
| 1.21.1 / 1.21.4 / 1.21.5 / 1.21.8 | Release | `GuiGraphics` rendering |
| 1.21.11 | Release | Event-based input (`KeyEvent` / `MouseButtonEvent` / `CharacterEvent`) |
| 26.1.2 / 26.3 / 26w14a | Release / Snapshot | `GuiGraphicsExtractor` + `setScreenAndShow` |
| 26.4-snapshot-10 | Snapshot | Single-arg `extractRenderState`, mouse position tracked manually |
| 24w14potato | April Fools | Same family as 1.20.x |
| 25w14craftmine | April Fools | Same family as 1.21.x |

Each version has its own Gradle project under `versions/`, sharing the `core/` and `platform/` sources.

## Installation

1. Install **Fabric Loader** and the matching **Fabric API** for your game version
2. Download `liquid-music-<version>-1.0.0.jar` for your game version from [`dist/`](dist/)
3. Drop it into `.minecraft/mods/`
4. In game, run `/music gui` in chat to open the player

## Commands

```text
/music                              Open the liquid glass UI (same as /music gui)
/music play <title|index|url>       Play; fuzzy search supported, multiple matches play as a list
/music url <http/https direct link> Play an online audio stream
/music pause | resume | toggle | stop
/music next | prev
/music seek <seconds>
/music volume <0-100>
/music loop [off|all|one]           Cycles through modes when used without arguments
/music shuffle [on|off]
/music queue                        Show the queue
/music queue clear|jump <n>|remove <n>|add <title>
/music list [page]                  Browse the library page by page
/music search <keyword>
/music playlist list
/music playlist create|delete <name>
/music playlist add <name> <title>
/music playlist remove <name> <index>
/music playlist play|show <name>
/music hud on|off                   Toggle the mini player HUD (not supported on 26.x)
/music import                       Rescan the local music folder
/music reload                       Reload both vanilla and local libraries
/music info                         Library size / playback state / blur support
```

## Local music & configuration

```text
config/liquid-music/
├── music/          Put your .ogg/.wav/.mp3 files here, then run /music import
├── cache/          Cache for online audio
├── settings.json   Volume, loop mode, shuffle, HUD and other settings
└── playlists.json  Saved playlists
```

## Building from source

Requirements: JDK 25 (the Gradle toolchain compiles with 17/21/25 depending on the target version) and network access to the Fabric Maven repository.

```bash
# Regenerate the per-version projects (already generated, optional)
python3 tools/gen_versions.py

# Build all 14 versions, artifacts are written to dist/
tools/build-all.sh

# Build a single version
cd versions/1.20.1
gradle build
```

`libs/jorbis.jar` and `libs/jlayer.jar` are shaded into the final jar, so no extra runtime dependencies are needed.

## Project layout

```text
core/        Pure Java core: JSON, library, playlists, audio decoding & engine, UI layout, glass rendering
platform/    Per-version adapters: rendering, input events, HUD, commands, mod entrypoints
versions/    One standalone Gradle project per Minecraft version (sharing the sources above)
tools/       Project generation and batch build scripts
libs/        jorbis / jlayer decoders
dist/        Build artifacts (14 distributable jars)
```

## Known limitations

- **No HUD overlay on 26.x**: the Fabric HUD callback was removed in that family; `/music hud` prints an explicit notice, while the UI and playback are unaffected
- **No real background blur on 1.20.x**, a translucent glass fallback is used instead
- Online playback requires a **direct audio link** (OGG / MP3 / WAV); video site pages are not parsed
- Fabric only; NeoForge would need a separate adaptation

## License

MIT
