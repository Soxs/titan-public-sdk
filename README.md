# Titan Public SDK

Public C++, Java, and JavaScript/TypeScript SDK for TitanClient plugins.

The [cloud recording guide](docs/cloud_recordings_sdk.md) shows how to
annotate a failed run, request automatic problem reports and review a
customer's shared run through Site MCP. It includes examples for all three SDKs.

The [Swing and Java2D guide](docs/java_swing_and_graphics.md) includes a Java
plugin with a real sidebar button and an Alt-draggable HUD.

Use Titan's [built-in fonts and skill icons](docs/sdk_ui_assets.md) in plugin
panels and overlays. The guide lists the equivalent calls for all three SDKs.
The [experience helpers](docs/sdk_experience.md) convert between XP and real
or virtual skill levels. Use [game-text tag removal](docs/sdk_game_text.md) to
obtain plain display text from formatted game strings.

This repository is auto-mirrored from the canonical TitanClient source tree.
Direct commits to `main` may be overwritten by the next outbound sync.

## Contents

| Path | Purpose |
| --- | --- |
| `CMakeLists.txt` | Native `titan_sdk` target, bundled authorization verifier, and plugin/development helpers. |
| `cmake/` | Native DLL build, immutable staging, run, reload, and watch helpers. |
| `titan/` | Public C++ headers, Native ABI v1 contracts, and [API documentation](titan/PUBLIC_API.md). Include `<titan/plugin.h>` to start. |
| `plugin_sdk.h` | Deprecated low-level compatibility shim; new plugins use `<titan/plugin.h>`. |
| `examples/native-plugin/` | Complete C++ plugin starter with CMake development targets. |
| `authorization/` | Native managed-run implementation, pinned private JSON parser, and shared signed test fixtures. |
| `examples/authorization/` | Native and Java examples of managed Start/Stop controls. |
| `java/` | Public Java plugin API source, Gradle build, sources JAR, and Javadoc JAR. |
| `maven/releases/` | Generated Maven repository for the API, `net.titan:titan-authorization`, and the `net.titan.dev` Gradle plugin. |
| `titan-plugin-sdk.d.ts` | TypeScript declarations for QuickJS plugins. |
| `js/authorization/` | Bundled JavaScript verifier, deterministic packaging helper, tests, and TypeScript example. |

Native plugin contracts are included; private controller/client IPC and loader
handoff headers are not needed to build plugins and are not published here.

SDK 160 adds managed plugin instances and entitlement checks. Bind your bot once,
then connect its Start/Stop actions to the managed run. The verifier bundled in
each plugin checks signed admission before invoking startup. A running permit can
survive a short gateway outage until its signed expiry, up to two minutes for new permits;
starting a new run requires a valid response. Entitlement checks and cached lists
describe access and do not reserve a concurrent instance.
When capacity is full, Start waits and checks again at the signed retry time;
Stop cancels waiting. This behavior uses the existing Start/Stop API. Previously
issued five-minute permits remain valid through their original deadlines.
See [native authorization](docs/plugin_authorization.md) and
[Java and JavaScript authorization](docs/plugin_authorization_java_js.md) for
lifecycle, cancellation, deployment compatibility, and examples.

## Native C++ Plugins

Use Windows x64, Visual Studio 2022 or newer with the MSVC C++ tools and Windows
SDK, CMake 3.24+, and Git 2.27+. The supported profile is C++20 with the static MSVC runtime
(`/MT`, or `/MTd` in Debug), selected by the SDK helpers.

