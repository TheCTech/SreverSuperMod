package net.ramslayer.sreversupermod.item.memento;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.passive.WolfVariant;
import net.minecraft.entity.passive.WolfVariants;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;

import java.util.List;
import java.util.Optional;

// Use on an untamed wolf to turn it into the spotted variant (normally only found in savannas)
public class SpottedPaintItem extends Item {
    public SpottedPaintItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
        if (!(entity instanceof WolfEntity wolf)) {
            return ActionResult.PASS;
        }
        if (wolf.isTamed()) {
            if (!user.getWorld().isClient) {
                user.sendMessage(Text.translatable("message.sreversupermod.spotted_paint.tamed"), true);
            }
            return ActionResult.FAIL;
        }
        if (wolf.getVariant().matchesKey(WolfVariants.SPOTTED)) {
            return ActionResult.PASS;
        }
        if (user.getWorld().isClient) {
            return ActionResult.SUCCESS;
        }

        Optional<? extends RegistryEntry<WolfVariant>> spotted = user.getWorld().getRegistryManager()
                .get(RegistryKeys.WOLF_VARIANT).getEntry(WolfVariants.SPOTTED);
        if (spotted.isEmpty()) {
            return ActionResult.PASS;
        }
        wolf.setVariant(spotted.get());
        wolf.getWorld().playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(),
                SoundEvents.ITEM_DYE_USE, SoundCategory.PLAYERS, 1.0f, 1.0f);
        stack.decrementUnlessCreative(1, user);
        return ActionResult.CONSUME;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.sreversupermod.spotted_paint").formatted(Formatting.GRAY));
    }
}
