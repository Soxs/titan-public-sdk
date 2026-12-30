package net.titan.api.recordings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import net.titan.api.internal.RecordingBackend;
import net.titan.api.internal.TitanRuntime;
import net.titan.api.plugins.Plugin;

/**
 * Signals for one enabled plugin. A true result means Titan accepted the
 * signal. Capture and sharing remain under the user's control. Keep account,
 * chat and personal data out of names, messages, reasons and context.
 */
public final class Recordings {
    private static final Pattern KEY = Pattern.compile("[A-Za-z][A-Za-z0-9_.-]{0,47}");
    private static final long MAX_NUMBER = 9007199254740991L;
    private final Plugin owner;

    private Recordings(Plugin owner) { this.owner = Objects.requireNonNull(owner); }
    public static Recordings forPlugin(Plugin owner) { return new Recordings(owner); }

    /** MANUAL keeps recent activity in the tab until the customer sends a report. */
    public enum Mode { OFF, MANUAL, AUTO }

    /** Requested defaults. The customer's recording choices always take priority. */
    public static final class Preferences {
        /** Names accepted by withCapture. Chat and dialogue events contain metadata only. */
        public static final Set<String> CAPTURE_TYPES = Set.of(
            "position", "combat", "vitals", "inventory", "equipment", "nearby_npcs",
            "baseline", "chat", "menu_action", "varbit", "game_state", "container", "ge_offer",
            "npc_spawn", "npc_despawn", "player_spawn", "player_despawn", "object_spawn", "object_despawn",
            "target", "animation", "hitsplat", "spot_animation", "projectile_spawn", "projectile_despawn",
            "projectile_moved", "graphics_spawn", "graphics_despawn", "sound", "varp", "player_moved",
            "npc_moved", "interface_open", "interface_close", "dialogue", "dialogue_choice");

        public final Mode defaultMode;
        /** Legacy flag, true only for Mode.AUTO. */
        public final boolean automatic;
        /** Rolling history in seconds. Zero disables age expiry. Event and byte budgets still apply. */
        public final int historySeconds;
        public final boolean includeGameEvents;
        public final int tailTicks;
        public final int sampleEveryTicks;
        public final List<Integer> ignoreVarbits;
        /** Null for host defaults. An empty list limits recording to plugin signals. */
        public final List<String> capture;
        public final List<Integer> varbitIds;
        public final List<Integer> varpIds;
        public final List<Integer> containerIds;
        private final boolean validFilters;

        public Preferences() { this(Mode.OFF, 120, true); }
        public Preferences(boolean automatic, int historySeconds, boolean includeGameEvents) {
            this(automatic, historySeconds, includeGameEvents, 0, 1);
        }
        public Preferences(boolean automatic, int historySeconds, boolean includeGameEvents,
                           int tailTicks, int sampleEveryTicks, int... ignoreVarbits) {
            this(automatic ? Mode.AUTO : Mode.OFF, historySeconds, includeGameEvents,
                 tailTicks, sampleEveryTicks, ignoreVarbits);
        }
        public Preferences(Mode defaultMode, int historySeconds, boolean includeGameEvents) {
            this(defaultMode, historySeconds, includeGameEvents, 0, 1);
        }
        public Preferences(Mode defaultMode, int historySeconds, boolean includeGameEvents,
                           int tailTicks, int sampleEveryTicks, int... ignoreVarbits) {
            this.defaultMode = defaultMode;
            this.automatic = defaultMode == Mode.AUTO;
            this.historySeconds = historySeconds;
            this.includeGameEvents = includeGameEvents;
            this.tailTicks = tailTicks;
            this.sampleEveryTicks = sampleEveryTicks;
            List<Integer> ignored = ids(ignoreVarbits);
            this.validFilters = ignored != null;
            this.ignoreVarbits = ignored == null ? List.of() : ignored;
            this.capture = null;
            this.varbitIds = this.varpIds = this.containerIds = List.of();
        }

        private Preferences(Preferences source, List<String> capture, List<Integer> varbitIds,
                            List<Integer> varpIds, List<Integer> containerIds, boolean validCapture) {
            this.defaultMode = source.defaultMode;
            this.automatic = source.automatic;
            this.historySeconds = source.historySeconds;
            this.includeGameEvents = source.includeGameEvents;
            this.tailTicks = source.tailTicks;
            this.sampleEveryTicks = source.sampleEveryTicks;
            this.ignoreVarbits = source.ignoreVarbits;
            this.capture = capture;
            this.varbitIds = varbitIds == null ? List.of() : varbitIds;
            this.varpIds = varpIds == null ? List.of() : varpIds;
            this.containerIds = containerIds == null ? List.of() : containerIds;
            this.validFilters = source.validFilters && validCapture && varbitIds != null &&
                varpIds != null && containerIds != null;
        }

        private static List<Integer> ids(int[] values) {
            if (values == null || values.length > 64) return null;
            List<Integer> ids = new ArrayList<>(values.length);
            for (int id : values) {
                if (id < 0 || id > 65535 || ids.contains(id)) return null;
                ids.add(id);
            }
            return Collections.unmodifiableList(ids);
        }

        /**
         * Select only the named game events and samples. Call with no arguments
         * for plugin signals only. Setting includeGameEvents to false wins.
         */
        public Preferences withCapture(String... types) {
            List<String> selected = new ArrayList<>();
            boolean valid = types != null && types.length <= CAPTURE_TYPES.size();
            if (valid) for (String type : types) {
                if (type == null || !CAPTURE_TYPES.contains(type) || selected.contains(type)) {
                    valid = false;
                    break;
                }
                selected.add(type);
            }
            return new Preferences(this, Collections.unmodifiableList(selected),
                varbitIds, varpIds, containerIds, valid);
        }

