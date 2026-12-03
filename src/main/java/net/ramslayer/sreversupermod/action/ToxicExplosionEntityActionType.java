package net.ramslayer.sreversupermod.action;

import io.github.apace100.apoli.action.ActionConfiguration;
import io.github.apace100.apoli.action.context.EntityActionContext;
import io.github.apace100.apoli.action.type.EntityActionType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.ramslayer.sreversupermod.SreverSuperMod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

// Entity action "sreversupermod:toxic_explosion": kills the entity, death message names the item it is eating
// ("<player> blew up after eating <item>"), or just "<player> blew up" when it isn't eating anything.
// Used by the Architect's Mononucleosis; the explosion itself is a separate origins:explode in the JSON.
public class ToxicExplosionEntityActionType extends EntityActionType {
    public static final RegistryKey<DamageType> TOXIC_EXPLOSION = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, SreverSuperMod.id("toxic_explosion"));

    @Override
    public void accept(EntityActionContext context) {
        if (!(context.entity() instanceof LivingEntity living) || living.getWorld().isClient()) {
            return;
        }
        ItemStack eaten = living.isUsingItem() ? living.getActiveItem() : ItemStack.EMPTY;
        living.damage(new ToxicExplosionDamageSource(living, eaten.isEmpty() ? null : eaten.getName()), Float.MAX_VALUE);
    }

    @Override
    public @NotNull ActionConfiguration<?> getConfig() {
        return ModActionTypes.TOXIC_EXPLOSION;
    }

    public static class ToxicExplosionDamageSource extends DamageSource {
        private final @Nullable Text eatenName;

        public ToxicExplosionDamageSource(LivingEntity entity, @Nullable Text eatenName) {
            super(entity.getWorld().getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(TOXIC_EXPLOSION));
            this.eatenName = eatenName;
        }

        @Override
        public Text getDeathMessage(LivingEntity killed) {
            return eatenName == null
                    ? Text.translatable("death.attack.sreversupermod.toxic_explosion", killed.getDisplayName())
                    : Text.translatable("death.attack.sreversupermod.toxic_explosion.item", killed.getDisplayName(), eatenName);
        }
    }
}
