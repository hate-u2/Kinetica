package com.ilyu2.kinetica;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

// Reset confirm
// you wait 5 seconds before you can confirm, so you don't wipe your settings by accident
public final class ResetScreen extends Screen {
    private final Screen parent;
    private final long opened = System.nanoTime();
    private Button confirm;

    public ResetScreen(Screen parent) {
        super(Component.literal("Reset all settings?"));
        this.parent = parent;
    }

    protected void init() {
        int width = Math.min(150, (this.width - 24) / 2), y = this.height / 2 + 20;
        this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> this.onClose())
                .bounds(this.width / 2 - width - 4, y, width, 20).build());
        this.confirm = this.addRenderableWidget(Button.builder(Component.literal("Confirm"), b -> {
            if (this.secondsLeft() > 0) return;
            Defaults.resetAll();
            this.minecraft.gui.setScreen(new SetupScreen(null));
        }).bounds(this.width / 2 + 4, y, width, 20).build());
        this.countDown();
    }

    private int secondsLeft() {
        return (int) Math.max(0, Math.ceil(5 - (System.nanoTime() - this.opened) / 1.0e9));
    }

    private void countDown() {
        int left = this.secondsLeft();
        this.confirm.active = left == 0;
        this.confirm.setMessage(Component.literal(left > 0 ? "Confirm (" + left + ")" : "\u00a7cConfirm"));
    }

    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        this.countDown();
        int middle = this.width / 2, h = this.height;
        g.fill(0, 0, this.width, h, 0xF00B0B12);
        g.centeredText(this.font, this.title, middle, h / 2 - 40, 0xFFFF6B6B);
        g.centeredText(this.font, "Every Kinetica setting goes back to default.", middle, h / 2 - 20, 0xFFFFFFFF);
        g.centeredText(this.font, "You can't undo this.", middle, h / 2 - 6, 0xFFFFFFFF);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    public void onClose() { this.minecraft.gui.setScreen(this.parent); }
    public boolean isPauseScreen() { return false; }
}
