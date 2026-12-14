package net.ramslayer.sreversupermod.power;

import net.minecraft.sound.SoundCategory;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.ArrayDeque;
import java.util.Deque;

// Speedrun timer HUD for the Speedrunner origin, in the top-right corner, counting from when the player got the origin
// (or joined the world with it). Nothing runs for players without it, so switching to Speedrunner starts at 0.0.
public class SpeedrunTimerClient {
    public static final Identifier POWER = SreverSuperMod.id("speedrunner/speedrun_setup");

    // GUI pixels per font pixel for the big digits at GUI scale 2 (other GUI scales are adjusted to look the same); the hundredths are drawn at SMALL_RATIO of that
    private static final float SCALE = 7.5f;
    private static final float SMALL_RATIO = 0.6f;
    private static final int MARGIN = 4;
    // Font pixels from the top of a digit down to its baseline
    private static final int DIGIT_HEIGHT = 7;

    // Minecraft Java Any% Glitchless Random Seed world record, 6:39.813 (Skycrab, July 2026)
    private static final long WORLD_RECORD_NANOS = (6 * 60 + 39) * 1_000_000_000L + 813_000_000L;

    private static final int GREEN = 0xFF55C985;
    // While the pause menu (Esc) is open
    private static final int BLUE = 0xFF5AA9E6;
    // After staying within CAMP_RADIUS blocks of one spot for CAMP_SECONDS
    private static final int RED = 0xFFE0504F;
    // After staying within CAMP_RADIUS blocks of one spot for 75% CAMP_SECONDS
    private static final int YELLOW = 0xFFE6C84F;
    private static final double CAMP_RADIUS = 16;
    // How many previous spots are remembered; walking back into one of them doesn't restart the camping clock
    private static final int CAMP_HISTORY = 2;
    private static final long CAMP_SECONDS = 60;
    // After camping for GROW_THRESHOLD x CAMP_SECONDS the timer grows until it is GROW_MAX_SCREEN_FRACTION of the screen wide
    // (and at most that fraction of the screen tall), taking GROW_SECONDS to get there, and shrinks back at the same speed once the player moves on
    private static final float GROW_MAX_SCREEN_FRACTION = 1.0f;
    private static final double GROW_THRESHOLD = 1.5;
    private static final float GROW_SECONDS = 30;

    // -1 while the timer isn't running (no player, or the player doesn't have the Speedrunner origin)
    private static long startNanos = -1;
    // When the pause menu was opened, -1 while not paused; the timer stands still in between
    private static long pausedSinceNanos = -1;

    // Where the player has been hanging around, and since when
    private static Vec3d campSpot;
    private static World campWorld;
    private static Object campPlayer;
    private static long campSinceNanos;
    // The spots left before the current one, newest first, each with the camping start time it had
    private record CampSpot(Vec3d pos, long sinceNanos) {
    }

    private static final Deque<CampSpot> CAMP_HISTORY_SPOTS = new ArrayDeque<>();

    // 0 = normal size, 1 = half the screen wide
    private static float growth = 0f;
    private static long lastGrowthNanos = -1;

