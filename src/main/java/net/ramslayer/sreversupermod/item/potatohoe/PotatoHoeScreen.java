package net.ramslayer.sreversupermod.item.potatohoe;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;


public class PotatoHoeScreen extends Screen {
    private static final int PANEL_WIDTH = 240;
    private static final int BAR_WIDTH = 180;
    private static final int BAR_HEIGHT = 5;
    private static final int LEVEL_SPACING = 24;
    private static final int WIGGLE = 26;
    private static final int DIAMOND_RADIUS = 8;
    private static final int LINE_INTERVAL = 5;

    private static final int GOLD = 0xFFE0B040;
    private static final int DARK_GOLD = 0xFF3A2A12;
    private static final int GREEN = 0xFF70D050;
    private static final int YELLOW = 0xFFFFE060;
    private static final int LOCKED = 0xFF606060;
    private static final int LOCKED_FILL = 0xFF202020;
    private static final int MILESTONE_LINE = 0x40FFFFFF;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFFA0A0A0;

    private double scroll;
    private boolean scrolledToCurrent;

    public PotatoHoeScreen() {
        super(Text.translatable("screen.sreversupermod.potato_progress"));
    }

    private int panelHeight(int level) {
        return 40;
    }

    private int pathTop() {
        return panelHeight(0) + 14;
    }

    private int pathBottom() {
        return height - 6;
    }

    private int contentHeight() {
        return PotatoHoeLevels.MAX_LEVEL * LEVEL_SPACING + DIAMOND_RADIUS * 2;
    }

    private double minScroll() {
        return 0;
    }

    private double maxScroll() {
        return Math.max(0, contentHeight() - (pathBottom() - pathTop()));
    }

    private int nodeY(int level) {
        return pathTop() + DIAMOND_RADIUS + 4 + (PotatoHoeLevels.MAX_LEVEL - level) * LEVEL_SPACING - (int) scroll;
    }

    private int nodeX(int level) {
        if (isMilestone(level)) {
            return width / 2;
        }
        double wave = Math.sin(level * 1.7) * 0.7 + Math.sin(level * 0.6) * 0.3;
        return width / 2 + (int) Math.round(wave * WIGGLE);
    }

    private static int circleRadius(int level) {
        return 3 + Math.floorMod(level * 7, 3);
    }

    private static boolean isMilestone(int level) {
        return !abilitiesAt(level).isEmpty();
    }

    private static List<PotatoHoeAbility> abilitiesAt(int level) {
        List<PotatoHoeAbility> abilities = new ArrayList<>();
        for (PotatoHoeAbility ability : PotatoHoeAbility.values()) {
            if (ability.level == level) {
                abilities.add(ability);
            }
        }
        return abilities;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll = MathHelper.clamp(scroll - verticalAmount * LEVEL_SPACING, minScroll(), maxScroll());
        return true;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        ClientPlayerEntity player = client == null ? null : client.player;
        if (player == null) {
            return;
        }

        int count = PotatoHoeItem.getPotatoCount(player);
        int level = PotatoHoeLevels.levelFor(count);

        if (!scrolledToCurrent) {
            scroll = MathHelper.clamp(nodeY(Math.max(1, level)) - (pathTop() + pathBottom()) / 2.0, minScroll(), maxScroll());
            scrolledToCurrent = true;
        }

        renderPanel(context, count, level);

        context.enableScissor(0, pathTop(), width, pathBottom());
        int hovered = -1;
        for (int n = LINE_INTERVAL; n <= PotatoHoeLevels.MAX_LEVEL; n += LINE_INTERVAL) {
            renderLevelLine(context, n, level);
        }
        for (int n = 1; n <= PotatoHoeLevels.MAX_LEVEL; n++) {
            int radius = isMilestone(n) ? DIAMOND_RADIUS : circleRadius(n);
            renderNode(context, n, level, radius);
            if (mouseY >= pathTop() && mouseY < pathBottom()
                    && Math.abs(mouseX - nodeX(n)) <= radius + 1 && Math.abs(mouseY - nodeY(n)) <= radius + 1) {
                hovered = n;
            }
        }
        context.disableScissor();

        if (hovered > 0) {
            context.drawTooltip(textRenderer, nodeTooltip(hovered, level, count), mouseX, mouseY);
        }
    }

