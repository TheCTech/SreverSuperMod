package net.ramslayer.sreversupermod.mixin;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FireworkExplosionComponent;
import net.minecraft.component.type.FireworksComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.server.network.ServerPlayerEntity;
import net.ramslayer.sreversupermod.item.ModItems;
import net.ramslayer.sreversupermod.power.MarioAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public class BasketballItemEntityMixin {

	@Unique
	private Vec3d previousVelocity = Vec3d.ZERO;

	@Unique
	private boolean initialized = false;

	@Unique
	private boolean fireworkTriggered = false;

	// Where the ball was thrown from, for the Mario half-court shot advancement
	@Unique
	private Vec3d throwPos = null;

	@Inject(method = "tick", at = @At("TAIL"))
	private void basketballBounce(CallbackInfo info) {
		ItemEntity entity = (ItemEntity) (Object) this;

		if (entity.getStack().getItem() != ModItems.BASKETBALL) {
			return;
		}

		boolean onGround = entity.isOnGround();
		Vec3d velocity = entity.getVelocity();

		if (!initialized) {
			throwPos = entity.getPos();
			double velocityMultiplier = 2.0;

			entity.setVelocity(
					velocity.x * velocityMultiplier,
					velocity.y * velocityMultiplier,
					velocity.z * velocityMultiplier
			);

			initialized = true;
		}


		BlockPos pos = entity.getBlockPos();


		if (entity.getWorld().getBlockState(pos).isOf(Blocks.TRIPWIRE) && !fireworkTriggered) {
			fireworkTriggered = true;

			if (velocity.y > 0) {
				entity.setVelocity(Vec3d.ZERO);
				entity.getWorld().playSound(
						null,
						entity.getBlockPos(),
						SoundEvents.ENTITY_VILLAGER_NO,
						SoundCategory.NEUTRAL,
						1.0F,
						1.0F
				);
			} else {
				if (!entity.getWorld().isClient) {
					ItemStack fireworkStack = createFirework();

					FireworkRocketEntity firework = new FireworkRocketEntity(
							entity.getWorld(),
							entity.getX(),
							entity.getY(),
							entity.getZ(),
							fireworkStack
					);

					entity.getWorld().spawnEntity(firework);

					if (entity.getOwner() instanceof ServerPlayerEntity thrower && throwPos != null) {
						MarioAdvancements.basketScored(thrower, throwPos, entity.getPos());
					}
				}
			}
		}

		if (onGround && previousVelocity.y < 0) {
			entity.setPickupDelay(0);

			double bounceStrength = 1.2;
			double horizontalFriction = 1.2;

			if (fireworkTriggered) bounceStrength *= 0.5;

			double bounceVelocity = -previousVelocity.y * bounceStrength;

			if (bounceVelocity < 0.08) {
				entity.setVelocity(
						velocity.x * horizontalFriction,
						0,
						velocity.z * horizontalFriction
				);
			} else {
				entity.setVelocity(
						velocity.x * horizontalFriction,
						bounceVelocity,
						velocity.z * horizontalFriction
				);
			}
		}

		previousVelocity = entity.getVelocity();
	}

	@Unique
	private static ItemStack createFirework() {
		ItemStack fireworkStack = new ItemStack(Items.FIREWORK_ROCKET);

		FireworkExplosionComponent explosion = new FireworkExplosionComponent(
				FireworkExplosionComponent.Type.SMALL_BALL,

				new IntArrayList(new int[] {
						0xFF0000,
						0xFFFFFF
				}),

				new IntArrayList(new int[] {
						0xFFFF00
				}),

				true,
				true
		);

		FireworksComponent fireworks = new FireworksComponent(
				0,
				java.util.List.of(explosion)
		);

		fireworkStack.set(
				DataComponentTypes.FIREWORKS,
				fireworks
		);

		return fireworkStack;
	}
}
