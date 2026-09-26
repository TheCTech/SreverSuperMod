package net.ramslayer.sreversupermod.mixin;

import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.item.ModItems;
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

	@Inject(method = "tick", at = @At("TAIL"))
	private void basketballBounce(CallbackInfo info) {
		ItemEntity entity = (ItemEntity) (Object) this;

		if (entity.getStack().getItem() != ModItems.BASKETBALL) {
			return;
		}

		boolean onGround = entity.isOnGround();
		Vec3d velocity = entity.getVelocity();

		if (!initialized) {
			double velocityMultiplier = 2.5;

			entity.setVelocity(
					velocity.x * velocityMultiplier,
					velocity.y * velocityMultiplier,
					velocity.z * velocityMultiplier
			);

			initialized = true;
		}

		if (onGround && previousVelocity.y < 0) {

			double bounceStrength = 1.2;
			double horizontalFriction = 1.2;

			double bounceVelocity = -previousVelocity.y * bounceStrength;

			if (bounceVelocity < 0.01) {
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

		previousVelocity = velocity;
	}
}
