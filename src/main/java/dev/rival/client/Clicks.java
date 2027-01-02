package dev.rival.client;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;

/** Counts mouse presses in the last second. Polled once per frame. */
final class Clicks {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean leftDown, rightDown;

    static void poll(Minecraft mc) {
        long window = mc.getWindow().handle();
        boolean l = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (mc.screen == null) {
            if (l && !leftDown) LEFT.add(now);
            if (r && !rightDown) RIGHT.add(now);
        }
        leftDown = l;
        rightDown = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }

    static String text() { return LEFT.size() + " | " + RIGHT.size() + " CPS"; }
}
