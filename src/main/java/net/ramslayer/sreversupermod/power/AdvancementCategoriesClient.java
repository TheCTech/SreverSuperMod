package net.ramslayer.sreversupermod.power;

import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.AdvancementProgress;
import net.minecraft.advancement.PlacedAdvancement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientAdvancementManager;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.mixin.ClientAdvancementProgressAccessor;
import net.ramslayer.sreversupermod.power.AdvancementCategories.Category;

import java.text.DecimalFormat;
import java.util.Map;

// Advancement screen extras for Speedrunners: a buff line in every tooltip, the tab's progress under the window.
// Speedrunners see every advancement from the start; ones vanilla marks as hidden stay empty outlines until done.
public class AdvancementCategoriesClient {
    private static final DecimalFormat NUMBER = new DecimalFormat("0.##");

    private static boolean active;

    // Called at the start of every advancement screen frame
    public static void refresh() {
        MinecraftClient client = MinecraftClient.getInstance();
        active = client.player != null && AdvancementCategories.isSpeedrunner(client.player);
    }

    // Drawn as an empty outline with a "Hidden Advancement" tooltip: hidden ones not done yet, in vanilla tabs for
    // Speedrunners and in this mod's origins tab for everyone
    public static boolean isOutline(PlacedAdvancement advancement, AdvancementProgress progress) {
        boolean originTree = advancement.getAdvancementEntry().id().getNamespace().equals(SreverSuperMod.MOD_ID);
        if (!originTree && (!active || Category.of(advancement.getAdvancementEntry().id()) == null)) return false;
        boolean done = progress != null && progress.isDone();
        boolean hidden = advancement.getAdvancement().display().map(display -> display.isHidden()).orElse(true);
        return hidden && !done;
    }

    // Extra tooltip line, e.g. "+2% mining speed", or null. Gray until the advancement is done, then gold.
    public static Text tooltipLine(PlacedAdvancement advancement, boolean done) {
        MinecraftClient client = MinecraftClient.getInstance();
        Category category = Category.of(advancement.getAdvancementEntry().id());
        if (category == null || client.player == null || !AdvancementCategories.isSpeedrunner(client.player)) return null;
        return Text.translatable(category.langKey("small"), NUMBER.format(category.shownStep())).formatted(done ? Formatting.GOLD : Formatting.GRAY);
    }

    // Progress of the open tab, drawn under the advancement window
    public static void drawTabInfo(DrawContext context, TextRenderer textRenderer, PlacedAdvancement root, int windowX, int windowY) {
        MinecraftClient client = MinecraftClient.getInstance();
        Category category = Category.of(root.getAdvancementEntry().id());
        if (category == null || client.player == null || client.getNetworkHandler() == null
                || !AdvancementCategories.isSpeedrunner(client.player)) return;

        ClientAdvancementManager manager = client.getNetworkHandler().getAdvancementHandler();
        Map<AdvancementEntry, AdvancementProgress> progress = ((ClientAdvancementProgressAccessor) manager).getAdvancementProgresses();
        int[] counts = new int[2]; // done, total
        count(root, progress, counts);

        Text total = Text.translatable(category.langKey("small"), NUMBER.format(category.shownStep() * counts[0]));
        Text line1 = Text.translatable("advancements.sreversupermod.speedrunner.progress", counts[0], counts[1], total).formatted(Formatting.GOLD);
        boolean full = counts[0] == counts[1];
        Text line2 = Text.translatable("advancements.sreversupermod.speedrunner." + (full ? "full_unlocked" : "full_locked"),
                Text.translatable(category.langKey("full"))).formatted(full ? Formatting.GREEN : Formatting.GRAY);

        int centerX = windowX + 126;
        int y = windowY + 140 + 4;
        context.drawCenteredTextWithShadow(textRenderer, line1, centerX, y, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, line2, centerX, y + 11, 0xFFFFFF);
    }

    private static void count(PlacedAdvancement advancement, Map<AdvancementEntry, AdvancementProgress> progress, int[] counts) {
        counts[1]++;
        if (isDone(progress, advancement)) counts[0]++;
        for (PlacedAdvancement child : advancement.getChildren()) count(child, progress, counts);
    }

    // Not done yet and its parent isn't done either: drawn a bit grayer
    public static boolean isDimmed(PlacedAdvancement advancement, AdvancementProgress progress) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!active || client.getNetworkHandler() == null || Category.of(advancement.getAdvancementEntry().id()) == null) return false;
        if (progress != null && progress.isDone()) return false;
        PlacedAdvancement parent = advancement.getParent();
        if (parent == null) return false;
        Map<AdvancementEntry, AdvancementProgress> all = ((ClientAdvancementProgressAccessor) client.getNetworkHandler().getAdvancementHandler()).getAdvancementProgresses();
        return !isDone(all, parent);
    }

    // Not done, not an outline itself, but something above it is still a hidden outline: drawn grayer with a
    // "Parent not unlocked" line in the tooltip
    public static boolean isBehindHidden(PlacedAdvancement advancement, AdvancementProgress progress) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getNetworkHandler() == null) return false;
        if (progress != null && progress.isDone() || isOutline(advancement, progress)) return false;
        Map<AdvancementEntry, AdvancementProgress> all = ((ClientAdvancementProgressAccessor) client.getNetworkHandler().getAdvancementHandler()).getAdvancementProgresses();
        for (PlacedAdvancement parent = advancement.getParent(); parent != null; parent = parent.getParent()) {
            if (isOutline(parent, all.get(parent.getAdvancementEntry()))) return true;
        }
        return false;
    }

    private static boolean isDone(Map<AdvancementEntry, AdvancementProgress> progress, PlacedAdvancement advancement) {
        AdvancementProgress p = progress.get(advancement.getAdvancementEntry());
        return p != null && p.isDone();
    }
}
