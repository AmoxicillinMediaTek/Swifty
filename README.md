# Swiftly

Swiftly is a client-side Fabric mod for Minecraft 1.21.11 and Java 21. Install Fabric Loader 0.19.2 or newer and place the compiled Swiftly JAR in the client's mods folder. No server installation is required.

On first launch, Swiftly creates `config/swiftly/swiftly.properties`. Edit it while the game is closed and restart to apply changes. Invalid values fall back to documented defaults. When Sodium is installed, the same options are also available as a **Swiftly** page inside Sodium's video settings screen; the property file stays authoritative and is rewritten when an option changes.

Sodium's configuration API is not a compile-time dependency of Swiftly. The options page is created through a Fabric language adapter (`dev.swiftly.SwiftlyLanguageAdapter`) and a dynamic proxy (`dev.swiftly.SwiftlySodiumOptions`), so Swiftly compiles and runs with or without Sodium on the classpath. Lower particle tick rates slow particle motion and extend particle lifetimes; frozen animations, flat lighting, disabled clouds and shadows visibly change the game.

## Limitations

The scheduler prioritizes nearby and camera-facing sections; important rebuilds bypass the distant budget. Translucent sorting is restricted by distance, per-frame budget and camera-movement hysteresis. Block-entity culling applies a hard per-frame cap and can hide excess block entities. Fast leaves use vanilla's solid leaf rendering and remove internal faces. These aggressive defaults visibly change rendering.

There is no distinct water-hole pass in the vanilla 1.21.11 renderer. Simple sky, texture filtering changes and adaptive overlay refresh are not implemented. Compatibility with renderer replacement mods has not been established.

## Building

Swiftly targets Java 21 and is built with Gradle 9.8.2, Fabric Loom 1.14 and Yarn 1.21.11+build.5.

```sh
gradle build
```

The jar is written to `build/libs/`. The GitHub Actions workflow in `.github/workflows/build.yml` runs the same build on every push and pull request and uploads the jar as the `swiftly` artifact.

In Kodari, use Compile in the top bar (on mobile, ⋮ → Compile Project), then Compile in the window. Download the successful build using Download. If compilation fails, use Auto-fix or Fix.