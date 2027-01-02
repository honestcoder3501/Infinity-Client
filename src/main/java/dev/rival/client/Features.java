package dev.rival.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public final class Features {
    static KeyMapping zoomKey;
    static int combo;
    private static int comboTicks;
    private static boolean sprinting;

    public static boolean zooming() {
        return Widgets.ZOOM.on && zoomKey != null && zoomKey.isDown();
    }

    static boolean isFullbright(MobEffectInstance e) {
        return e != null && e.getEffect().equals(MobEffects.NIGHT_VISION) && e.isInfiniteDuration() && !e.isVisible();
    }

    static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(Features::tick);

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof LivingEntity && !player.isSpectator()) {
                combo++;
                comboTicks = 60;
            }
            return InteractionResult.PASS;
        });

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!Widgets.CROSSHAIR.on || !mc.options.getCameraType().isFirstPerson()) {
                vanilla.render(g, delta);
                return;
            }
            int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
            g.fill(cx - 6, cy, cx - 2, cy + 1, Widgets.HIGHLIGHT);
            g.fill(cx + 3, cy, cx + 7, cy + 1, Widgets.HIGHLIGHT);
            g.fill(cx, cy - 6, cx + 1, cy - 2, Widgets.HIGHLIGHT);
            g.fill(cx, cy + 3, cx + 1, cy + 7, Widgets.HIGHLIGHT);
            g.fill(cx, cy, cx + 1, cy + 1, Widgets.ACCENT);
        });
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null) {
            combo = 0;
            return;
        }
        if (comboTicks > 0) comboTicks--;
        if (comboTicks == 0 || mc.player.hurtTime > 0) combo = 0;

        // Client-side night vision. A real potion effect is left alone.
        MobEffectInstance current = mc.player.getEffect(MobEffects.NIGHT_VISION);
        if (Widgets.FULLBRIGHT.on && current == null) {
            mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
        } else if (!Widgets.FULLBRIGHT.on && isFullbright(current)) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
        }

        // If vanilla sprint is already in toggle mode, do not interfere.
        boolean want = Widgets.SPRINT.on && !mc.options.toggleSprint().get();
        if (want) mc.options.keySprint.setDown(true);
        else if (sprinting) mc.options.keySprint.setDown(false);
        sprinting = want;
    }
}
