package net.ramslayer.sreversupermod.item.potatohoe;

import io.github.apace100.origins.OriginsClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.ramslayer.sreversupermod.entity.ModEntities;
import net.ramslayer.sreversupermod.item.ModItems;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class PotatoHoeClient {
    private static final int BAR_WIDTH = 60;
    private static final int BAR_HEIGHT = 4;

    private static final KeyBinding OPEN_PROGRESS = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.sreversupermod.potato_progress", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.sreversupermod"));

    private static boolean originsKeyWasDown;

    public static void register() {
        EntityRendererRegistry.register(ModEntities.POTATO_PROJECTILE, FlyingItemEntityRenderer::new);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean open = false;
            while (OPEN_PROGRESS.wasPressed()) {
                open = true;
            }


            KeyBinding originsKey = OriginsClient.primaryActiveKeyBinding;
            boolean originsKeyDown = originsKey != null && originsKey.isPressed();
            if (originsKeyDown && !originsKeyWasDown) {
                open = true;
            }
            originsKeyWasDown = originsKeyDown;

            if (open && client.currentScreen == null && client.player != null && PotatoHoeItem.hasClass(client.player)) {
                client.setScreen(new PotatoHoeScreen());
            }
        });

        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
            ClientPlayerEntity player = MinecraftClient.getInstance().player;
            if (stack.isOf(ModItems.POTATO_HOE) && player != null) {
                appendHoeTooltip(player, lines);
            }
        });

        HudRenderCallback.EVENT.register(PotatoHoeClient::renderLevelBar);
    }

    private static void appendHoeTooltip(ClientPlayerEntity player, List<Text> lines) {
        if (!PotatoHoeItem.hasClass(player)) {
            lines.add(1, Text.translatable("tooltip.sreversupermod.potato_hoe.unusable").formatted(Formatting.RED));
            return;
        }

        int count = PotatoHoeItem.getPotatoCount(player);
        int level = PotatoHoeLevels.levelFor(count);

        int line = 1;


        if (Screen.hasShiftDown()) {
            lines.add(line++, Text.translatable("tooltip.sreversupermod.potato_hoe.stats").formatted(Formatting.YELLOW));
            for (PotatoHoeStat stat : PotatoHoeStat.values()) {
                if (stat != PotatoHoeStat.ATTACK_DAMAGE) {
                    lines.add(line++, Text.literal(" ").append(stat.line(level, false)));
                }
            }
        } else if (Screen.hasControlDown()) {
            lines.add(line++, Text.translatable("tooltip.sreversupermod.potato_hoe.abilities").formatted(Formatting.YELLOW));
            for (PotatoHoeAbility ability : PotatoHoeAbility.values()) {
                if (ability.isUnlocked(level)) {
                    lines.add(line++, Text.literal(" ").append(ability.getName()).append(": ").formatted(Formatting.GREEN)
                            .append(ability.getStat(level).copy().formatted(Formatting.GRAY)));
                }
            }
            PotatoHoeAbility next = nextAbility(level);
            if (next != null) {
                lines.add(line, Text.translatable("tooltip.sreversupermod.potato_hoe.next", next.getName(), next.level).formatted(Formatting.DARK_GRAY));
            }
        } else {
            lines.add(line++, Text.translatable("tooltip.sreversupermod.potato_hoe.level", level, PotatoHoeLevels.MAX_LEVEL).formatted(Formatting.GOLD));
            lines.add(line++, level < PotatoHoeLevels.MAX_LEVEL
                    ? Text.translatable("tooltip.sreversupermod.potato_hoe.progress", count, PotatoHoeLevels.threshold(level + 1)).formatted(Formatting.GRAY)
                    : Text.translatable("tooltip.sreversupermod.potato_hoe.max_level").formatted(Formatting.GRAY));
            lines.add(line, Text.translatable("tooltip.sreversupermod.potato_hoe.hint").formatted(Formatting.DARK_GRAY));
        }
    }

    public static PotatoHoeAbility nextAbility(int level) {
        for (PotatoHoeAbility ability : PotatoHoeAbility.values()) {
            if (!ability.isUnlocked(level)) {
                return ability;
            }
        }
        return null;
    }

    private static void renderLevelBar(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden || player.isSpectator() || client.currentScreen instanceof PotatoHoeScreen
                || !isHoe(player.getMainHandStack()) && !isHoe(player.getOffHandStack())
                || !PotatoHoeItem.hasClass(player)) {
            return;
        }

        int count = PotatoHoeItem.getPotatoCount(player);
        int level = PotatoHoeLevels.levelFor(count);

        float progress = 1f;
        Text label = Text.translatable("hud.sreversupermod.potato_hoe.max_level", level);
        if (level < PotatoHoeLevels.MAX_LEVEL) {
            int start = PotatoHoeLevels.threshold(level);
            int end = PotatoHoeLevels.threshold(level + 1);
            progress = (float) (count - start) / (end - start);
            label = Text.translatable("hud.sreversupermod.potato_hoe.level", level, count, end);
        }

        int x = context.getScaledWindowWidth() / 2 + 91 + 6;
        int y = context.getScaledWindowHeight() - 8;

        context.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, 0xFF000000);
        context.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF3A2A12);
        context.fill(x, y, x + Math.round(BAR_WIDTH * progress), y + BAR_HEIGHT, 0xFFE0B040);
        context.drawTextWithShadow(client.textRenderer, label, x, y - 11, 0xFFE0B040);
    }

    private static boolean isHoe(ItemStack stack) {
        return stack.isOf(ModItems.POTATO_HOE);
    }
}