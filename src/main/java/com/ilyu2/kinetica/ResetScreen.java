package com.ilyu2.kinetica;

import net.minecraft.*;

// Reset confirm
// you wait 5 seconds before you can confirm, so you don't wipe your settings by accident
public final class ResetScreen extends class_437 {
    private final class_437 parent;
    private final long opened = System.nanoTime();
    private class_4185 confirm;

    public ResetScreen(class_437 parent) {
        super(class_2561.method_43470("Reset all settings?"));
        this.parent = parent;
    }

    protected void method_25426() {
        int width = Math.min(150, (this.field_22789 - 24) / 2), y = this.field_22790 / 2 + 20;
        this.method_37063(class_4185.method_46430(class_2561.method_43470("Cancel"), b -> this.method_25419())
                .method_46434(this.field_22789 / 2 - width - 4, y, width, 20).method_46431());
        this.confirm = this.method_37063(class_4185.method_46430(class_2561.method_43470("Confirm"), b -> {
            if (this.secondsLeft() > 0) return;
            Defaults.resetAll();
            this.field_22787.method_1507(new SetupScreen(null));
        }).method_46434(this.field_22789 / 2 + 4, y, width, 20).method_46431());
        this.countDown();
    }

    private int secondsLeft() {
        return (int) Math.max(0, Math.ceil(5 - (System.nanoTime() - this.opened) / 1.0e9));
    }

    private void countDown() {
        int left = this.secondsLeft();
        this.confirm.field_22763 = left == 0;
        this.confirm.method_25355(class_2561.method_43470(left > 0 ? "Confirm (" + left + ")" : "\u00a7cConfirm"));
    }

    public void method_25394(class_332 g, int mouseX, int mouseY, float delta) {
        this.countDown();
        int middle = this.field_22789 / 2, h = this.field_22790;
        g.method_25294(0, 0, this.field_22789, h, 0xF00B0B12);
        g.method_27534(this.field_22793, this.field_22785, middle, h / 2 - 40, 0xFFFF6B6B);
        g.method_25300(this.field_22793, "Every Kinetica setting goes back to default.", middle, h / 2 - 20, 0xFFFFFFFF);
        g.method_25300(this.field_22793, "You can't undo this.", middle, h / 2 - 6, 0xFFFFFFFF);
        super.method_25394(g, mouseX, mouseY, delta);
    }

    public void method_25419() { this.field_22787.method_1507(this.parent); }
    public boolean method_25421() { return false; }
}
