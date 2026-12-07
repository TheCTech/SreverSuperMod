package net.ramslayer.sreversupermod.item.soulorb;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// Use to bind the orb to yourself. An Item User holding a bound orb acts as that player.
public class SoulOrbItem extends Item {
    public SoulOrbItem(Settings settings) {
        super(settings);
    }

    // The player this orb is bound to, or null if it is unbound
    @Nullable
    public static GameProfile getBoundProfile(ItemStack stack) {
        ProfileComponent profile = stack.get(DataComponentTypes.PROFILE);
        if (profile == null || profile.id().isEmpty()) {
            return null;
        }
        return profile.gameProfile();
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        // An Item User using the orb would bind it to its own fake player
        if (player instanceof FakePlayer) {
            return TypedActionResult.pass(stack);
        }
        if (!world.isClient) {
            stack.set(DataComponentTypes.PROFILE, new ProfileComponent(player.getGameProfile()));
            player.sendMessage(Text.translatable("message.sreversupermod.soul_orb.bound"), true);
        }
        world.playSound(player, player.getBlockPos(), SoundEvents.PARTICLE_SOUL_ESCAPE.value(), SoundCategory.PLAYERS, 1.0F, 1.0F);
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return stack.contains(DataComponentTypes.PROFILE) || super.hasGlint(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        ProfileComponent profile = stack.get(DataComponentTypes.PROFILE);
        if (profile == null || profile.name().isEmpty()) {
            tooltip.add(Text.translatable("tooltip.sreversupermod.soul_orb.unbound").formatted(Formatting.GRAY));
        } else {
            tooltip.add(Text.translatable("tooltip.sreversupermod.soul_orb.bound", profile.name().get()).formatted(Formatting.GRAY));
        }
    }
}
