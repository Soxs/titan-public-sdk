// While logged in, press "Offer sample rectangle" in the plugin settings.
// In the game window, open Pointer assist and check the highlighted rectangle.
// A local mouse click on Move once starts a single move. It never clicks the target.
class MouseAssistExample extends titan.Plugin {
    id = "mouse_assist_example";
    name = "Pointer assist example";
    description = "Offer a canvas rectangle for one pointer move that you start in the game window.";
    ticket = 0;

    offer = this.buttonSetting({
        key: "offer", name: "Offer sample rectangle",
        onClick: () => {
            if (!titan.mouseAssist) {
                titan.log("This client does not support pointer assist.");
                return;
            }
            const target = { x: 220, y: 145, width: 56, height: 32 };
            const ticket = titan.mouseAssist.offer(this, target, "Find the sample rectangle");
            if (!ticket) {
                titan.log("Offer unavailable. Check that you are logged in.");
                return;
            }
            this.ticket = ticket;
            titan.log("Open Pointer assist in the game window within 30 seconds. Review the highlight before choosing Move once.");
        }
    });
    inspect = this.buttonSetting({
        key: "inspect", name: "Log assist status",
        onClick: () => titan.log(this.ticket
            ? "Pointer assist is " + titan.mouseAssist.status(this, this.ticket) + "."
            : "Offer a sample rectangle first.")
    });
    withdraw = this.buttonSetting({
        key: "withdraw", name: "Cancel offer",
        onClick: () => {
            if (!this.ticket) {
                titan.log("Offer a sample rectangle first.");
                return;
            }
            titan.log(titan.mouseAssist.cancel(this, this.ticket)
                ? "Offer canceled." : "This offer is no longer active.");
        }
    });

    onDisable() {
        if (this.ticket) titan.mouseAssist.cancel(this, this.ticket);
        this.ticket = 0;
    }
}
titan.register(new MouseAssistExample());
