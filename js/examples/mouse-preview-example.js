// Enable this plugin, open its settings and press "Offer sample rectangle".
// In Mouse Settings > Target previews > From plugins, open the offer within
// 30 seconds. The preview runs in the controller and leaves the cursor alone.
class MousePreviewExample extends titan.Plugin {
    id = "mouse_preview_example";
    name = "Mouse preview example";
    description = "Inspect a sample rectangle in Mouse Settings > Target previews > From plugins.";
    ticket = 0;

    offer = this.buttonSetting({
        key: "offer", name: "Offer sample rectangle",
        onClick: () => {
            if (!titan.mousePreview) {
                titan.log("This client does not support target previews.");
                return;
            }
            const rect = { x: 220, y: 145, width: 80, height: 40 };
            const ticket = titan.mousePreview.submit(this, rect, "Sample rectangle");
            if (!ticket) {
                titan.log("The sample preview is unavailable.");
                return;
            }
            this.ticket = ticket;
            titan.log("Open Mouse Settings > Target previews > From plugins within 30 seconds.");
        }
    });
    inspect = this.buttonSetting({
        key: "inspect", name: "Log preview status",
        onClick: () => titan.log(this.ticket
            ? "Preview status is " + titan.mousePreview.status(this, this.ticket) + "."
            : "Offer a sample rectangle first.")
    });
    withdraw = this.buttonSetting({
        key: "withdraw", name: "Withdraw preview", onClick: () => this.cancelPreview()
    });

    cancelPreview() {
        if (this.ticket) titan.mousePreview.cancel(this, this.ticket);
        this.ticket = 0;
    }
    onDisable() { this.cancelPreview(); }
}
titan.register(new MousePreviewExample());
