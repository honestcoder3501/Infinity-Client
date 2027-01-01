package dev.infinity.hud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

class EditorScreen extends Screen {
    private Widgets.Widget dragging;
    private int offX, offY;

    EditorScreen() { super(Component.literal("Infinity HUD")); }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (minecraft.player == null) return;
        for (Widgets.Widget w : Widgets.ALL) {
            w.draw(g, minecraft, true);
            if (!w.on) g.fill(w.x, w.y, w.x + w.w, w.y + w.h, 0xAAAA0000);
        }
        g.drawCenteredString(font, "∞ Infinity HUD", width / 2, height / 2 - 12, Widgets.CYAN);
        g.drawCenteredString(font, "Left drag: move | Right click: on/off | Esc: save", width / 2, height / 2 + 2, Widgets.TEXT);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Widgets.Widget w : Widgets.ALL) {
            if (event.x() < w.x || event.x() > w.x + w.w || event.y() < w.y || event.y() > w.y + w.h) continue;
            if (event.button() == 1) {
                w.on = !w.on;
            } else {
                dragging = w;
                offX = (int) event.x() - w.x;
                offY = (int) event.y() - w.y;
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        dragging.x = Math.max(0, Math.min(width - dragging.w, (int) event.x() - offX));
        dragging.y = Math.max(0, Math.min(height - dragging.h, (int) event.y() - offY));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public void removed() { Widgets.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
