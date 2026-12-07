package net.ramslayer.sreversupermod.block.redstone;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

// Four digits, each with an up arrow above and a down arrow below
public class WirelessScreen extends HandledScreen<WirelessScreenHandler> {
    private static final int BACKGROUND_COLOR = 0xE0202020;
    private static final int BORDER_COLOR = 0xFF5A5A5A;
    private static final int TITLE_COLOR = 0xFFFFFF;
    private static final int BOX_COLOR = 0xFF101010;
    private static final int DIGIT_COLOR = 0xFF3030;
    private static final int ARROW_COLOR = 0xFFA0A0A0;
    private static final int ARROW_HOVER_COLOR = 0xFFFFFFFF;
    private static final int COLUMN_WIDTH = 20;
    private static final int COLUMN_SPACING = 8;
    private static final int ARROW_HEIGHT = 10;
    private static final int BOX_HEIGHT = 18;
    private static final int UP_Y = 20;
    private static final int BOX_Y = UP_Y + ARROW_HEIGHT + 3;
    private static final int DOWN_Y = BOX_Y + BOX_HEIGHT + 3;

    public WirelessScreen(WirelessScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = WirelessChannels.DIGITS * COLUMN_WIDTH + (WirelessChannels.DIGITS - 1) * COLUMN_SPACING + 32;
        backgroundHeight = DOWN_Y + ARROW_HEIGHT + 10;
    }

    @Override
    protected void init() {
        super.init();
        titleX = (backgroundWidth - textRenderer.getWidth(title)) / 2;
    }

    private int columnX(int digit) {
        return x + 16 + digit * (COLUMN_WIDTH + COLUMN_SPACING);
    }

    // Button id of the arrow under the mouse, or -1
    private int arrowAt(double mouseX, double mouseY) {
        for (int digit = 0; digit < WirelessChannels.DIGITS; digit++) {
            int left = columnX(digit);
            if (mouseX < left || mouseX >= left + COLUMN_WIDTH) {
                continue;
            }
            if (mouseY >= y + UP_Y && mouseY < y + UP_Y + ARROW_HEIGHT) {
                return digit;
            }
            if (mouseY >= y + DOWN_Y && mouseY < y + DOWN_Y + ARROW_HEIGHT) {
                return digit + WirelessChannels.DIGITS;
            }
        }
        return -1;
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.fill(x, y, x + backgroundWidth, y + backgroundHeight, BORDER_COLOR);
        context.fill(x + 1, y + 1, x + backgroundWidth - 1, y + backgroundHeight - 1, BACKGROUND_COLOR);
        int hovered = arrowAt(mouseX, mouseY);
        int channel = handler.getChannel();
        for (int digit = 0; digit < WirelessChannels.DIGITS; digit++) {
            int left = columnX(digit);
            int center = left + COLUMN_WIDTH / 2;
            drawArrow(context, center, y + UP_Y, true, hovered == digit);
            drawArrow(context, center, y + DOWN_Y, false, hovered == digit + WirelessChannels.DIGITS);
            context.fill(left, y + BOX_Y, left + COLUMN_WIDTH, y + BOX_Y + BOX_HEIGHT, BORDER_COLOR);
            context.fill(left + 1, y + BOX_Y + 1, left + COLUMN_WIDTH - 1, y + BOX_Y + BOX_HEIGHT - 1, BOX_COLOR);
            String text = Integer.toString(WirelessScreenHandler.getDigit(channel, digit));
            context.drawText(textRenderer, text, center - textRenderer.getWidth(text) / 2 + 1,
                    y + BOX_Y + (BOX_HEIGHT - 8) / 2 + 1, DIGIT_COLOR, false);
        }
    }

    private void drawArrow(DrawContext context, int center, int top, boolean up, boolean hovered) {
        int color = hovered ? ARROW_HOVER_COLOR : ARROW_COLOR;
        for (int row = 0; row < ARROW_HEIGHT; row++) {
            int half = up ? row : ARROW_HEIGHT - 1 - row;
            context.fill(center - half - 1, top + row, center + half + 1, top + row + 1, color);
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(textRenderer, title, titleX, titleY, TITLE_COLOR, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int id = arrowAt(mouseX, mouseY);
        if (button == 0 && id >= 0) {
            client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            client.interactionManager.clickButton(handler.syncId, id);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
