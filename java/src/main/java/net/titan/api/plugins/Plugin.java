package net.titan.api.plugins;

import net.titan.api.overlay.OverlayLayer;
import net.titan.api.panel.Panel;
import net.titan.api.panel.PanelValue;

public interface Plugin {
    /** A validated page message, dispatched on the game thread while enabled. */
    default void onHtmlPanelMessage(String panelId, net.titan.api.html.HtmlMessage message) {}

    /** A validated overlay message, dispatched separately from sidebar messages. */
    default void onHtmlOverlayMessage(String overlayId, net.titan.api.html.HtmlMessage message) {}
    default void onLoad() {}
    default void onUnload() {}
    default void onEnable() {}
    default void onDisable() {}
    default void renderOverlay(OverlayLayer layer) {}

    /**
     * Optional Titan MCP interface. Called on the game thread while this
     * plugin is enabled. Return promptly and advance longer tasks on ticks.
     * Declare allowed actions in {@code describe}, publish progress in
     * {@code observe}, and handle {@code act} and {@code stop} requests.
     * The host implements waits by observing progress.
     *
     * @param operation one of {@code describe}, {@code observe}, {@code act}, {@code stop}
     * @param inputJson a JSON object with the operation's arguments
     * @return a JSON object of at most 40 KiB in UTF-8, or null to opt out
     */
    default String onAutomation(String operation, String inputJson) { return null; }

    /// Build the content for the side panel identified by {@code panelId}
    /// (declared via {@link SidePanel}). Called every frame the panel is
    /// visible; append commands to {@code panel} using its fluent builder.
    default void buildPanel(String panelId, Panel panel) {}

    /// Handle a control interaction (button click, checkbox toggle, slider
    /// change, text submit, ...) inside the panel identified by
    /// {@code panelId}. {@code actionId} matches the id supplied when the
    /// control was appended in {@link #buildPanel}.
    default void onPanelAction(String panelId, int actionId, PanelValue value) {}
}
