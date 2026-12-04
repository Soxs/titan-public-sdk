# Authoring Java, RuneLite and JavaScript plugins on Mac

Build plugins with native Mac tools, then run them inside Titan's managed Wine
runtime. Use the installed `TitanClient.app`; do not start a second Wine instance
or launch `controller.exe` yourself. The normal DEV entitlement checks still
apply. A local RuneLite JAR also requires `feature.runelite_local_plugins`.

For client maintainers, **Titan Client Local** follows Windows Debug behavior:
local `client.dll` and local native/Java/JavaScript plugins, with the same DEV
entitlements. **Titan Client Local Release** runs local Release executables
and downloads its client/plugins normally. The two Finder entries keep separate
build selections and run sequentially in the development prefix. See the
[local build workflow](../macos/DEVELOPMENT.md) for staging and installation.
The public app's explicit SDK dev-session workflow below is unchanged.

These tooling changes require a Mac wrapper with `--dev-manifest` / `--dev-action`
support, which the production build-40 app already supplies. The authoring ZIP
contains local Gradle tooling **0.2.3**, both Java starters, and the JavaScript
starter/staging tool with its profile helper. Its projects use bundled tooling
without a private source checkout. Follow the ZIP's README for that route.
The compile dependencies must be published separately before distributing the
kit; generating a ZIP or opening this PR does not publish Maven artifacts.

## Java and RuneLite

Install a native Mac JDK 11 or newer for Gradle and your IDE. The Mac Titan package
supplies its separate Windows JVM for the game; do not point its runtime at your
Mac JDK. Build JARs for Java 11 and keep Titan/RuneLite APIs compile-only.

Start with `java/titan-sample-plugin` for Titan's Java API, or
`scripts/templates/titan-runelite-plugin` for RuneLite's API. Both starters accept
`TITAN_DEV_TOOLING_ROOT`, the absolute path to this checkout's `shared/java`
directory, as a Gradle composite build. This selects the local dev plugin without
publishing it. Normal SDK dependency resolution still applies.

The local dev plugin's version is `0.2.3`; a composite build selects this
checkout's implementation instead of published tooling. The kit derives its
SDK, RuneLite and authorization versions from `shared/java/gradle.properties`,
currently `0.2.25`, and records the pins in `authoring-manifest.json`. These are
the compile dependency pins:

```properties
titanSdkVersion=0.2.25
titanRuneliteVersion=0.2.25
titanAuthorizationVersion=0.2.25
```

SDK `0.2.25` and Gradle tooling `0.2.3` were published and verified during the
current qualification. Future versions still require separate Maven publication;
a successful source build does not publish them. The old
`1.13.6-titan.*` RuneLite versions are retired by the SDK publication workflow;
new kits must not retain those pins. Maintainers can validate a kit against a
local Maven staging directory with `-PtitanMavenRepositoryUrl=file:///path/to/maven`
without publishing it. Keep the runtime and compile artifacts compatible.

```sh
export TITAN_DEV_TOOLING_ROOT="/path/to/SoxClientOSRS/shared/java"
export TITAN_CLIENT_APP="/Applications/TitanClient.app"
# From the RuneLite starter (use runViaTitan/reloadViaTitan for the Java starter):
./gradlew build
./gradlew run
./gradlew reload
# Optional: rebuild and reload when source inputs change.
./gradlew reload -t
```

If the checked-out wrapper is not executable, use `sh gradlew` instead of
`./gradlew`. A custom app can also be selected with
`-PtitanClientApp=/path/to/TitanClient.app` or
`titanDev { clientApp = '/path/to/TitanClient.app' }` in `build.gradle`.
Do not set the old Windows `%USERPROFILE%` override on Mac.

Close an ordinary Titan session before the first `run`. One Mac profile has one
supervised controller. Subsequent `run` and `reload` requests use that controller
and the same owning manifest; close Titan before switching to another manifest.
The native helper returns after acknowledging delivery of the request. That is
not proof that the game or plugin has finished loading: check the DEV tab's status.
An unsupported wrapper or a conflicting running session produces a nonzero task
result. The task does not wait for the whole GUI session to exit.

