package dev.rival.client;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

final class Widgets {
    static final int BG = 0xAA0B0000, ACCENT = 0xFFE50914, HIGHLIGHT = 0xFFFF5555, TEXT = 0xFFFFFFFF;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rivalclient.json");

    static abstract class Widget {
        final String id;
        int x, y, w = 40, h = 14;
        boolean on = true;

        Widget(String id, int x, int y) { this.id = id; this.x = x; this.y = y; }

        /** preview = true in the editor, so empty widgets stay visible. */
        abstract void draw(GuiGraphics g, Minecraft mc, boolean preview);

        void panel(GuiGraphics g, int width, int height) {
            w = width;
            h = height;
            g.fill(x, y, x + w, y + h, BG);
            g.fill(x, y, x + 2, y + h, ACCENT);
        }

        void lines(GuiGraphics g, Minecraft mc, List<String> list) {
            if (list.isEmpty()) return;
            int width = 0;
            for (String s : list) width = Math.max(width, mc.font.width(s));
            panel(g, width + 10, list.size() * 10 + 4);
            for (int i = 0; i < list.size(); i++) g.drawString(mc.font, list.get(i), x + 6, y + 3 + i * 10, TEXT, true);
        }
    }

    private static Widget text(String id, int x, int y, java.util.function.Function<Minecraft, List<String>> src) {
        return new Widget(id, x, y) {
            void draw(GuiGraphics g, Minecraft mc, boolean preview) {
                List<String> list = src.apply(mc);
                lines(g, mc, list.isEmpty() && preview ? List.of(id) : list);
            }
        };
    }

    /** On/off switch that is only visible in the editor. */
    static final class Toggle extends Widget {
        Toggle(String id, int x, int y) { super(id, x, y); }
        void draw(GuiGraphics g, Minecraft mc, boolean preview) {
            if (preview) lines(g, mc, List.of(id));
        }
    }

    static final Toggle ZOOM = new Toggle("Zoom (C)", 150, 4);
    static final Toggle CROSSHAIR = new Toggle("Crosshair", 150, 22);
    static final Toggle FULLBRIGHT = new Toggle("Fullbright", 150, 40);
    static final Toggle SPRINT = new Toggle("Toggle Sprint", 150, 58);

    static final List<Widget> ALL = List.of(
        text("FPS", 4, 4, mc -> List.of(mc.getFps() + " FPS")),
        text("CPS", 4, 22, mc -> List.of(Clicks.text())),
        text("Ping", 4, 40, mc -> {
            PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
            return List.of((info == null ? 0 : info.getLatency()) + " ms");
        }),
        text("Coordinates", 4, 58, mc -> List.of(
            String.format("XYZ %d %d %d", mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()),
            "Facing " + mc.player.getDirection().getName())),
        new Widget("Keystrokes", 4, 86) {
            void draw(GuiGraphics g, Minecraft mc, boolean preview) {
                w = 62;
                h = 62;
                var o = mc.options;
                key(g, mc, "W", o.keyUp, x + 21, y, 20);
                key(g, mc, "A", o.keyLeft, x, y + 21, 20);
                key(g, mc, "S", o.keyDown, x + 21, y + 21, 20);
                key(g, mc, "D", o.keyRight, x + 42, y + 21, 20);
                key(g, mc, "SPACE", o.keyJump, x, y + 42, 62);
            }

            private void key(GuiGraphics g, Minecraft mc, String label, KeyMapping k, int kx, int ky, int kw) {
                g.fill(kx, ky, kx + kw, ky + 20, k.isDown() ? ACCENT : BG);
                g.drawCenteredString(mc.font, label, kx + kw / 2, ky + 6, TEXT);
            }
        },
        new Widget("Armor", 4, 154) {
            void draw(GuiGraphics g, Minecraft mc, boolean preview) {
                List<ItemStack> items = new ArrayList<>();
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack s = mc.player.getItemBySlot(slot);
                    if (!s.isEmpty()) items.add(s);
                }
                if (items.isEmpty()) {
                    if (preview) lines(g, mc, List.of(id));
                    return;
                }
                panel(g, 56, items.size() * 18 + 2);
                for (int i = 0; i < items.size(); i++) {
                    ItemStack s = items.get(i);
                    g.renderItem(s, x + 5, y + 2 + i * 18);
                    if (s.isDamageableItem()) {
                        g.drawString(mc.font, String.valueOf(s.getMaxDamage() - s.getDamageValue()),
                                x + 25, y + 6 + i * 18, HIGHLIGHT, true);
                    }
                }
            }
        },
        text("Potions", 80, 4, mc -> {
            List<String> list = new ArrayList<>();
            for (MobEffectInstance e : mc.player.getActiveEffects()) {
                if (Features.isFullbright(e)) continue;
                int sec = e.getDuration() / 20;
                list.add(e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1) + "  "
                        + (e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60)));
            }
            return list;
        }),
        text("Combo", 80, 22, mc -> Features.combo > 0 ? List.of(Features.combo + " Combo") : List.of()),
        ZOOM, CROSSHAIR, FULLBRIGHT, SPRINT
    );
    static { FULLBRIGHT.on = false; }

    static void load() {
        try {
            if (!Files.exists(FILE)) return;
            JsonObject root = new Gson().fromJson(Files.readString(FILE), JsonObject.class);
            for (Widget w : ALL) {
                if (!root.has(w.id)) continue;
                JsonObject o = root.getAsJsonObject(w.id);
                w.x = o.get("x").getAsInt();
                w.y = o.get("y").getAsInt();
                w.on = o.get("on").getAsBoolean();
            }
        } catch (Exception e) {
            System.err.println("[Rival Client] Config load failed: " + e);
        }
    }

    static void save() {
        JsonObject root = new JsonObject();
        for (Widget w : ALL) {
            JsonObject o = new JsonObject();
            o.addProperty("x", w.x);
            o.addProperty("y", w.y);
            o.addProperty("on", w.on);
            root.add(w.id, o);
        }
        try {
            Files.writeString(FILE, new Gson().toJson(root));
        } catch (Exception e) {
            System.err.println("[Rival Client] Config save failed: " + e);
        }
    }
}
