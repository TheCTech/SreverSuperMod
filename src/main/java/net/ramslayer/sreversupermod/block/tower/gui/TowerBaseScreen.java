package net.ramslayer.sreversupermod.block.tower.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// PLACEHOLDER: plain look to be redesigned, the networking is handled by togglePower
public class TowerBaseScreen extends HandledScreen<TowerBaseScreenHandler> {
    private static final int BACKGROUND_WIDTH = 176;
    private static final int BACKGROUND_HEIGHT = 178;
    private static final int BACKGROUND_COLOR = 0xE0202020;
    private static final int BORDER_COLOR = 0xFF5A5A5A;
    private static final int TITLE_COLOR = 0xFFFFFF;
    private static final int TEXT_COLOR = 0xA0A0A0;
    private static final int STATS_Y = 18;
    private static final int HEALTH_Y = 30;
    private static final int HEALTH_BAR_HEIGHT = 9;
    private static final int HEALTH_BAR_BACKGROUND = 0xFF101010;
    private static final int LIST_TOP = 44;
    private static final int COOLDOWN_BAR_HEIGHT = 2; // fills the gap between the buttons
    private static final int COOLDOWN_BAR_COLOR = 0xFFFFFFFF;
    private static final int BUTTON_MARGIN = 8;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_SPACING = 2;
    private static final int EDIT_BUTTON_WIDTH = 20;
    private static final int BUTTON_TEXT_PADDING = 12; // vanilla buttons leave a little space around their text
    private static final int SCREEN_EDGE = 10;
    private static final int OFFSET_FIELD_WIDTH = 50;
    private static final Identifier TOP_ANTENNA = Identifier.of("sreversupermod", "antenna_top");

    // Toggle buttons and their power, for the stats tooltip
    private final Map<ButtonWidget, Identifier> powerButtons = new HashMap<>();
    // Toggle buttons by their power's index, for the cooldown bars under them
    private final List<ButtonWidget> toggleButtons = new ArrayList<>();
    private ButtonWidget rangeButton;
    // Top Antenna range offset, null without the antenna
    private TextFieldWidget offsetField;
    // Last value sent, so the field only follows the server while the player isn't typing a new one
    private int sentOffset = -1;
    // Shown state of the range button, -1 until it is first updated
    private int shownRangeState = -1;

    public TowerBaseScreen(TowerBaseScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = BACKGROUND_WIDTH;
        backgroundHeight = BACKGROUND_HEIGHT;
    }

