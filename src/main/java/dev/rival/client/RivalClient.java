package dev.rival.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class RivalClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Widgets.load();
        Features.init();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("rivalclient", "main"));
        KeyMapping editor = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.rivalclient.editor", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_CONTROL, category));

        Features.zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.rivalclient.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (editor.consumeClick()) mc.setScreen(new EditorScreen());
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("rivalclient", "hud"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            Clicks.poll(mc);
            if (mc.player == null || mc.options.hideGui || mc.screen instanceof EditorScreen) return;
            for (Widgets.Widget w : Widgets.ALL) if (w.on) w.draw(g, mc, false);
        });
    }
}