    private void renderPanel(DrawContext context, int count, int level) {
        int centerX = width / 2;
        int left = centerX - PANEL_WIDTH / 2;
        int top = 6;

        int panelHeight = panelHeight(level);
        context.fill(left - 1, top - 1, left + PANEL_WIDTH + 1, top + panelHeight + 1, 0xFF8A7040);
        context.fill(left, top, left + PANEL_WIDTH, top + panelHeight, 0xE0101010);

        context.drawCenteredTextWithShadow(textRenderer,
                title.copy().append(" - ").append(Text.translatable("screen.sreversupermod.potato_progress.level", level, PotatoHoeLevels.MAX_LEVEL)),
                centerX, top + 5, GOLD);

        float progress = 1f;
        Text progressText = Text.translatable("screen.sreversupermod.potato_progress.max", count);
        if (level < PotatoHoeLevels.MAX_LEVEL) {
            int start = PotatoHoeLevels.threshold(level);
            int end = PotatoHoeLevels.threshold(level + 1);
            progress = (float) (count - start) / (end - start);
            progressText = Text.translatable("screen.sreversupermod.potato_progress.next", count, end, end - count, level + 1);
        }

        int barLeft = centerX - BAR_WIDTH / 2;
        int barY = top + 18;
        context.fill(barLeft - 1, barY - 1, barLeft + BAR_WIDTH + 1, barY + BAR_HEIGHT + 1, 0xFF000000);
        context.fill(barLeft, barY, barLeft + BAR_WIDTH, barY + BAR_HEIGHT, DARK_GOLD);
        context.fill(barLeft, barY, barLeft + Math.round(BAR_WIDTH * progress), barY + BAR_HEIGHT, GOLD);
        context.drawCenteredTextWithShadow(textRenderer, progressText, centerX, barY + BAR_HEIGHT + 4, GRAY);
    }

    private void renderLevelLine(DrawContext context, int n, int level) {
        int y = nodeY(n);
        int centerX = width / 2;
        int halfLength = Math.min(width / 2 - 30, 150);
        context.fill(centerX - halfLength, y, centerX + halfLength, y + 1, MILESTONE_LINE);
        context.drawTextWithShadow(textRenderer, String.valueOf(n), centerX + halfLength + 4, y - 4, level >= n ? GREEN : GRAY);
    }

    private void renderNode(DrawContext context, int n, int level, int radius) {
        boolean reached = level >= n;
        boolean next = n == level + 1;
        int border = reached ? 0xFF000000 : next ? YELLOW : LOCKED;
        int fill = reached ? (isMilestone(n) ? GREEN : GOLD) : next ? DARK_GOLD : LOCKED_FILL;

        int x = nodeX(n);
        int y = nodeY(n);
        if (isMilestone(n)) {
            drawDiamond(context, x, y, radius + 1, border);
            drawDiamond(context, x, y, radius - 1, fill);
        } else {
            drawCircle(context, x, y, radius + 1, border);
            drawCircle(context, x, y, radius, fill);
        }
    }

    private static void drawCircle(DrawContext context, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int dx = (int) Math.floor(Math.sqrt(radius * radius - dy * dy + radius * 0.8));
            context.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    private static void drawDiamond(DrawContext context, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int dx = radius - Math.abs(dy);
            context.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    private List<Text> nodeTooltip(int n, int level, int count) {
        List<Text> lines = new ArrayList<>();
        lines.add(Text.translatable("screen.sreversupermod.potato_progress.node", n).formatted(Formatting.GOLD));

        int needed = PotatoHoeLevels.threshold(n);
        lines.add(level >= n
                ? Text.translatable("screen.sreversupermod.potato_progress.reached", needed).formatted(Formatting.GREEN)
                : Text.translatable("screen.sreversupermod.potato_progress.needed", needed, needed - count).formatted(Formatting.GRAY));

        // What this level adds; hold Shift for every stat at this level, with +x on the ones it upgrades
        boolean totals = hasShiftDown();
        lines.add(Text.translatable(totals ? "screen.sreversupermod.potato_progress.per_level" : "screen.sreversupermod.potato_progress.gains")
                .formatted(Formatting.YELLOW));
        for (MutableText stat : totals ? PotatoHoeStat.lines(n, true) : PotatoHoeStat.changeLines(n)) {
            lines.add(Text.literal(" ").append(stat));
        }
        if (!totals) {
            lines.add(Text.translatable("screen.sreversupermod.potato_progress.shift_hint").formatted(Formatting.DARK_GRAY));
        }

        for (PotatoHoeAbility ability : abilitiesAt(n)) {
            lines.add(Text.translatable("screen.sreversupermod.potato_progress.unlocks").append(ability.getName()).formatted(Formatting.GREEN));
            lines.add(Text.literal(" ").append(ability.getStat(n)).formatted(Formatting.GRAY));
            lines.add(Text.literal(" ").append(ability.getDescription()).formatted(Formatting.DARK_GRAY));
        }
        return lines;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}