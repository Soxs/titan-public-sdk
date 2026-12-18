package net.titan.api.panel;

/// What a {@link Panel#row} shows besides its title. Every part is optional.
/// Mirrors the native {@code titan::PanelRow}. SDK 197.
public final class PanelRow {
    String subtitle = "";
    String icon = "";
    String badge = "";
    PanelTone badgeTone = PanelTone.NEUTRAL;
    String button = "";
    int buttonAction = -1;
    private boolean selected;
    private boolean expandable;
    private boolean expanded;

    /// Small muted line under the title.
    public PanelRow subtitle(String text) { subtitle = oneLine(text); return this; }

    /// Icon spec, such as {@code lucide:user}.
    public PanelRow icon(String spec) { icon = oneLine(spec); return this; }

    /// Short state, such as "Active".
    public PanelRow badge(String text, PanelTone tone) {
        badge = oneLine(text);
        badgeTone = tone == null ? PanelTone.NEUTRAL : tone;
        return this;
    }

    /// A button at the right end, which fires its own action.
    public PanelRow button(String label, int actionId) {
        button = oneLine(label);
        buttonAction = actionId;
        return this;
    }

    /// The one in use: an accent rail down its left side.
    public PanelRow selected(boolean on) { selected = on; return this; }

    /// Draws a chevron, pointing down while {@code open}. You draw the details.
    public PanelRow expandable(boolean open) { expandable = true; expanded = open; return this; }

    int flags() { return (selected ? 1 : 0) | (expandable ? 2 : 0) | (expanded ? 4 : 0); }

    private static String oneLine(String text) {
        return text == null ? "" : text.replace('\n', ' ').replace('\r', ' ');
    }
}