        /** Limit varbit events. With no IDs all are eligible, except ignored IDs. */
        public Preferences withVarbitIds(int... values) {
            return new Preferences(this, capture, ids(values), varpIds, containerIds, true);
        }

        /** Limit whole-varp events. With no IDs all are eligible. */
        public Preferences withVarpIds(int... values) {
            return new Preferences(this, capture, varbitIds, ids(values), containerIds, true);
        }

        /** Limit container change events independently of inventory and equipment samples. */
        public Preferences withContainerIds(int... values) {
            return new Preferences(this, capture, varbitIds, varpIds, ids(values), true);
        }

        public boolean valid() {
            return defaultMode != null && validFilters && historySeconds >= 0 &&
                tailTicks >= 0 && tailTicks <= 8 && sampleEveryTicks >= 1 && sampleEveryTicks <= 20;
        }
    }

    /** Call on enable, before available(). Acceptance does not mean capture is active. */
    public boolean configure(Preferences preferences) {
        return preferences != null && preferences.valid() && send("configure", "preferences", preferences);
    }
    public boolean configure(boolean automatic, int historySeconds, boolean includeGameEvents) {
        return configure(new Preferences(automatic, historySeconds, includeGameEvents));
    }
    public boolean configure(boolean automatic, int historySeconds, boolean includeGameEvents,
                             int tailTicks, int sampleEveryTicks, int... ignoreVarbits) {
        return configure(new Preferences(automatic, historySeconds, includeGameEvents,
                                         tailTicks, sampleEveryTicks, ignoreVarbits));
    }
    public boolean configure() { return configure(new Preferences()); }
    public boolean available() { return send("available", "", null); }
    /** True if the host can queue an automatic report at this moment. */
    public boolean canReport() { return send("canReport", "", null); }
    public boolean startRun(String name) { return note("start", name); }
    public boolean log(String message) { return note("log", message); }
    public boolean checkpoint(String label) { return note("checkpoint", label); }
    /** Call every game tick. One unchanged label and counter can trigger one failure. */
    public boolean watchProgress(String label, long value, int stallTicks) {
        if (!printable(label) || value < 0 || value > Integer.MAX_VALUE || stallTicks < 2 || stallTicks > 2000)
            return false;
        return send("watch", label, Map.of("value", value, "stallTicks", stallTicks));
    }
    public boolean snapshot(String label, Map<String, ?> fields) { return event("snapshot", label, fields); }
    public boolean decision(String label, Map<String, ?> fields) { return event("decision", label, fields); }
    public boolean action(String label, Map<String, ?> fields) { return event("action", label, fields); }
    public boolean outcome(String label, Map<String, ?> fields) { return event("outcome", label, fields); }
    public boolean failure(String reason) { return note("failure", reason); }
    public boolean reportProblem(String reason) { return note("report", reason); }
    public boolean endRun(String outcome) { return note("end", outcome); }
    /** Clears run history without cancelling uploads already in the queue. */
    public boolean discardRun() { return send("discard", "", null); }
    public boolean set(String key, String value) { return printable(value) && context(key, value); }
    public boolean set(String key, long value) { return value >= -MAX_NUMBER && value <= MAX_NUMBER && context(key, value); }
    public boolean set(String key, double value) { return Math.abs(value) <= MAX_NUMBER && context(key, value); }
    public boolean set(String key, boolean value) { return context(key, value); }

    private static boolean printable(String text) {
        if (text == null || text.length() > 160 || text.isBlank()) return false;
        for (int i = 0; i < text.length(); ++i) {
            char c = text.charAt(i);
            if (c < 32 || c > 126 || c == '@' || c == '/' || c == '\\') return false;
        }
        return true;
    }

    private boolean note(String operation, String text) {
        return printable(text) && send(operation, text, null);
    }

    private boolean event(String operation, String label, Map<String, ?> fields) {
        if (!printable(label) || fields == null || fields.isEmpty() || fields.size() > 24) return false;
        Map<String, Object> copy = new LinkedHashMap<>();
        // Keys and labels are printable ASCII. Only double quotes require escaping.
        int bytes = 2;
        for (Map.Entry<?, ?> entry : fields.entrySet()) {
            if (!(entry.getKey() instanceof String) || copy.size() >= 24) return false;
            String key = (String) entry.getKey();
            if (!KEY.matcher(key).matches() || copy.containsKey(key)) return false;
            Object value = entry.getValue();
            bytes += key.length() + 3 + (copy.isEmpty() ? 0 : 1);
            if (value instanceof String) {
                String text = (String) value;
                if (!printable(text)) return false;
                bytes += 2 + text.length();
                for (int i = 0; i < text.length(); ++i) if (text.charAt(i) == '"') ++bytes;
            } else if (value instanceof Boolean) {
                bytes += (Boolean) value ? 4 : 5;
            } else if (value instanceof Byte || value instanceof Short || value instanceof Integer ||
                       value instanceof Long || value instanceof Float || value instanceof Double) {
                double number = ((Number) value).doubleValue();
                if (!Double.isFinite(number) || Math.abs(number) > MAX_NUMBER) return false;
                bytes += value.toString().length();
            } else return false;
            if (bytes > 2048) return false;
            copy.put(key, value);
        }
        return !copy.isEmpty() && send(operation, label, Collections.unmodifiableMap(copy));
    }

    private boolean context(String key, Object value) {
        return key != null && KEY.matcher(key).matches() && send("set", key, value);
    }

    private boolean send(String operation, String key, Object value) {
        RecordingBackend backend = TitanRuntime.getRecordingBackend();
        return backend != null && backend.recordingSignal(owner, operation, key, value);
    }
}
