package net.ramslayer.sreversupermod.block.redstone;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

// Drawn with plain fills in the vanilla container style, so it needs no texture
public class ItemUserScreen extends HandledScreen<ItemUserScreenHandler> {
    private static final int PANEL = 0xFFC6C6C6;
    private static final int PANEL_LIGHT = 0xFFFFFFFF;
    private static final int PANEL_SHADOW = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_SHADOW = 0xFF373737;
    private static final int ORB_HINT = 0x40A060FF;

    public ItemUserScreen(ItemUserScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
        playerInventoryTitleY = backgroundHeight - 94;
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int right = x + backgroundWidth;
        int bottom = y + backgroundHeight;
        context.fill(x, y, right, bottom, OUTLINE);
        context.fill(x + 1, y + 1, right - 1, bottom - 1, PANEL_LIGHT);
        context.fill(x + 3, y + 3, right - 1, bottom - 1, PANEL_SHADOW);
        context.fill(x + 3, y + 3, right - 3, bottom - 3, PANEL);
        for (Slot slot : handler.slots) {
            drawSlot(context, x + slot.x - 1, y + slot.y - 1);
        }
        Slot orb = handler.getSlot(ItemUserBlockEntity.ORB_SLOT);
        if (!orb.hasStack()) {
            context.fill(x + orb.x + 3, y + orb.y + 3, x + orb.x + 13, y + orb.y + 13, ORB_HINT);
        }
    }

    private static void drawSlot(DrawContext context, int left, int top) {
        context.fill(left, top, left + 18, top + 18, SLOT_SHADOW);
        context.fill(left + 1, top + 1, left + 18, top + 18, PANEL_LIGHT);
        context.fill(left + 1, top + 1, left + 17, top + 17, SLOT);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
