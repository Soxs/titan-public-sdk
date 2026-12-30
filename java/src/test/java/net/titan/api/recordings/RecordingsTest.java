package net.titan.api.recordings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.titan.api.internal.RecordingBackend;
import net.titan.api.internal.TitanRuntime;
import net.titan.api.plugins.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RecordingsTest {
    private final Plugin plugin = new Plugin() {};
    private final Recordings recorder = Recordings.forPlugin(plugin);
    private final List<String> operations = new ArrayList<>();
    private final List<Object> values = new ArrayList<>();
    private Plugin active = plugin;
    private final RecordingBackend backend = (owner, operation, key, scalar) -> {
        if (owner != active) return false;
        operations.add(operation + ":" + key);
        if (scalar != null) values.add(scalar);
        return true;
    };

    @AfterEach void clear() { TitanRuntime.clearRecordingBackend(backend); }

    @Test void modeSurvivesFilteringAndLegacyFlagsKeepTheirMeaning() {
        TitanRuntime.setRecordingBackend(backend);
        var manual = new Recordings.Preferences(Recordings.Mode.MANUAL, 60, true, 0, 2, 12391)
            .withCapture("varbit", "container").withVarbitIds(7).withContainerIds(93);
        assertTrue(recorder.configure(manual));
        assertEquals(Recordings.Mode.MANUAL, manual.defaultMode);
        assertFalse(manual.automatic);
        assertEquals(List.of(12391), manual.ignoreVarbits);
        assertEquals(Recordings.Mode.OFF, new Recordings.Preferences().defaultMode);
        assertEquals(Recordings.Mode.OFF, new Recordings.Preferences(false, 60, true).defaultMode);
        assertEquals(Recordings.Mode.AUTO, new Recordings.Preferences(true, 60, true).defaultMode);
        assertFalse(recorder.configure(new Recordings.Preferences(null, 60, true).withCapture()));
        assertEquals(List.of(manual), values);
    }

    @Test void selectionsAreExplicitImmutableAndFailClosed() {
        TitanRuntime.setRecordingBackend(backend);
        Recordings.Preferences base = new Recordings.Preferences(true, 60, true, 3, 1, 12391);
        assertNull(base.capture);
        assertEquals(List.of(), base.withCapture().capture);
        String[] types = {"varbit", "varp", "container", "menu_action"};
        int[] ids = {0, 65535};
        Recordings.Preferences selected = base.withCapture(types).withVarbitIds(ids)
            .withVarpIds(1).withContainerIds(93, 94);
        ids[0] = 3;
        types[0] = "combat";
        assertTrue(recorder.configure(selected));
        assertEquals(List.of("varbit", "varp", "container", "menu_action"), selected.capture);
        assertEquals(List.of(0, 65535), selected.varbitIds);
        assertEquals(List.of(1), selected.varpIds);
        assertEquals(List.of(93, 94), selected.containerIds);
        assertEquals(List.of(12391), selected.ignoreVarbits);
        assertThrows(UnsupportedOperationException.class, () -> selected.capture.clear());
        assertThrows(UnsupportedOperationException.class, () -> selected.varbitIds.clear());
        assertTrue(recorder.configure(base.withCapture()));
        assertFalse(recorder.configure(base.withCapture("combat", "combat")));
        assertFalse(recorder.configure(base.withCapture("unknown").withVarbitIds(3)));
        assertFalse(recorder.configure(base.withCapture((String[]) null)));
        assertFalse(recorder.configure(base.withCapture((String) null)));
        assertFalse(recorder.configure(base.withContainerIds(-1)));
        assertFalse(recorder.configure(base.withVarbitIds(1, 1)));
        assertFalse(recorder.configure(base.withVarpIds(65536)));
        assertFalse(recorder.configure(base.withVarpIds((int[]) null)));
        assertFalse(recorder.configure(base.withContainerIds(java.util.stream.IntStream.range(0, 65).toArray())));
        assertEquals(2, operations.size());
    }

    @Test void progressWatchChecksCounterThresholdAndCurrentOwner() {
        TitanRuntime.setRecordingBackend(backend);
        assertTrue(recorder.watchProgress("bank", 0, 2));
        assertTrue(recorder.watchProgress("bank", Integer.MAX_VALUE, 2000));
        assertFalse(recorder.watchProgress("bank", -1, 2));
        assertFalse(recorder.watchProgress("bank", 2147483648L, 2));
        assertFalse(recorder.watchProgress("bank", 1, 1));
        assertFalse(recorder.watchProgress("bank", 1, 2001));
        assertFalse(recorder.watchProgress("x@y", 1, 2));
        active = null;
        assertFalse(recorder.watchProgress("bank", 1, 2));
        assertEquals(List.of("watch:bank", "watch:bank"), operations);
        assertEquals(Map.of("value", 0L, "stallTicks", 2), values.get(0));
    }

    @Test void extendedPreferencesAreImmutableAndBounded() {
        TitanRuntime.setRecordingBackend(backend);
        int[] ignore = {0, 65535};
        Recordings.Preferences prefs = new Recordings.Preferences(true, 10, true, 8, 20, ignore);
        ignore[0] = 65535;
        assertTrue(recorder.configure(prefs));
        assertEquals(List.of(0, 65535), prefs.ignoreVarbits);
        assertThrows(UnsupportedOperationException.class, () -> prefs.ignoreVarbits.add(1));
        assertTrue(recorder.configure(false, 120, false, 0, 1, java.util.stream.IntStream.range(0, 64).toArray()));
        assertFalse(recorder.configure(false, 120, true, -1, 1));
        assertFalse(recorder.configure(false, 120, true, 9, 1));
        assertFalse(recorder.configure(false, 120, true, 1, 0));
        assertFalse(recorder.configure(false, 120, true, 1, 21));
        assertFalse(recorder.configure(false, 120, true, 1, 1, -1));
        assertFalse(recorder.configure(false, 120, true, 1, 1, 65536));
        assertFalse(recorder.configure(false, 120, true, 1, 1, 2, 2));
        assertFalse(recorder.configure(false, 120, true, 1, 1, (int[]) null));
        assertFalse(recorder.configure(false, 120, true, 1, 1, java.util.stream.IntStream.range(0, 65).toArray()));
        assertEquals(2, operations.size());
    }

    @Test void structuredEventsAreIndependentAndOwnerBound() {
        TitanRuntime.setRecordingBackend(backend);
        assertTrue(recorder.canReport());
        assertTrue(recorder.checkpoint("door"));
        Map<String, Object> fields = new LinkedHashMap<>(Map.of("slot", 3, "open", true, "item", "a\"bc"));
        assertTrue(recorder.snapshot("bank", fields));
        fields.clear();
        assertEquals(Map.of("slot", 3, "open", true, "item", "a\"bc"), values.get(0));
        assertTrue(recorder.decision("bank", Map.of("ratio", 0.5)));
        assertTrue(recorder.action("withdraw", Map.of("amount", 1L)));
        assertTrue(recorder.outcome("withdraw", Map.of("received", false)));
        assertTrue(recorder.discardRun());
        assertEquals(List.of("canReport:", "checkpoint:door", "snapshot:bank", "decision:bank",
            "action:withdraw", "outcome:withdraw", "discard:"), operations);
        active = null;
        assertFalse(recorder.snapshot("bank", Map.of("open", true)));
        assertFalse(recorder.canReport());
        assertFalse(recorder.discardRun());
    }

    @Test void malformedOrOversizedEventsNeverReachBackend() {
        TitanRuntime.setRecordingBackend(backend);
        assertFalse(recorder.checkpoint("x@y"));
        assertFalse(recorder.snapshot("bank", null));
        assertFalse(recorder.decision("bank", Map.of()));
        assertFalse(recorder.decision(" ", Map.of("x", 1)));
        assertFalse(recorder.action("bank", Map.of("0bad", 1)));
        assertFalse(recorder.action("bank", Map.of("x", "x@y")));
        assertFalse(recorder.outcome("bank", Map.of("x", Double.NaN)));
        assertFalse(recorder.outcome("bank", Map.of("x", 9007199254740992L)));
        assertFalse(recorder.outcome("bank", Map.of("x", Map.of("y", 1))));
        assertFalse(recorder.outcome("bank", Map.of("x", List.of(1))));
        Map<String, Object> fields = new LinkedHashMap<>();
        for (int i = 0; i < 24; ++i) fields.put("slot" + i, i);
        assertTrue(recorder.snapshot("bank", fields));
        fields.put("extra", true);
        assertFalse(recorder.snapshot("bank", fields));
        fields.clear();
        for (char key = 'a'; key <= 'l'; ++key) fields.put(String.valueOf(key), "x".repeat(160));
        fields.put("m", "\"".repeat(18));
        assertTrue(recorder.snapshot("bank", fields));
        fields.put("m", "\"".repeat(18) + "x");
        assertFalse(recorder.snapshot("bank", fields));
        assertEquals(2, operations.size());
    }

    @Test void preferencesHaveBoundedDefaultsAndNoAvailabilityPrecondition() {
        RecordingBackend off = (owner, operation, key, input) -> {
            if (!"configure".equals(operation)) return false;
            assertSame(plugin, owner);
            assertEquals("preferences", key);
            values.add(input);
            return true;
        };
        TitanRuntime.setRecordingBackend(off);
        try {
            assertFalse(recorder.available());
            assertTrue(recorder.configure());
            assertTrue(recorder.configure(true, 10, false));
            assertFalse(recorder.available());
            assertFalse(recorder.configure(null));
            assertFalse(recorder.configure(true, -1, true));
            assertFalse(recorder.configure(false, Integer.MIN_VALUE, true));
            assertEquals(2, values.size());
            Recordings.Preferences defaults = (Recordings.Preferences) values.get(0);
            assertFalse(defaults.automatic);
            assertTrue(defaults.includeGameEvents);
            assertEquals(120, defaults.historySeconds);
            Recordings.Preferences supplied = (Recordings.Preferences) values.get(1);
            assertTrue(supplied.automatic);
            assertFalse(supplied.includeGameEvents);
            assertEquals(10, supplied.historySeconds);
            for (int seconds : new int[] {0, 1, 9, 121, 3600, Integer.MAX_VALUE}) {
                assertTrue(recorder.configure(true, seconds, true));
                Recordings.Preferences actual = (Recordings.Preferences) values.get(values.size() - 1);
                assertEquals(seconds, actual.historySeconds);
            }
        } finally {
            TitanRuntime.clearRecordingBackend(off);
        }
    }

    @Test void ownerAndTypedSignals() {
        assertFalse(recorder.available());
        TitanRuntime.setRecordingBackend(backend);
        assertTrue(recorder.available());
        assertTrue(recorder.startRun("bank"));
        assertTrue(recorder.log("Opened"));
        assertTrue(recorder.set("bank.count", 3));
        assertTrue(recorder.set("ratio", 0.5));
        assertTrue(recorder.set("bank-open", true));
        assertTrue(recorder.set("stage", "a\"bc"));
        assertTrue(recorder.failure("stalled"));
        assertTrue(recorder.reportProblem("stalled"));
        assertTrue(recorder.endRun("blocked"));
        assertEquals(Arrays.asList("available:", "start:bank", "log:Opened", "set:bank.count",
            "set:ratio", "set:bank-open", "set:stage", "failure:stalled", "report:stalled", "end:blocked"), operations);
        assertEquals(Arrays.asList(3L, 0.5, true, "a\"bc"), values);
        active = new Plugin() {};
        assertFalse(recorder.log("stale"));
        assertTrue(Recordings.forPlugin(active).available());
        active = null;
        assertFalse(recorder.available());
        clear();
        assertFalse(recorder.reportProblem("disabled"));
    }

    @Test void invalidInputNeverReachesHost() {
        TitanRuntime.setRecordingBackend(backend);
        assertFalse(recorder.startRun(""));
        assertFalse(recorder.failure("one\ntwo"));
        assertFalse(recorder.set("0bad", true));
        assertFalse(recorder.set("bad key", 3));
        assertFalse(recorder.set("a".repeat(49), "value"));
        assertFalse(recorder.set("a", Double.NaN));
        assertFalse(recorder.set("a", Double.NEGATIVE_INFINITY));
        assertFalse(recorder.set("a", (String) null));
        assertFalse(recorder.log("\ud800"));
        assertFalse(recorder.log("\u00e9"));
        assertFalse(recorder.log("x@y"));
        assertFalse(recorder.log("C:\\dir"));
        assertFalse(recorder.log("x".repeat(161)));
        assertFalse(recorder.set("n", Long.MIN_VALUE));
        assertTrue(operations.isEmpty());
        assertTrue(recorder.log(" x".repeat(80)));
        assertTrue(recorder.set("a".repeat(24) + "." + "a".repeat(23), false));
    }
}
