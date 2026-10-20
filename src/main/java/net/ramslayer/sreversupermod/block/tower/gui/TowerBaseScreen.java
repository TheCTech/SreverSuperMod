package net.ramslayer.sreversupermod.block.tower.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.List;

// PLACEHOLDER: plain look to be redesigned, the networking is handled by togglePower
public class TowerBaseScreen extends HandledScreen<TowerBaseScreenHandler> {
    private static final int BACKGROUND_WIDTH = 176;
    private static final int BACKGROUND_HEIGHT = 166;
    private static final int BACKGROUND_COLOR = 0xE0202020;
    private static final int BORDER_COLOR = 0xFF5A5A5A;
    private static final int TITLE_COLOR = 0xFFFFFF;
    private static final int TEXT_COLOR = 0xA0A0A0;
    private static final int STATS_Y = 18;
    private static final int LIST_TOP = 32;
    private static final int BUTTON_MARGIN = 8;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_SPACING = 2;
    private static final int EDIT_BUTTON_WIDTH = 20;

    public TowerBaseScreen(TowerBaseScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = BACKGROUND_WIDTH;
        backgroundHeight = BACKGROUND_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        List<Identifier> powers = handler.getAvailablePowers();
        int toggleWidth = backgroundWidth - 2 * BUTTON_MARGIN - EDIT_BUTTON_WIDTH - BUTTON_SPACING;
        int buttonY = y + LIST_TOP;
        for (int i = 0; i < powers.size(); i++) {
            int index = i;
            Identifier power = powers.get(i);
            addDrawableChild(ButtonWidget.builder(buttonText(power), button -> {
                        togglePower(index, power);
                        button.setMessage(buttonText(power));
                    })
                    .dimensions(x + BUTTON_MARGIN, buttonY, toggleWidth, BUTTON_HEIGHT)
                    .build());
            addDrawableChild(ButtonWidget.builder(Text.literal("✎"), button -> editPower(power))
                    .dimensions(x + BUTTON_MARGIN + toggleWidth + BUTTON_SPACING, buttonY, EDIT_BUTTON_WIDTH, BUTTON_HEIGHT)
                    .build());
            buttonY += BUTTON_HEIGHT + BUTTON_SPACING;
        }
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
        if (handler.getAvailablePowers().isEmpty()) {
            context.drawText(textRenderer, Text.translatable("container.sreversupermod.tower_base.no_powers"),
                    BUTTON_MARGIN, LIST_TOP, TEXT_COLOR, false);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
