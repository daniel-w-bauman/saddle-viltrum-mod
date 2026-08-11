package dev.daniel.saddlefreehorses.mixin;

import dev.daniel.saddlefreehorses.RideableAnimals;
import dev.daniel.saddlefreehorses.SaddlefreeChestAnimal;
import dev.daniel.saddlefreehorses.ViltrumiteMode;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void saddlefreeHorses$tickBossHealthBar(CallbackInfo ci) {
		ViltrumiteMode.tickBossHealthBar((LivingEntity)(Object)this);
	}

	@Inject(method = "travel", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$travelViltrumiteBoost(Vec3 input, CallbackInfo ci) {
		if (!((LivingEntity)(Object)this instanceof ServerPlayer player) || !ViltrumiteMode.isBoosting(player)) {
			return;
		}

		Vec3 velocity = ViltrumiteMode.getBoostVelocity(player);
		player.setDeltaMovement(velocity);
		player.move(MoverType.SELF, velocity);
		player.resetFallDistance();
		ci.cancel();
	}

	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$preventViltrumiteDamage(ServerLevel level, DamageSource damageSource, float amount, CallbackInfoReturnable<Boolean> cir) {
		if ((LivingEntity)(Object)this instanceof ServerPlayer player && ViltrumiteMode.isActive(player)) {
			player.clearFire();
			player.resetFallDistance();
			if (!ViltrumiteMode.isBossDamageSource(damageSource)) {
				cir.setReturnValue(false);
			}
		}
	}

	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float saddlefreeHorses$scaleViltrumiteBossDamage(float amount, ServerLevel level, DamageSource damageSource) {
		if ((LivingEntity)(Object)this instanceof ServerPlayer player
			&& ViltrumiteMode.isActive(player)
			&& ViltrumiteMode.isBossDamageSource(damageSource)) {
			return ViltrumiteMode.getBossRetaliationDamage(player);
		}

		return amount;
	}

	// Common mounts with custom storage spill their chest contents + the chest itself on death.
	@Inject(method = "dropEquipment", at = @At("TAIL"))
	private void saddlefreeHorses$dropChest(ServerLevel level, CallbackInfo ci) {
		if (!((LivingEntity)(Object)this instanceof SaddlefreeChestAnimal chestAnimal) || !chestAnimal.saddlefreeHorses$hasChest()) {
			return;
		}

		LivingEntity self = (LivingEntity)(Object)this;
		SimpleContainer inventory = chestAnimal.saddlefreeHorses$getChestInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (!stack.isEmpty()) {
				self.spawnAtLocation(level, stack);
			}
		}

		self.spawnAtLocation(level, Blocks.CHEST);
		chestAnimal.saddlefreeHorses$setHasChest(false);
	}
	@Inject(method = "tickRidden", at = @At("HEAD"))
	private void saddlefreeHorses$tickRiddenCommonMount(Player player, Vec3 input, CallbackInfo ci) {
		LivingEntity mount = (LivingEntity)(Object)this;
		if (RideableAnimals.canMountCommonAnimal(mount)) {
			RideableAnimals.tickRiddenCommonMount(mount, player, input);
		}
	}

	@Inject(method = "getRiddenInput", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$getRiddenInput(Player player, Vec3 input, CallbackInfoReturnable<Vec3> cir) {
		if (RideableAnimals.canMountCommonAnimal((LivingEntity)(Object)this)) {
			cir.setReturnValue(RideableAnimals.getHorseStyleInput(player));
		}
	}

	@Inject(method = "getRiddenSpeed", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$getRiddenSpeed(Player player, CallbackInfoReturnable<Float> cir) {
		if (RideableAnimals.canMountCommonAnimal((LivingEntity)(Object)this)) {
			cir.setReturnValue(RideableAnimals.applyMultiplier(RideableAnimals.COMMON_MOUNT_SPEED));
		}
	}

	@Inject(method = "getJumpPower(F)F", at = @At("RETURN"), cancellable = true)
	private void saddlefreeHorses$getJumpPower(float scale, CallbackInfoReturnable<Float> cir) {
		// Horse-family jumps route through here; only boost while a player is actually aboard.
		if (RideableAnimals.isPlayerRiddenMount((LivingEntity)(Object)this)) {
			cir.setReturnValue(RideableAnimals.applyMultiplier(cir.getReturnValue()));
		}
	}
}