    public static void register() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            pausedSinceNanos = -1;
            sentNotWorldRecord = false;
            sentMusicOff = false;
            sentFullScreen = false;
            stop();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> stop());
        ClientTickEvents.END_CLIENT_TICK.register(SpeedrunTimerClient::trackCamping);
        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            // The pause menu (and its sub-screens) blur the HUD, so there it is drawn over the blur instead (ScreenBackgroundMixin)
            if (!PauseMenuClient.isPaused(MinecraftClient.getInstance())) {
                render(context, campColor());
            }
        });
    }

    // Called after a screen's background is drawn: while paused the timer goes over the blur but under the menu
    public static void renderUnderPauseMenu(DrawContext context) {
        if (PauseMenuClient.isPaused(MinecraftClient.getInstance())) {
            render(context, BLUE);
        }
    }

    // Leaving the current spot's CAMP_RADIUS bubble moves the spot. Landing near one of the last CAMP_HISTORY spots
    // keeps the camping clock going (going back and forth still counts), a brand-new place restarts it.
    // Changing dimension, respawning (a new player object), joining or having no player resets everything.
    // Only while the player has the Speedrunner origin: without it the timer and camping clock are stopped and
    // cleared, and gaining it starts both from zero.
    private static void trackCamping(MinecraftClient client) {
        updatePause(client);
        if (client.player == null || !hasPower(client.player)) {
            stop();
            return;
        }
        if (startNanos < 0) {
            startNanos = now();
        }
        sendAdvancements(client);
        Vec3d pos = client.player.getPos();
        if (campSpot == null || campPlayer != client.player || campWorld != client.player.getWorld()) {
            campSpot = pos;
            campWorld = client.player.getWorld();
            campPlayer = client.player;
            campSinceNanos = now();
            CAMP_HISTORY_SPOTS.clear();
            return;
        }
        if (isNear(pos, campSpot)) {
            return;
        }

        CampSpot previous = null;
        for (CampSpot spot : CAMP_HISTORY_SPOTS) {
            if (isNear(pos, spot.pos())) {
                previous = spot;
                break;
            }
        }
        // Remember the spot being left with its start time, newest first, without duplicates
        Vec3d left = campSpot;
        CAMP_HISTORY_SPOTS.removeIf(spot -> spot.pos().equals(left));
        CAMP_HISTORY_SPOTS.addFirst(new CampSpot(left, campSinceNanos));
        if (previous != null) {
            // Back at an old spot: it becomes the current one again with its old start time, so the trip away
            // counts as camping. Never moves the clock forward, so going back and forth can't lower it either.
            CAMP_HISTORY_SPOTS.remove(previous);
            campSpot = previous.pos();
            campSinceNanos = Math.min(campSinceNanos, previous.sinceNanos());
        } else {
            campSpot = pos;
            campSinceNanos = now();
        }
        while (CAMP_HISTORY_SPOTS.size() > CAMP_HISTORY) {
            CAMP_HISTORY_SPOTS.removeLast();
        }
    }

    // Stops the timer and forgets all camping state
    private static void stop() {
        startNanos = -1;
        campSpot = null;
        campWorld = null;
        campPlayer = null;
        CAMP_HISTORY_SPOTS.clear();
        growth = 0f;
        lastGrowthNanos = -1;
    }

    private static boolean isNear(Vec3d pos, Vec3d spot) {
        return pos.squaredDistanceTo(spot) <= CAMP_RADIUS * CAMP_RADIUS;
    }

    // How long the player has been in the current spot, in nanoseconds (frozen while paused), or null before the first tick
    private static Long getTimeCamping() {
        return campSpot == null ? null : now() - campSinceNanos;
    }

    // Green while moving around, yellow after 75% of CAMP_SECONDS in one spot, red after CAMP_SECONDS
    private static int campColor() {
        Long camping = getTimeCamping();
        if (camping == null) {
            return GREEN;
        }
        long limit = CAMP_SECONDS * 1_000_000_000L;
        if (camping >= limit) {
            return RED;
        }
        return camping >= 0.75 * limit ? YELLOW : GREEN;
    }

    // Opening the pause menu freezes the timer (and the camping countdown); closing it moves both
    // start times forward by however long the menu was open, so it carries on from where it stopped
    private static void updatePause(MinecraftClient client) {
        boolean paused = PauseMenuClient.isPaused(client);
        if (paused && pausedSinceNanos < 0) {
            pausedSinceNanos = System.nanoTime();
        } else if (!paused && pausedSinceNanos >= 0) {
            long pausedFor = System.nanoTime() - pausedSinceNanos;
            if (startNanos >= 0) {
                startNanos += pausedFor;
            }
            campSinceNanos += pausedFor;
            for (int i = CAMP_HISTORY_SPOTS.size(); i > 0; i--) {
                CampSpot spot = CAMP_HISTORY_SPOTS.removeFirst();
                CAMP_HISTORY_SPOTS.addLast(new CampSpot(spot.pos(), spot.sinceNanos() + pausedFor));
            }
            if (lastGrowthNanos >= 0) {
                lastGrowthNanos += pausedFor;
            }
            pausedSinceNanos = -1;
        }
    }

    // Origin advancements only the client can notice, each asked for once per session
    // (the server ignores ones already earned)
    private static boolean sentNotWorldRecord;
    private static boolean sentMusicOff;
    private static boolean sentFullScreen;

    private static void sendAdvancements(MinecraftClient client) {
        if (!sentNotWorldRecord && now() - startNanos > WORLD_RECORD_NANOS) {
            sentNotWorldRecord = true;
            ClientPlayNetworking.send(new OriginAdvancementPayload(OriginAdvancementPayload.NOT_WORLD_RECORD));
        }
        // The speedrun music plays on the Master channel, so the Music slider does nothing
        if (!sentMusicOff && client.options.getSoundVolume(SoundCategory.MUSIC) <= 0) {
            sentMusicOff = true;
            ClientPlayNetworking.send(new OriginAdvancementPayload(OriginAdvancementPayload.MUSIC_OFF));
        }
    }

    private static long now() {
        return pausedSinceNanos >= 0 ? pausedSinceNanos : System.nanoTime();
    }

    private static void render(DrawContext context, int color) {
        MinecraftClient client = MinecraftClient.getInstance();
        updatePause(client);
        if (startNanos < 0 || client.player == null || client.options.hudHidden
                || client.getDebugHud().shouldShowDebugHud() || !hasPower(client.player)) {
            return;
        }
        updateGrowth();
        drawTimer(context, client.textRenderer, format(now() - startNanos), color);
    }

    // Grows while camping past GROW_THRESHOLD x CAMP_SECONDS, shrinks otherwise; stands still while paused (now() is frozen then)
    private static void updateGrowth() {
        long time = now();
        if (lastGrowthNanos >= 0) {
            // Capped so a hitch (or anything missed) can't make it jump
            float seconds = Math.min(0.1f, (time - lastGrowthNanos) / 1_000_000_000f);
            Long camping = getTimeCamping();
            boolean growing = camping != null && camping >= GROW_THRESHOLD * CAMP_SECONDS * 1_000_000_000L;
            growth = Math.clamp(growth + (growing ? seconds : -seconds) / GROW_SECONDS, 0f, 1f);
            // Oh My Sacreen: the timer grew to fill the whole screen
            if (growth >= 1f && !sentFullScreen) {
                sentFullScreen = true;
                ClientPlayNetworking.send(new OriginAdvancementPayload(OriginAdvancementPayload.FULL_SCREEN));
            }
        }
        lastGrowthNanos = time;
    }

    // "mm:ss" (or "h:mm:ss") and ".cc"
    private static String[] format(long nanos) {
        long hundredths = nanos / 10_000_000L;
        long cs = hundredths % 100;
        long totalSeconds = hundredths / 100;
        long seconds = totalSeconds % 60;
        long minutes = (totalSeconds / 60) % 60;
        long hours = totalSeconds / 3600;
        String main = hours > 0
                ? String.format("%d:%02d:%02d", hours, minutes, seconds)
                : String.format("%02d:%02d", minutes, seconds);
        return new String[]{main, String.format(".%02d", cs)};
    }

    // Black box in the top-right corner with the big "mm:ss" and the smaller ".cc" on the same baseline
    private static void drawTimer(DrawContext context, TextRenderer textRenderer, String[] parts, int color) {
        Text big = Text.literal(parts[0]);
        Text small = Text.literal(parts[1]);

        // Same physical size at every GUI scale setting: what it looks like at GUI scale 2
        float guiFactor = (float) (2.0 / MinecraftClient.getInstance().getWindow().getScaleFactor());
        float baseScale = SCALE * guiFactor;
        int margin = Math.max(1, Math.round(MARGIN * guiFactor));

        // Scale at which the box (padding is one scale unit per side) is GROW_MAX_SCREEN_FRACTION of the screen wide, or that fraction of its height if that comes first
        float unitWidth = textRenderer.getWidth(big) + textRenderer.getWidth(small) * SMALL_RATIO + 2;
        float unitHeight = DIGIT_HEIGHT + 2;
        float maxScale = Math.min((context.getScaledWindowWidth() * GROW_MAX_SCREEN_FRACTION - 2 * margin) / unitWidth,
                (context.getScaledWindowHeight() * GROW_MAX_SCREEN_FRACTION - 2 * margin) / unitHeight);
        float scale = baseScale + (Math.max(baseScale, maxScale) - baseScale) * growth;
        int padding = Math.round(scale); // grows with the timer
        float smallScale = scale * SMALL_RATIO;
        float bigWidth = textRenderer.getWidth(big) * scale;
        float smallWidth = textRenderer.getWidth(small) * smallScale;

        int boxWidth = (int) Math.ceil(bigWidth + smallWidth) + 2 * padding;
        int boxHeight = (int) Math.ceil(DIGIT_HEIGHT * scale) + 2 * padding;
        int right = context.getScaledWindowWidth() - margin;
        int left = right - boxWidth;
        context.fill(left, margin, right, margin + boxHeight, 0xFF000000);

        float baseline = margin + padding + DIGIT_HEIGHT * scale;
        float x = left + padding;
        drawPart(context, textRenderer, big, x, baseline, scale, color);
        drawPart(context, textRenderer, small, x + bigWidth, baseline, smallScale, color);
    }

    // Draws text so its digits sit on the baseline
    private static void drawPart(DrawContext context, TextRenderer textRenderer, Text text, float x, float baseline, float scale, int color) {
        drawScaled(context, textRenderer, text, x, baseline - DIGIT_HEIGHT * scale, scale, color);
    }

    private static void drawScaled(DrawContext context, TextRenderer textRenderer, Text text, float x, float y, float scale, int color) {
        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0);
        context.getMatrices().scale(scale, scale, 1);
        context.drawText(textRenderer, text, 0, 0, color, false);
        context.getMatrices().pop();
    }

    private static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }
}