Gradle stages immutable JAR generations under
`build/.titan/dev/<slug>/load/gen-N` and writes `session.json` beside them. The
manifest's source and artifact paths use Wine's `Z:/` mount. The manifest argument
passed to the native app remains an absolute Mac filesystem path. Avoid filenames
containing colons, backslashes or control characters. Paths are preserved without
shell splitting; the Mac fixture covers paths with spaces. Build or reload to
advance a generation; do not overwrite the JAR that the running JVM has open.

`runDebug` (Java: `runViaTitanDebug`) requests JDWP port 5005; select another port
with `-PtitanJavaDebugPort=5006` when needed. Attach your IDE's remote JVM debugger
to localhost after the game has started. A source build must include Java support.

RuneLite's `titanReport` runs with the native Mac JDK against the JARs in the
selected app's **active** installed runtime. Discovery reads `state.json`'s
`current_version`; it never chooses the newest directory. Production and
`TitanDevelopmentBuild` apps use separate support directories. The selected app's
typed plist metadata also selects its Wine profile; discovery never falls back
to an older profile or an unrelated source build. The path is:

```text
~/Library/Application Support/TitanClient/[DevelopmentApp/]
  prefixes/<selected-prefix>/drive_c/users/<wine-user>/.titanclient/repository/
    state.json
    releases/<current_version>/java/
```

Build 40 uses `mac-memory-file-v1`. Legacy wrappers use `mac-temp-v1`;
the obsolete Keychain-backed memory profile is not a fallback.

Open the selected app once and let its launcher update before inspecting runtime
compatibility. If no active runtime exists, `titanReport` explains that inspection
was skipped; a successful compile alone does not prove RuneLite compatibility.
Multiple active Wine users require an explicit native `titanClientRoot` path for
inspection. `clientRoot` does not select a different app or bypass its launcher.

In IntelliJ, open the starter's Gradle project and choose a native Mac JDK for
Gradle. Run the `run`/`reload` tasks from its Gradle panel (Java starter:
`runViaTitan`/`reloadViaTitan`). VS Code's Gradle tasks use the same commands.
For IDEs launched from Finder, put `titanClientApp` and `titanDevToolingRoot` in
local project `gradle.properties`, or configure those environment variables in the
IDE; a shell's exported variables are not automatically inherited by Finder apps.
Keep personal absolute paths out of commits.

## JavaScript and TypeScript

QuickJS runs the script inside the Windows game. Node is an authoring tool, not
the plugin runtime. Compile or bundle TypeScript into a standalone script using
`shared/titan-plugin-sdk.d.ts`; avoid unresolved module imports, Node APIs and
browser globals. The public SDK's authorization prelude remains plugin-local.

A read-only starter is `shared/js/examples/authoring-smoke.js`: enable it, change
its generation label, rebuild/stage and reload to confirm the new name appears.
For example, after compiling your own script to `build/my-plugin.js`:

```sh
python3 shared/js/authorization/build.py \
  --plugin build/my-plugin.js --output build/my-plugin.authorized.js
python3 scripts/titan_mac_plugin.py stage --app "$TITAN_CLIENT_APP" \
  --script build/my-plugin.authorized.js
open -a "$TITAN_CLIENT_APP" --args --dev-mode
```

Start the last command with Titan closed, then open a DEV game tab. The staging
helper copies only the selected `.js` file, atomically, into the selected app's
Wine user's `.titanclient/plugins`. It reads no account data and changes no loader
or entitlement rules. It requires an initialized active profile, so run Titan
once before staging. It does not copy assets or remove other plugins.

`python3 scripts/titan_mac_plugin.py locate --app "$TITAN_CLIENT_APP"` prints that
directory if you need to place author-owned assets alongside the script. A Mac
`~/.titanclient/plugins` directory is not the Windows game's user directory.

After rebuilding, stage the script again, select its DEV tab, and choose
**Reload > Reload scripts (this tab)** in the top toolbar (controller 0.1.50+).
The menu shares the existing toolbar row; it does not add a banner above the
game or move the sidebar. Controller 0.1.49 has a separate **Reload scripts**
banner above the game. Earlier controllers either exposed the action only after
a script fault or could leave it behind the game; reopen the DEV game after
staging if the control is unavailable. The action
resets that tab's QuickJS runtime and rescans its scripts, including
other loaded scripts in the tab. It does not reset native or Java plugins. There
is no JavaScript manifest or CLI hot-reload action. Keep the same plugin ID so
saved configuration remains associated with the plugin.