    @Override
    protected void init() {
        List<Identifier> powers = handler.getAvailablePowers();
        fitToPowers(powers);
        super.init();
        powerButtons.clear();
        toggleButtons.clear();
        shownRangeState = -1;
        rangeButton = addDrawableChild(ButtonWidget.builder(Text.empty(),
                        button -> client.interactionManager.clickButton(handler.syncId, TowerBaseScreenHandler.TOGGLE_RANGE_BUTTON))
                .dimensions(x + backgroundWidth - BUTTON_MARGIN - EDIT_BUTTON_WIDTH, y + 6, EDIT_BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());
        updateRangeButton();
        int toggleWidth = backgroundWidth - 2 * BUTTON_MARGIN - EDIT_BUTTON_WIDTH - BUTTON_SPACING;
        int buttonY = y + listTop();
        offsetField = null;
        if (hasOffsetRow()) {
            offsetField = new TextFieldWidget(textRenderer, x + backgroundWidth - BUTTON_MARGIN - OFFSET_FIELD_WIDTH, y + LIST_TOP,
                    OFFSET_FIELD_WIDTH, BUTTON_HEIGHT, Text.translatable("container.sreversupermod.tower_base.range_offset"));
            offsetField.setMaxLength(String.valueOf(TowerBaseScreenHandler.MAX_SENT_RANGE_OFFSET).length());
            offsetField.setTextPredicate(text -> text.chars().allMatch(Character::isDigit));
            offsetField.setTooltip(Tooltip.of(Text.translatable("container.sreversupermod.tower_base.range_offset.tip")));
            sentOffset = handler.getRangeOffset();
            offsetField.setText(String.valueOf(sentOffset));
            offsetField.setChangedListener(this::sendOffset);
            addDrawableChild(offsetField);
        }
        for (int i = 0; i < powers.size(); i++) {
            int index = i;
            Identifier power = powers.get(i);
            ButtonWidget toggle = addDrawableChild(ButtonWidget.builder(buttonText(power), button -> {
                        togglePower(index, power);
                        button.setMessage(buttonText(power));
                    })
                    .dimensions(x + BUTTON_MARGIN, buttonY, toggleWidth, BUTTON_HEIGHT)
                    .build());
            powerButtons.put(toggle, power);
            toggleButtons.add(toggle);
            addDrawableChild(ButtonWidget.builder(Text.literal("✎"), button -> editPower(power))
                    .dimensions(x + BUTTON_MARGIN + toggleWidth + BUTTON_SPACING, buttonY, EDIT_BUTTON_WIDTH, BUTTON_HEIGHT)
                    .build());
            buttonY += BUTTON_HEIGHT + BUTTON_SPACING;
        }
    }

    // Wide enough for the longest power name with its ON/OFF, tall enough for every row (and the offset row)
    private void fitToPowers(List<Identifier> powers) {
        int textWidth = 0;
        for (Identifier power : powers) {
            textWidth = Math.max(textWidth, textRenderer.getWidth(powerName(power).copy().append(": OFF")));
        }
        int buttonsWidth = 2 * BUTTON_MARGIN + EDIT_BUTTON_WIDTH + BUTTON_SPACING + textWidth + BUTTON_TEXT_PADDING;
        backgroundWidth = MathHelper.clamp(buttonsWidth, BACKGROUND_WIDTH, Math.max(BACKGROUND_WIDTH, width - 2 * SCREEN_EDGE));
        int rows = Math.max(1, powers.size());
        backgroundHeight = listTop() + rows * (BUTTON_HEIGHT + BUTTON_SPACING) + BUTTON_MARGIN;
    }

    // The Top Antenna's range offset row sits above the power list
    private boolean hasOffsetRow() {
        return handler.hasModule(TOP_ANTENNA);
    }

    private int listTop() {
        return hasOffsetRow() ? LIST_TOP + BUTTON_HEIGHT + BUTTON_SPACING : LIST_TOP;
    }

    // Empty counts as 0, the tower keeps it between 0 and its limit
    private void sendOffset(String text) {
        int offset = text.isEmpty() ? 0 : Integer.parseInt(text);
        if (offset != sentOffset) {
            sentOffset = offset;
            client.interactionManager.clickButton(handler.syncId, TowerBaseScreenHandler.rangeOffsetButton(offset));
        }
    }

    // Typing E (the inventory key) would close the menu
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (offsetField != null && offsetField.isFocused() && keyCode != 256) {
            offsetField.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private Text buttonText(Identifier power) {
        boolean selected = handler.isSelected(power);
        return powerName(power).copy().append(": ")
                .append(Text.literal(selected ? "ON" : "OFF").formatted(selected ? Formatting.GREEN : Formatting.RED));
    }

    public static Text powerName(Identifier power) {
        return Text.translatable("tower_power." + power.getNamespace() + "." + power.getPath());
    }

    // Updates the screen's copy right away and asks the server to do the same on the tower
    protected void togglePower(int index, Identifier power) {
        handler.setSelectedLocally(power, !handler.isSelected(power));
        client.interactionManager.clickButton(handler.syncId, index);
    }

    protected void editPower(Identifier power) {
        client.setScreen(new TowerPowerEditScreen(this, handler, power));
    }

    public void refresh() {
        clearAndInit();
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.fill(x, y, x + backgroundWidth, y + backgroundHeight, BACKGROUND_COLOR);
        context.drawBorder(x, y, backgroundWidth, backgroundHeight, BORDER_COLOR);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(textRenderer, title, titleX, titleY, TITLE_COLOR, false);
        context.drawText(textRenderer, Text.translatable("container.sreversupermod.tower_base.stats",
                handler.getRange(), handler.getHeight()), BUTTON_MARGIN, STATS_Y, TEXT_COLOR, false);
        drawHealthBar(context);
        drawCooldownBars(context);
        if (hasOffsetRow()) {
            context.drawText(textRenderer, Text.translatable("container.sreversupermod.tower_base.range_offset_label"),
                    BUTTON_MARGIN, LIST_TOP + (BUTTON_HEIGHT - textRenderer.fontHeight) / 2 + 1, TEXT_COLOR, false);
        }
        if (handler.getAvailablePowers().isEmpty()) {
            context.drawText(textRenderer, Text.translatable("container.sreversupermod.tower_base.no_powers"),
                    BUTTON_MARGIN, listTop(), TEXT_COLOR, false);
        }
    }

    // A white bar in the gap under each power's button, shrinking as its cooldown runs out
    private void drawCooldownBars(DrawContext context) {
        for (int i = 0; i < toggleButtons.size(); i++) {
            float left = handler.getCooldownLeft(i);
            if (left <= 0) {
                continue;
            }
            ButtonWidget button = toggleButtons.get(i);
            int barX = button.getX() - x;
            int barY = button.getY() - y + button.getHeight();
            int width = Math.max(1, Math.round(button.getWidth() * left));
            context.fill(barX, barY, barX + width, barY + COOLDOWN_BAR_HEIGHT, COOLDOWN_BAR_COLOR);
        }
    }

    // Tower health, the same colors as the boss bar: green, yellow from half, red from a quarter
    private void drawHealthBar(DrawContext context) {
        int max = Math.max(1, handler.getMaxHealth());
        int health = MathHelper.clamp(handler.getHealth(), 0, max);
        int left = BUTTON_MARGIN;
        int right = backgroundWidth - BUTTON_MARGIN;
        int bottom = HEALTH_Y + HEALTH_BAR_HEIGHT;
        context.fill(left, HEALTH_Y, right, bottom, HEALTH_BAR_BACKGROUND);
        int filled = (right - left - 2) * health / max;
        int color = health * 4 <= max ? 0xFFC03030 : health * 2 <= max ? 0xFFD0B020 : 0xFF30B040;
        context.fill(left + 1, HEALTH_Y + 1, left + 1 + filled, bottom - 1, color);
        context.drawBorder(left, HEALTH_Y, right - left, HEALTH_BAR_HEIGHT, BORDER_COLOR);
        Text label = Text.translatable("container.sreversupermod.tower_base.health", health, max);
        context.drawText(textRenderer, label, (left + right - textRenderer.getWidth(label)) / 2, HEALTH_Y + 1, TITLE_COLOR, true);
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        updateRangeButton();
        // Shows the tower's value (e.g. after someone else changed it) unless the player is typing
        // A typed value past the hidden limit stays as typed
        int towerOffset = handler.getRangeOffset();
        if (offsetField != null && !offsetField.isFocused()
                && towerOffset != Math.min(sentOffset, TowerBaseBlockEntity.MAX_RANGE_OFFSET)) {
            sentOffset = towerOffset;
            offsetField.setText(String.valueOf(towerOffset));
        }
    }

    // Follows the synced state, so it is right even if someone else toggles it
    private void updateRangeButton() {
        boolean shown = handler.isRangeShown();
        if (shownRangeState == (shown ? 1 : 0)) {
            return;
        }
        shownRangeState = shown ? 1 : 0;
        rangeButton.setMessage(Text.literal("◎").formatted(shown ? Formatting.GREEN : Formatting.DARK_GRAY));
        rangeButton.setTooltip(Tooltip.of(Text.translatable(shown
                ? "container.sreversupermod.tower_base.hide_range" : "container.sreversupermod.tower_base.show_range")));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
        drawPowerStats(context, mouseX, mouseY);
    }

    // Built every frame since the range can change while the menu is open
    private void drawPowerStats(DrawContext context, int mouseX, int mouseY) {
        powerButtons.forEach((button, power) -> {
            TowerPower towerPower = TowerPowers.get(power);
            if (!button.isHovered() || towerPower == null) {
                return;
            }
            List<Text> stats = new ArrayList<>();
            towerPower.addStats(handler.getRange(), stats);
            if (stats.isEmpty()) {
                return;
            }
            List<Text> lines = new ArrayList<>();
            lines.add(powerName(power));
            if (towerPower.statsDependOnRange()) {
                lines.add(Text.translatable("container.sreversupermod.tower_power.at_current_range").formatted(Formatting.GRAY));
            }
            stats.forEach(line -> lines.add(line.copy().formatted(Formatting.GRAY)));
            context.drawTooltip(textRenderer, lines, mouseX, mouseY);
        });
    }
}
