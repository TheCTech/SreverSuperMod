package net.ramslayer.sreversupermod.power;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;

// Whether the player is in the pause menu, including the screens opened from it (options, advancements, statistics...).
// Opening the Esc menu starts it, being back in the game (no screen open) or out of the world ends it.
public class PauseMenuClient {
    private static boolean inPauseMenu;

    public static boolean isPaused(MinecraftClient client) {
        if (client.player == null || client.currentScreen == null) {
            inPauseMenu = false;
        } else if (client.currentScreen instanceof GameMenuScreen) {
            inPauseMenu = true;
        }
        return inPauseMenu;
    }
}
