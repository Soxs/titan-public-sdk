package net.titan.api.panel;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/// The same calls and values as the last part of tests/panel_builder_tests.cpp.
class PanelCompactControlsTest {
    @Test void matchesTheNativeBuilder() {
        Panel panel = new Panel();
        panel.row("Main", 7001, new PanelRow().subtitle("Jagex\nDirect").icon("lucide:user")
                        .badge("Active", PanelTone.SUCCESS).button("Use", 1001).selected(true).expandable(true))
                .row("Plain", 5)
                .iconButton("lucide:plus", "Add an account", 31)
                .segmented("Kind", 18, List.of("Username", "Jagex tokens"), 1)
                .search("Find an account", 30, "ir")
                .checkbox("Enter bank PIN for me", 6001, true, "Typed for you.");
        List<PanelElement> e = panel.elements();
        assertEquals(6, e.size());
        assertEquals(PanelElementType.ROW, e.get(0).type);
        assertEquals(7001, e.get(0).actionId);
        assertEquals(1001, e.get(0).intVal);
        assertEquals(7, e.get(0).intVal2);
        assertEquals(3, e.get(0).intVal3);
        assertEquals("lucide:user\nActive\nUse\nJagex Direct", e.get(0).textSecondary);
        assertEquals(-1, e.get(1).intVal);
        assertEquals("\n\n\n", e.get(1).textSecondary);
        assertEquals(PanelElementType.ICON_BUTTON, e.get(2).type);
        assertEquals(4, e.get(2).intVal3);
        assertEquals(PanelElementType.SEGMENTED, e.get(3).type);
        assertEquals("Username\nJagex tokens", e.get(3).textSecondary);
        assertEquals(PanelElementType.SEARCH, e.get(4).type);
        assertEquals("ir", e.get(4).textSecondary);
        assertEquals("Typed for you.", e.get(5).textSecondary);
    }
}