Start with **[titan-plugin-template](https://github.com/Soxs/titan-plugin-template)**
and click **Use this template** to create your plugin repository. Clone your
new repository and run:

```powershell
cmake -S . -B build -A x64
cmake --build build --config Debug --target titan_run_my_plugin
# After editing, reload in the same game process:
cmake --build build --config Debug --target titan_reload_my_plugin
# Or watch and rebuild/reload on saves; Ctrl+C stops watching:
cmake --build build --config Debug --target titan_watch_my_plugin
```

The template fetches a pinned native SDK on its first configure and caches it
under `build/_deps`. Rename `my_plugin` in CMake and the source metadata to your
plugin ID. Use `-DTITAN_PLUGIN_SDK_ROOT=C:/path/to/titan-public-sdk` for local
SDK development or an offline checkout.

Until SDK 160 is published and the template's SDK commit is updated, building
the authorization examples requires a local SDK 160 checkout through
`TITAN_PLUGIN_SDK_ROOT`. The existing template pin remains on its published
revision; configuring that revision does not provide the new authorization API.

The bundled `examples/native-plugin/` is the same starter and automatically
uses this SDK checkout. Configure it with
`cmake -S examples/native-plugin -B build/native-plugin -A x64`.
See the [starter README](examples/native-plugin/README.md) for lifecycle,
debugger, runtime-asset, and IDE details.

Run discovers your normal Titan installation through the launcher's state at
`%USERPROFILE%/.titanclient/repository/state.json`. Keep Titan updated normally;
no separate runtime download is part of setup. Your account needs DEV
entitlement. `-DTITAN_CLIENT_ROOT=...` is an optional override for a compatible
source build or prerelease. Configure/build needs no installed runtime.
TitanClient 0.1.14 predates Native ABI v1 and the new native reload capabilities;
those client changes must ship through the regular updater. Finding an older
installation does not make it compatible.

Run starts or reuses the plugin's DEV tab. Each changed successful build stages
an immutable DLL/PDB generation; reload replaces the plugin while keeping the
game open. Watch retries after the next save when a build or reload fails.
Plugin state is recreated, and the host restores persisted settings. Workers
must stop/join during unload and service leases must be short-lived; see
[native ownership](titan/PUBLIC_API.md#native-ownership-and-service-lifetime).

Native ABI v1 is independent of the SDK source release number. Updating headers
does not by itself invalidate an older DLL: the bootstrap ABI and the plugin's
required capability IDs, major versions, and table sizes determine compatibility.
Missing optional capabilities remain unavailable. Legacy `TitanCreatePlugin`
DLLs need a one-time rebuild to use `TitanPlugin_QueryNative`. Pin an SDK commit
for reproducible builds; see [version compatibility](titan/PUBLIC_API.md#version-compatibility).

## RuneLite Plugins

Start with **[titan-runelite-plugin-template](https://github.com/Soxs/titan-runelite-plugin-template)** for a
plugin written with the RuneLite API, or copy the same files from [examples/runelite-plugin](examples/runelite-plugin). Its
`build.gradle` is one line, `id 'net.titan.runelite' version '0.2.3'`, and `gradlew run` opens Titan with it.
[What it brings](java/README.md#runelite-plugins)

### RuneLite support

<!-- runelite-support: written by scripts/runelite_support_chart.py -->

**94% of what RuneLite's own plugins use: 89% fully and 5% within limits.** RuneLite 1.13.6.

🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩🟨🟥🟥

🟩 answered as RuneLite does &nbsp; 🟨 answered within limits &nbsp; 🟥 not yet: the call throws `UnsupportedOperationException`, or the event never comes

| | | Full | Limited | Not yet |
|---|---|--:|--:|--:|
| Items and containers | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟨 | 97% | 3% | 0% |
| Menus | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟨 | 92% | 8% | 0% |
| Scripts and game data | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 | 100% | 0% | 0% |
| Players and NPCs | 🟩🟩🟩🟩🟩🟩🟩🟩🟨🟥 | 97% | 2% | 1% |
| Plugin services | 🟩🟩🟩🟩🟩🟩🟩🟨🟨🟥 | 80% | 18% | 2% |
| Game events | 🟩🟩🟩🟩🟩🟩🟩🟩🟨🟥 | 95% | 1% | 4% |
| Chat, friends and clans | 🟩🟩🟩🟩🟩🟩🟩🟩🟨🟥 | 93% | 3% | 4% |
| Widgets | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟥 | 95% | 0% | 5% |
| World, scene and objects | 🟩🟩🟩🟩🟩🟩🟩🟩🟨🟥 | 92% | 2% | 6% |
| Client | 🟩🟩🟩🟩🟩🟩🟩🟩🟨🟥 | 88% | 4% | 8% |
| Models, textures and drawing | 🟩🟩🟨🟨🟥🟥🟥🟥🟥🟥 | 18% | 22% | 60% |

Most wanted and not there yet, with how many of those plugins use it: `Client.getDraggedWidget` (4), `Widget.getClickMask` (4), `Widget.setClickMask` (4), `Client.getDraggedOnWidget` (3), `WidgetDrag` (3), `ChatLineBuffer.removeMessageNode` (2), `Client.getComponentTable` (2), `Client.getTextureProvider` (2), `Client.setDraggedOnWidget` (2), `Client.setGeSearchResultCount` (2).

These count the game calls, game events and injected services of RuneLite's 129 own plugins, each once per plugin, against what Titan's runtime answers. They are read from code: they say what a plugin can ask for, and not that one was tried. 92 of the 129 use nothing that is missing. Where a handler reaches a missing call, the log names it and the rest of the plugin goes on. RuneLite's own code, such as coordinates, constants and overlay components, runs unchanged and is not counted.

`gradlew titanReport` gives the same answer for your plugin.

<!-- runelite-support: end -->

## Java Plugins

Use the API as a `compileOnly` dependency. TitanClient's embedded Java runtime
supplies the API and Guice classes at runtime.

For RuneLite game types, add
`compileOnly 'net.titan:titan-runelite-api:0.2.23'` alongside the
Titan plugin API, with the Java SDK's own version number (0.2.23 or later).
An ordinary Titan plugin can inject `net.runelite.api.Client`
and call `npc.interact("Talk-to")`, `widget.interact("Activate")`,
`object.interact("Open")`, `client.menuAction(...)` or
`player.interact(option)` in its game-thread callback. Player options are
one-based slots (1–8) in the current native menu for that top-level player.
See [Using the RuneLite game API from a Titan plugin](java/README.md#using-the-runelite-game-api-from-a-titan-plugin).

Authorization uses a separate library bundled into each plugin. With Java SDK
`0.1.90` and `net.titan.dev` `0.1.2`, the convention plugin automatically includes
`net.titan:titan-authorization` in the JAR and relocates its verifier classes.
Keep the convention plugin's JAR task when adding managed instances; a thin JAR
containing only your own classes omits the verifier.

```gradle
repositories {
    maven {
        url = uri('https://raw.githubusercontent.com/Soxs/titan-public-sdk/main/maven/releases')
    }
    mavenCentral()
}

dependencies {
    compileOnly 'net.titan:titan-plugin-api:latest.release'
}
```

Use `latest.release` while developing to pick up the newest published SDK.
For reproducible plugin releases, pin an exact SDK version such as `0.1.3`.

For a runnable project to copy or fork, start from
[`Soxs/titan-java-sample-plugin`](https://github.com/Soxs/titan-java-sample-plugin).

## Hot Reload

The `net.titan.dev` Gradle plugin wires up the TitanClient dev loop: it stages
your built JAR into a versioned dev session, writes the `session.json` manifest
the controller reads, and opens a dedicated DEV tab. Running it again, `reloadViaTitan`, or the
in-tab refresh button after a plain `build` hot-reloads the plugin there — no client restart.
A debug run still restarts the game, because a JVM takes its debug port only when it starts.

Add it alongside the `java`/`java-library` plugin. It resolves from the same
published repo as the API, declared in `settings.gradle`:

```gradle
// settings.gradle
pluginManagement {
    repositories {
        maven {
            url = uri('https://raw.githubusercontent.com/Soxs/titan-public-sdk/main/maven/releases')
        }
        gradlePluginPortal()
    }
}
```

```gradle
// build.gradle
plugins {
    id 'java-library'
    id 'net.titan.dev' version 'latest.release'
}

dependencies {
    compileOnly 'net.titan:titan-plugin-api:latest.release'
}
```

Point the plugin at your TitanLauncher sync repository via `gradle.properties`.
The Gradle dev plugin resolves `state.json` to the current `releases/<version>` folder containing `controller.exe`:

```properties
titanClientRoot=%USERPROFILE%/.titanclient/repository
```

or the `titanDev` block (all values optional; they fall back to
`gradle.properties` / environment variables):

```gradle
titanDev {
    clientRoot = '%USERPROFILE%/.titanclient/repository'
    sessionSlug = 'my-plugin'   // defaults to the project name
    javaDebugPort = 5005        // used by runViaTitanDebug
}
```

The dev loop:

```powershell
# 1. Launch (or recycle) the DEV tab for this plugin.
.\gradlew.bat runViaTitan

# 2. Edit your plugin code, then rebuild. The post-build hook re-stages the
#    next generation into the active dev session.
.\gradlew.bat build

# 3. Click the circular refresh icon next to the plugin in the controller's
#    side panel. It shows "Reloading..." and swaps in the new code, keeping
#    your enabled/config state. Reload works at the login screen too.
```

`runViaTitanDebug` is the same as `runViaTitan` but enables a JDWP agent
(default port 5005) so you can attach a debugger to the embedded runtime.

If `titanClientRoot` is left blank the plugin also probes the launcher
repository, common install folders, and local source-build output
(`build/controller/<Config>`). A
failed or empty build that produces no JAR is detected and the currently
loaded plugins are kept — the reload just reports the failure rather than
unloading everything.

## Java SDK Development

SDK contributors can work directly inside `java/`:

```powershell
cd java
.\gradlew.bat clean build
.\gradlew.bat publishToMavenLocal
```

To test an API-compatible SDK change against TitanClient, edit
`java/gradle.properties` and set `titanClientRoot` to the TitanLauncher sync repository:

```properties
titanClientRoot=%USERPROFILE%/.titanclient/repository
```

The resolved synced runtime must include the embedded Java runtime at
`java/titan-java-embedded.jar`.

Then run:

```powershell
.\gradlew.bat runTitanClient
```

`runTitanClient` will also try the launcher repository and common install
folders if `titanClientRoot` is left blank.

You can also use a one-off Gradle property:

```powershell
.\gradlew.bat runTitanClient "-PtitanClientRoot=%USERPROFILE%/.titanclient/repository"
```

Changes that require new embedded runtime behavior or native bridge methods
still need a TitanClient maintainer to update the private runtime.

## JavaScript And TypeScript Plugins

Use `titan-plugin-sdk.d.ts` for IntelliSense and type checking:

```js
/// <reference path="./titan-plugin-sdk.d.ts" />
```

JavaScript plugins run in TitanClient's QuickJS runtime. For managed instances,
prepend the plugin-local verifier after compiling your TypeScript:

```powershell
python js/authorization/build.py --plugin my-plugin.js --output my-plugin.authorized.js
```

Upload that resulting artifact, or pass it to the usual bytecode compiler. The
approved artifact hash must cover the verifier and plugin together. The helper
checks pinned dependency hashes and needs no network access. See the
[packaging guide](js/authorization/README.md) and
[Start/Stop example](js/authorization/example.ts).

SDK 106 item cache
definitions and SDK 107 runtime item compositions expose `subOps` as a fixed
five-by-twenty nested string array with empty strings for unused slots.
Inventory-item `interact(action)` resolves ordinary actions first and then live
submenu labels through the existing cross-runtime HostApi path.
