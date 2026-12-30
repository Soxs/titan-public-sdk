// Enabling this example alone does nothing. Start the wait from its settings.
// Turn on Moves and select Auto in Mouse Settings > Between actions.
// The default settings allow both waits without a separate plugin approval.
class PassiveMouseExample extends titan.Plugin {
    id = "passive_mouse_example";
    name = "Passive mouse example";
    description = "Request movement during a 30-second wait. No clicks or game actions.";
    until = 0;

    start = this.buttonSetting({
        key: "start", name: "Start a 30-second wait",
        onClick: () => {
            if (!titan.passiveMouse || !titan.state.login.isLoggedIn) {
                titan.log("Use a client with passive mouse support and log in first.");
                return;
            }
            this.until = Date.now() + 30000;
            this.target = null;
            this.renew();
        }
    });
    aimButton = this.buttonSetting({
        key: "aim", name: "Start a 30-second aimed wait",
        onClick: () => {
            if (!titan.passiveMouse || !titan.state.login.isLoggedIn) {
                titan.log("Use a client with passive mouse support and log in first.");
                return;
            }
            this.until = Date.now() + 30000;
            // An example destination near the centre of a fixed-size canvas.
            // Any preview target type works: NPCs, objects, widgets, points...
            this.target = { x: 340, y: 200, width: 80, height: 60 };
            this.renew();
        }
    });
    stop = this.buttonSetting({
        key: "stop", name: "End wait", onClick: () => this.endWait()
    });

    renew() {
        const remaining = this.until - Date.now();
        if (remaining <= 0) return this.endWait();
        // The default renewal lasts 1,800 ms. Shorten it for the final ticks.
        const ms = Math.min(1800, remaining);
        // Auto follows this preference. Off, Low, Normal and High override it.
        const accepted = this.target
            ? titan.passiveMouse.request(this, this.target, "Example aim", ms, "high")
            : titan.passiveMouse.request(this, "Example wait", ms, "low");
        if (!accepted) this.endWait();
    }
    endWait() {
        if (this.until) titan.passiveMouse.cancel(this);
        this.until = 0;
        this.target = null;
    }
    onGameTick() { if (this.until) this.renew(); }
    onDisable() { this.endWait(); }
    onGameStateChanged(event) {
        if (event.newState !== titan.LoginGameState.LoggedIn) this.endWait();
    }
}
titan.register(new PassiveMouseExample());
