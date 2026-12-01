# Swiftly

![Swiftly icon](src/main/resources/assets/swiftly/icon.png)

Swiftly is a client-side Fabric mod for Minecraft 1.21.11 and Java 21. Install Fabric Loader 0.19.2 or newer and place the compiled Swiftly JAR in the client's mods folder. No server installation is required.

On first launch, Swiftly creates `config/swiftly/swiftly.properties`. Edit it while the game is closed and restart to apply changes. Invalid values fall back to documented defaults. When Sodium is installed, the same options are also available as a **Swiftly** page inside Sodium's video settings screen; the property file stays authoritative and is rewritten when an option changes.

Sodium's configuration API is not a compile-time dependency of Swiftly. The options page is created through a Fabric language adapter (`dev.swiftly.SwiftlyLanguageAdapter`) and a dynamic proxy (`dev.swiftly.SwiftlySodiumOptions`), so Swiftly compiles and runs with or without Sodium on the classpath. Lower particle tick rates slow particle motion and extend particle lifetimes; frozen animations, flat lighting, disabled clouds and shadows visibly change the game.

## Applying changes without restarting

Swiftly tags its options with Sodium's reload flags, so Sodium reacts to a change as soon as you make it instead of asking for a restart:

| Flag | What Sodium does when the option changes |
| --- | --- |
| `REQUIRES_RENDERER_RELOAD` | Rebuilds the chunk renderer. Used by fast leaves and ambient occlusion. |
| `REQUIRES_ASSET_RELOAD` | Reloads the resource packs and then rebuilds the renderer. Used by Quick Resource Packs and seasonal chest textures. |
| `REQUIRES_GAME_RESTART` | Shows the restart prompt for settings that a reload and a renderer rebuild cannot apply. |

Without Sodium the property file is still authoritative, but it is only read during startup, so editing it needs a restart.

## Quick Resource Packs

Vanilla answers every `getNamespaces` and `findResources` call by walking the complete entry list of a pack archive, so a pack with tens of thousands of files is scanned once per namespace and per queried directory during every reload. Quick Resource Packs (on by default) adapts the entry-indexing approach from DrexHD's quick-pack: the archive entries are sorted once per pack, and each lookup becomes a `TreeSet` range query that only visits entries that can match. The index stores names rather than `ZipEntry` instances and is thrown away when the pack closes, so it never serves stale pack contents.

The mixin behind the option is injector-optional (`require = 0`) and every hook falls back to vanilla behaviour, so a mismatch with a future Minecraft version costs the speed-up instead of crashing the game. Because the active pack overlay is chosen by the game and not by the index, the mixin only ever hands vanilla a superset of the entries it would have visited, and overlay packs keep working unchanged.

## Limitations

The scheduler prioritizes nearby and camera-facing sections; important rebuilds bypass the distant budget. Translucent sorting is restricted by distance, per-frame budget and camera-movement hysteresis. Block-entity culling applies a hard per-frame cap and can hide excess block entities. Fast leaves use vanilla's solid leaf rendering and remove internal faces. These aggressive defaults visibly change rendering.

There is no distinct water-hole pass in the vanilla 1.21.11 renderer. Simple sky, texture filtering changes and adaptive overlay refresh are not implemented. Compatibility with renderer replacement mods has not been established.

## Building

Swiftly targets Java 21 and is built with Gradle 9.8.2, Fabric Loom 1.14 and Yarn 1.21.11+build.5.

```sh
gradle build
```

The jar is written to `build/libs/`. It carries the mod icon at `assets/swiftly/icon.png` (128×128). The larger `media/icon-400x400.png` is artwork for the Modrinth and CurseForge listings and is deliberately kept out of the jar. The GitHub Actions workflow in `.github/workflows/build.yml` runs the same build on every push and pull request and uploads the jar as the `swiftly` artifact.

In Kodari, use Compile in the top bar (on mobile, ⋮ → Compile Project), then Compile in the window. Download the successful build using Download. If compilation fails, use Auto-fix or Fix.