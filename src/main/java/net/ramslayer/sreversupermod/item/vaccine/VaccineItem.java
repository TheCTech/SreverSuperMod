package net.ramslayer.sreversupermod.item.vaccine;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.ramslayer.sreversupermod.SreverSuperMod;

// Right-click an entity to jab it for half a heart. A player also gets told who vaccinated them and
// receives the hidden shared/vaccinated power, which grants Autism (shared/sensory_overload)
// after 30 seconds and removes it again 4 hours later.
public class VaccineItem extends Item {
    public static final Identifier VACCINATED = SreverSuperMod.id("shared/vaccinated");
    public static final Identifier SOURCE = SreverSuperMod.id("vaccine");
    private static final float DAMAGE = 1.0f;

    public VaccineItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
        if (user.getWorld().isClient) {
            return ActionResult.SUCCESS;
        }

        entity.damage(user.getDamageSources().playerAttack(user), DAMAGE);
        entity.getWorld().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.BLOCK_POINTED_DRIPSTONE_LAND, SoundCategory.PLAYERS, 1.0f, 1.6f);

        if (entity instanceof ServerPlayerEntity target) {
            target.sendMessage(Text.translatable("message.sreversupermod.vaccine.given", user.getDisplayName()));
            PowerManager.getOptional(VACCINATED).ifPresent(power ->
                    PowerHolderComponent.grantPower(target, power, SOURCE, true));
        }

        if (!user.getAbilities().creativeMode) {
            stack.decrement(1);
        }
        return ActionResult.CONSUME;
    }
}