**Reload store plugins** checks for SDN updates independently of local script
reload. **Reload scripts (all tabs)** is a separate recovery action offered when
a script fault is present; it resets scripts in every eligible tab. Java and
native development plugins retain their individual reload controls in the
plugin list.

## Validation scope

The current tooling checks cover production and development memory profiles,
stale legacy profiles, typed app metadata, active-release selection and
standalone ZIP extraction. The extracted Python staging helper must work without
the private checkout or `PYTHONPATH`, including complete edit/restage replacement.
The `0.2.3` tooling update itself changes authoring tools. Live qualification
also required the native client and controller fixes in `0.1.49`: Wine hook
startup, deferred project launch, and an accessible script reload control.
Those binaries update through the existing launcher; they require no new DMG,
Wine runtime or JVM. See the [native qualification notes](../macos/DEVELOPMENT.md#thread-creation-during-hook-installation).

On 2026-11-30, the extracted 0.2.3 Java starter's native Mac Gradle
`runViaTitan` cold-started the private development app and opened its DEV game
automatically. After editing the sample, `reloadViaTitan` loaded and enabled
the next immutable JAR generation in the same game process. The controller's
game placement remained stable throughout. This used the candidate 0.1.49
Debug controller and Release client in the existing development memory profile;
it does not establish publication or qualification of a new production package.
The user exercised both visible reload controls, and the game log confirmed the
JavaScript runtime reloaded the existing script generation. The final
edit/restage/reload check for the next JavaScript generation was interrupted
when the Mac lost power. That edited generation and the final normal-quit
cleanup remain unverified; they are not counted as passing checks.

The following records describe the earlier 0.2.2 tooling and build-18 work;
they are not evidence that a new candidate's live game reload passed.

The tooling tests cover current-release selection, profile separation, ambiguous
users, path translation, command argument boundaries and complete script
replacement. Native Mac checks also build the actual Java and RuneLite starters,
advance their staged JAR generations and deliver run/reload to an acknowledging
fixture. RuneLite inspection uses the verified public `0.1.46` Java package and
the explicit compile versions above. The older development mirror lacked its
RuneLite runtime JARs; that failure is retained rather than treated as a pass.
The fixture starts no Wine/game process. Real IDE/app reload and JDWP acceptance
still require the matching wrapper and an authorized developer account. The Mac
checks used JDK 17, Gradle 8.14.4, Python 3.9 and Node 24; all ten Gradle tests and
four staging tests passed. JavaScript was bundled, staged twice and registered in
a bounded Node fixture; that is not a QuickJS game execution result. A rejecting
native handoff also correctly failed the Gradle task.

The self-contained authoring ZIP was then extracted and tested independently:
both starters used bundled tooling 0.2.2 and the pinned public dependencies, with
no private source checkout required. All four run/reload tasks passed, including
the real RuneLite report against public 0.1.46. Its packaged JS builder and staging
CLI passed the edit/restage/registration fixture. Three package tests verify its
allowlist, file hashes, deterministic ZIP output and pinned dependency rejection.

On the installed build 18, the Java starter's Gradle run opened the actual
controller and a game. A Mac JDI debugger hit and resumed a breakpoint in the
bundled Windows JVM. The development launcher then installed all 76 files of a
local Windows build. Its game log recorded loading `java_sample`, and the
controller displayed the kit's JavaScript starter and the DEV reload control.
The public controller timed out waiting for Java reload after three seconds.
With the local development controller, a reload requested during cold JVM
startup reported that work was still running. After startup settled, retrying
the same staged generation received a successful acknowledgement from the
controller and the game log confirmed that the Java sample loaded again.
Wait for the initial plugin to appear before the first edit/reload. When a
reload reports work is still running, check the DEV generation before retrying.

The real Wine launcher then activated a second local build after replacing
only the controller EXE. The RuneLite starter's Gradle reload succeeded for
generation 3, and the game logged its lifecycle restarting. During the cold
launch, the public client's enable callback exceeded its two-second deadline
and reported the plugin disabled before the RuneLite starter logged startup.
The warm reload passed. The rebuilt native client tracks late enable completion
for Wine providers. Its eight standalone Wine regression cases passed, including
disable, retirement and authorization changes during a pending enable. The
public game still needs a live retest with that native client.

Maintainers can create a fresh local artifact with
`python scripts/package_plugin_authoring.py --output <new-output.zip>`. The
command refuses to overwrite an existing artifact and performs no publication.
