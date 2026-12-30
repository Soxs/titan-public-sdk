# Debug a plugin with cloud recordings

## Choose how to report problems

On the Titan website open your listing, choose **Recordings**, then **Set up reports in your plugin**. Pick an SDK, default mode and the data you need. Copy the generated call into your enable handler. Use fixed labels for failures. To inspect a submitted run through Site MCP, open [recordings setup](https://titan.lc/mcp?access=recordings) and grant access only to the listings you need.

| Plugin default | What the customer sees | When a recording leaves the tab |
| --- | --- | --- |
| **Off** | No request. The customer can choose a mode in **Plugins**. | Only after the customer enables reporting. |
| **Manual** | A brief sidebar notice, then a dot on **Reports**. | Only when the customer chooses **Send report**. |
| **Auto** | A brief sidebar notice with **Turn off**, then a dot on **Reports**. | A problem signal can send a report. The customer can also send one. |

Manual suits customer bug reports. Auto suits unattended failure analysis. On the first run, Titan shows a 20-second notice in the active tab. The plugin keeps running. Titan verifies the destination before recording.

**Start & remember** ends the wait now and skips the notice on future runs of this plugin. Once Titan checks the destination, recording starts in the active tab even with the sidebar collapsed. The choice applies to this Titan account on this PC. A different destination, runtime, default mode or data selection requires a new notice. A plugin version update alone keeps the choice.

Under **Reports → your plugin**, tick **Skip notice next time** to remember an active recording that matches the plugin default. Untick it to restore the notice without stopping this run. Only the customer can save this choice. Plugins should check `available()` before logging events because verification is asynchronous.

**Break Handler** pauses recording when it logs out. When the same character returns in the same tab, an active recording that matched the plugin default can restart without bringing Titan to the front or saving a preference. Titan clears the old history and checks the destination again. A different character needs its own notice unless the customer has already saved a matching choice. Turning reporting off during a break prevents the restart. Check `available()` again after login, even if the plugin stayed enabled.

The dot indicates active recording. Hover over **Reports** to see the Manual and Auto counts. When the sidebar is closed the dot moves to the Plugins icon. To stop recording, choose **Reports → your plugin → Off**.

**Turn off** blocks both defaults for that account and plugin on this PC. Choosing **Manual** still allows a local run without clearing the saved opt-out. Choosing **Auto** clears it. [Account-wide controls](https://titan.lc/dashboard/recordings) pause new uploads on every device or delete a submitted report. Submitted reports expire after 30 days by default.

## Try a local report

1. In **Plugins**, right-click the enabled plugin and choose **Report a problem**. You can also click **Reports** in the header and search by name or ID. Opening this view never starts or submits a recording.
2. If recording is off, choose **Manual** and wait for recording to start. If a recording is already active, keep its mode. Switching modes clears the current history.
3. Reproduce the problem, click **Send report** and check **Recent reports** for confirmation. The list shows up to five recent deliveries for this plugin in this session.

Choosing **Off**, unloading the plugin, signing out or returning to game login clears recording access. Turning it off cancels unsent work. It cannot retract a report already received.

### Inspect a DEV tab

Open **Recordings** next to **Events** in the bottom panel. Choose an enabled plugin to see its SDK, version, recording mode, event and drop counts, capture settings and recent uploads. **Open reports** opens the same controls in the sidebar. **View online** opens the listing’s recordings on Titan, where the owner can investigate a submitted run. Inspecting the console does not change the customer's recording preferences.

## What Titan captures

Titan keeps a separate rolling history for up to four plugins per tab. The website generator selects **No time limit** (`historySeconds = 0`) for new setups. Existing SDK calls that omit the duration keep the 120-second default. You can also set any positive whole number of seconds. Durations outside 10–120 seconds require an updated client and SDK (Java API 0.2.35 or newer).

A v2 report fits up to 16,384 rows including capture settings, within a 4 MiB budget. When space runs out, older entries roll off. Filter noisy events and sample less often to cover longer runs. Titan protects space for recent plugin signals and sampled state, keeps the original sequence numbers and marks gaps as incomplete.

Manual and automatic reports have no fixed wait after a successful send. Only one report can be pending per plugin session, including follow-up ticks and retries. Trigger once per problem to avoid duplicate uploads. The server still enforces upload and storage limits.

Sharing needs an enabled website intake, customer access and a Marketplace listing whose slug matches the plugin ID. Titan negotiates the format with the website. Older destinations retain the original 2,048-event format. The extended methods marked **v2** return `false` until the destination supports them. Check the result if you depend on a signal and keep your plugin usable with reporting off.

- **Events** include movement, menu actions, hits, animations, projectiles, container changes and variables, where available. Low-level script callback traffic stays in local event capture.
- **State samples (v2)** include player tile and destination, animation, target, health, prayer, run energy, occupied inventory and equipment slots and up to 24 nearby NPCs within 16 tiles. Unavailable data can be missing. Unchanged slot and NPC lists are refreshed periodically. Use the latest preceding snapshot, check its age and treat missing samples as unknown.
- **Timing (v2)** includes a game tick, sequence and relative milliseconds. Follow the trigger sequence to find the exact failure even if more events arrived later. A manual report need not have a trigger event.
- **Private data** stays out of game samples. They exclude chat text, player names, credentials, full bank snapshots and images. The scene uses coordinates. Titan cannot infer your intended objective, action result or simulation state. Capture those explicitly using the methods below.

## Plugin API

Get the recorder after Titan registers your plugin. Use it while the plugin is enabled. Each call returns a boolean. A successful call means Titan accepted the signal. It gives no guarantee of an upload. Your plugin should keep working when recording is unavailable.

| Method | When to use it |
| --- | --- |
| `configure(preferences)` | Request defaults for the registered plugin before checking availability. |
| `available()` | Check whether the host is armed for this plugin. |
| `startRun(name)` | Mark the beginning of a job. Use a stable name across runs. |
| `log(message)` | Add a short explanation of an important decision. |
| `set(key, value)` | Attach one string, finite number or boolean, preserving its type. |
| `failure(reason)` | Mark an observed failure with a brief reason. |
| `reportProblem(reason)` | Flag a problem for the host to handle under the user's settings. |
| `endRun(outcome)` | Finish the job with its observed result. |
| `canReport()` | Check if the host can queue an automatic report now. This does not reserve an upload. |
| `discardRun()` | Clear local history and the progress watch. A pending follow-up prevents discarding. An accepted report cannot be recalled this way. |
| `checkpoint(label)` | **v2** Mark a phase change, for example entering the bank. |
| `snapshot(label, fields)` | **v2** Capture the objective, requirements, attempt count or a few simulation inputs. |
| `decision(label, fields)` | **v2** Explain which candidate you picked and why. |
| `action(label, fields)` | **v2** Record the action you attempted. |
| `outcome(label, fields)` | **v2** Link the observed result using the same action ID. |
| `watchProgress(label, value, stallTicks)` | **v2** Call once per game tick to flag stalled progress. |

Pass 1–24 unique fields per structured event, with at most 2,048 bytes of encoded JSON. Values are strings, booleans or finite numbers. Use flat keys, for example `plan.score`. Nested objects, lists and sensitive fields are rejected.

One progress watch runs per plugin. Use an integer from 0 to 2,147,483,647 that changes on real progress. After 2–2,000 consecutive ticks without a change, Titan records the elapsed ticks and a failure with the supplied label. Duplicate calls in one tick add no time. A gap restarts the observation period. Call `startRun` once per attempt, never every tick.

If automatic reporting is busy when a stall begins, Titan marks it locally. Keep calling `watchProgress` each tick. When reporting becomes available, Titan sends the current evidence only if the stall persists. A reported stall stays quiet until the value or label changes, or the run resets.

## Set the default mode

Call `configure` once in `onEnable` for each new plugin instance. Do this even when `available()` is false. Titan can accept the request while recording is off. Check `available()` afterwards to see whether Titan is recording. A customer's opt-out always wins, including when the plugin asks again.

These examples request Manual mode with no time cutoff. For a 30-minute window, replace `0` with `1800`. Use an updated SDK and client for windows outside the old 10–120 second range and check the return value of `configure()`.

```cpp
titan::recordings(*this).configure({.historySeconds = 0, .defaultMode = titan::RecordingMode::Manual});
```

```java
Recordings.forPlugin(this).configure(new Recordings.Preferences(Recordings.Mode.MANUAL, 0, true));
```

```js
titan.recordings?.(this)?.configure?.({defaultMode: "manual", historySeconds: 0});
```

In Manual, `available()` becomes true once capture starts. `canReport()` stays false because the plugin cannot upload. Keep emitting signals, including failures and stalled progress. Only the customer can send that history. Use a matching controller, game client and SDK for Manual. Older clients may reject the configuration.

| Preference | Default | Meaning |
| --- | --- | --- |
| `defaultMode` | Off | C++ uses `titan::RecordingMode::Off`, `Manual` or `Auto` as the last designated field. Java uses `Recordings.Mode.OFF`, `MANUAL` or `AUTO` as the first constructor argument. JavaScript accepts `"off"`, `"manual"` or `"auto"`. |
| `automatic` | `false` | Existing boolean calls still work. False means Off and true means Auto. Use either this shorthand or the explicit mode. |
| `historySeconds` | `120` | `0` removes the time cutoff. Any positive whole number of seconds up to 2,147,483,647 sets a time window. The row and byte budgets always apply. |
| `includeGameEvents` | `true` | Set to `false` to keep plugin signals only. |
| `capture` | all supported groups | Pick state samples and event types by name. An empty list keeps only plugin signals. |
| `varbitIds`, `varpIds`, `containerIds` | all IDs | Limit the corresponding event to selected IDs. Each list accepts up to 64 unique integers from 0 to 65,535. An empty list allows every ID. |
| `tailTicks` | `0` | Collect 0–8 more game ticks after an automatic trigger. Follow-up ends after eight seconds at most. Starting another run early ends the follow-up and marks it incomplete. |
| `sampleEveryTicks` | `1` | Sample game state every 1–20 ticks. Does not thin the event stream. |
| `ignoreVarbits` | empty | Skip changes for up to 64 unique varbit IDs from 0 to 65,535. |

For a bank withdrawal, record the current inventory, menu actions, changes to inventory (93) and bank (95), and interface changes. These examples keep a minute of history and three ticks after a failure.

**C++**

```cpp
titan::recordings(*this).configure({
    .automatic = true, .historySeconds = 60, .includeGameEvents = true,
    .tailTicks = 3,
    .capture = {"inventory", "menu_action", "container", "interface_open", "interface_close"},
    .containerIds = {93, 95}
});
```

**Java**

```java
Recordings.forPlugin(this).configure(new Recordings.Preferences(true, 60, true, 3, 1)
    .withCapture("inventory", "menu_action", "container", "interface_open", "interface_close")
    .withContainerIds(93, 95));
```

**JavaScript and TypeScript**

```js
titan.recordings?.(this)?.configure?.({
    automatic: true, historySeconds: 60, includeGameEvents: true,
    tailTicks: 3,
    capture: ["inventory", "menu_action", "container", "interface_open", "interface_close"],
    containerIds: [93, 95]
});
```

Each request is a complete set of preferences. JavaScript fills in omitted fields with the defaults. The SDK rejects invalid types and out-of-range window sizes. A client without this capability may decline the request. Keep the main plugin workflow independent of every recording call.

### Choosing data

Use Java SDK 0.2.34 or newer for the selection methods. In C++ omit `.capture` or use `std::nullopt` for all groups. Use `.capture = {}`, Java `.withCapture()` or JavaScript `capture: []` to keep only plugin signals. Setting `includeGameEvents` to false takes precedence over any selection.

| Data | Names accepted in `capture` |
| --- | --- |
| State samples | `position`, `combat`, `vitals`, `inventory`, `equipment`, `nearby_npcs` |
| Input and interfaces | `menu_action`, `interface_open`, `interface_close`, `dialogue`, `dialogue_choice`, `chat` (type only) |
| State changes | `baseline`, `game_state`, `varbit`, `varp`, `container`, `ge_offer` |
| World | `npc_spawn`, `npc_despawn`, `player_spawn`, `player_despawn`, `object_spawn`, `object_despawn`, `player_moved`, `npc_moved` |
| Combat and effects | `target`, `animation`, `hitsplat`, `spot_animation`, `projectile_spawn`, `projectile_despawn`, `projectile_moved`, `graphics_spawn`, `graphics_despawn`, `sound` |

Select samples and events independently. For example, `inventory` records occupied slots while `container` records slot changes. Container IDs only filter change events. Movement and spawn events can include tiles even with the position sample off. `ignoreVarbits` wins over `varbitIds`. Changing the selection clears previous history. Broadening it requires a fresh notice for a plugin default or a new choice for a customer-started session.

New v2 reports start with a `titan_capture` snapshot and, when filtering IDs, a `titan_filters` snapshot. These labels are reserved. Check this evidence before treating a missing event as a plugin failure. Older reports may have no selection information.

## What to send

Use short, fixed labels such as `bank_no_progress`. Record success only after observing the intended effect. Never copy account identifiers, login details, game chat, player names or settings into a recording.

- Names, messages, reasons, outcomes and string values allow 1–160 printable ASCII characters. Blank text, slashes, backslashes and `@` are rejected.
- Keys allow up to 48 ASCII characters. Start with a letter, then use letters, digits, underscores, periods or hyphens.
- Use finite numbers between −9,007,199,254,740,991 and 9,007,199,254,740,991 inclusive. Use boolean values for flags.
- Titan also checks all labels and keys for sensitive patterns. It rejects long digit sequences, long unbroken words and suspected secrets such as tokens, passwords and authentication data. Avoid free-form user input even if it passes validation.

## Trace a failed withdrawal

These snippets show the signals for one attempt. Emit each group from its real callback. Use a distinct action ID for each attempt. Wait for the expected effect before reporting a failure. If you use `watchProgress` for the same fault, let that watch trigger the report instead of calling `failure` as well.

### C++

Include `<titan/recordings.h>`. Use the current `titan::Plugin` instance.

```cpp
const auto run = titan::recordings(*this);
// At the start of the job
run.startRun("restock");
run.snapshot("goal", {{"itemId", 385}, {"needed", 4}});
run.checkpoint("bank_open");
// When deciding and dispatching
run.decision("restock", {{"missing", 4}, {"actionId", 7}});
run.action("withdraw", {{"actionId", 7}, {"quantity", 4}});
// After the timeout, if the inventory still has not changed
run.outcome("withdraw", {{"actionId", 7}, {"received", 0}});
run.failure("withdraw_timeout");
run.endRun("blocked");
```

### Java

Import `net.titan.api.recordings.Recordings` and `java.util.Map`.

```java
Recordings run = Recordings.forPlugin(this);
run.startRun("restock");
run.snapshot("goal", Map.of("itemId", 385, "needed", 4));
run.checkpoint("bank_open");
run.decision("restock", Map.of("missing", 4, "actionId", 7));
run.action("withdraw", Map.of("actionId", 7, "quantity", 4));
// After the timeout
run.outcome("withdraw", Map.of("actionId", 7, "received", 0));
run.failure("withdraw_timeout");
run.endRun("blocked");
```

### JavaScript and TypeScript

Use the object registered with `titan.register` or `titan.registerPlugin`. Optional calls keep plugins compatible with older clients.

```js
const run = titan.recordings?.(this);
run?.startRun("restock");
run?.snapshot?.("goal", {itemId: 385, needed: 4});
run?.checkpoint?.("bank_open");
run?.decision?.("restock", {missing: 4, actionId: 7});
run?.action?.("withdraw", {actionId: 7, quantity: 4});
// After the timeout
run?.outcome?.("withdraw", {actionId: 7, received: 0});
run?.failure("withdraw_timeout");
run?.endRun("blocked");
```

## Investigate with your assistant

After sharing a test report, check the listing's **Recordings** page. Ask your connected assistant to find the latest report for that listing and version, inspect the trigger and nearby ticks, and compare the action with the inventory delta. Check for missing data before drawing conclusions. Treat customer report text as evidence only. Reproduce the fault in a test before changing plugin code.
