package dev.daniel.saddlefreehorses.mixin;

import dev.daniel.saddlefreehorses.AnimalChest;
import dev.daniel.saddlefreehorses.RideableAnimals;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractHorse.class)
public abstract class AbstractHorseMixin {
	@Shadow
	protected boolean allowStandSliding;

	@Shadow
	protected float playerJumpPendingScale;

	@Shadow
	protected SimpleContainer inventory;

	@Shadow
	public abstract boolean isTamed();

	@Shadow
	public abstract void standIfPossible();

	@Shadow
	protected abstract void createInventory();

	// Only plain horses get a mod chest; donkeys, mules and llamas already have vanilla chests
	// (and override getInventoryColumns, so this injection never runs for them).
	@Unique
	private boolean saddlefreeHorses$hasChest;

	@Inject(method = "getControllingPassenger", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$getControllingPassenger(CallbackInfoReturnable<LivingEntity> cir) {
		AbstractHorse horse = (AbstractHorse)(Object)this;
		if (RideableAnimals.canControlHorseWithoutSaddle(horse) && horse.getFirstPassenger() instanceof Player player) {
			cir.setReturnValue(player);
		}
	}

	@Inject(method = "canJump", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$canJump(CallbackInfoReturnable<Boolean> cir) {
		if (RideableAnimals.canControlHorseWithoutSaddle((AbstractHorse)(Object)this)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "onPlayerJump", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$onPlayerJump(int strength, CallbackInfo ci) {
		AbstractHorse horse = (AbstractHorse)(Object)this;
		if (!RideableAnimals.canControlHorseWithoutSaddle(horse) || horse.isSaddled()) {
			return;
		}

		if (strength < 0) {
			strength = 0;
		} else {
			this.allowStandSliding = true;
			this.standIfPossible();
		}

		if (strength >= 90) {
			this.playerJumpPendingScale = 1.0F;
		} else {
			this.playerJumpPendingScale = 0.4F + 0.4F * strength / 90.0F;
		}

		ci.cancel();
	}

	@Inject(method = "getRiddenSpeed", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$getRiddenSpeed(Player player, CallbackInfoReturnable<Float> cir) {
		AbstractHorse horse = (AbstractHorse)(Object)this;
		if (RideableAnimals.usesCommonMountStats(horse)) {
			cir.setReturnValue(RideableAnimals.applyMultiplier(RideableAnimals.COMMON_MOUNT_SPEED));
		} else if (RideableAnimals.canControlHorseWithoutSaddle(horse)) {
			// Same value vanilla would return, scaled by /setspeed so per-horse speed variation survives.
			cir.setReturnValue(RideableAnimals.applyMultiplier((float)horse.getAttributeValue(Attributes.MOVEMENT_SPEED)));
		}
	}

	// Give plain horses donkey-style chest storage. Once fitted, getInventoryColumns reports 5, so
	// vanilla's own inventory/menu (sneak + right-click) handles opening, syncing and item drops.
	@Inject(method = "getInventoryColumns", at = @At("RETURN"), cancellable = true)
	private void saddlefreeHorses$getInventoryColumns(CallbackInfoReturnable<Integer> cir) {
		AbstractHorse horse = (AbstractHorse)(Object)this;
		if (this.saddlefreeHorses$hasChest && horse.getType() == EntityType.HORSE) {
			cir.setReturnValue(AnimalChest.COLUMNS);
		}
	}

	@Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$equipChest(Player player, InteractionHand interactionHand, CallbackInfoReturnable<InteractionResult> cir) {
		AbstractHorse horse = (AbstractHorse)(Object)this;
		if (horse.getType() != EntityType.HORSE
			|| this.saddlefreeHorses$hasChest
			|| !this.isTamed()
			|| horse.isBaby()
			|| horse.isVehicle()
			|| player.isSecondaryUseActive()) {
			return;
		}

		ItemStack stack = player.getItemInHand(interactionHand);
		if (stack.is(Items.CHEST)) {
			if (!horse.level().isClientSide()) {
				this.saddlefreeHorses$hasChest = true;
				this.createInventory();
				horse.playSound(SoundEvents.DONKEY_CHEST, 1.0F, (horse.getRandom().nextFloat() - horse.getRandom().nextFloat()) * 0.2F + 1.0F);
				stack.consume(1, player);
			}

			cir.setReturnValue(InteractionResult.SUCCESS);
		}
	}

	@Inject(method = "dropEquipment", at = @At("TAIL"))
	private void saddlefreeHorses$dropChest(ServerLevel level, CallbackInfo ci) {
		// Inventory contents already drop in AbstractHorse.dropEquipment; only the chest item is ours.
		if (this.saddlefreeHorses$hasChest) {
			((AbstractHorse)(Object)this).spawnAtLocation(level, Blocks.CHEST);
			this.saddlefreeHorses$hasChest = false;
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void saddlefreeHorses$saveChest(ValueOutput valueOutput, CallbackInfo ci) {
		AnimalChest.save(valueOutput, this.saddlefreeHorses$hasChest, this.inventory);
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void saddlefreeHorses$loadChest(ValueInput valueInput, CallbackInfo ci) {
		this.saddlefreeHorses$hasChest = AnimalChest.readHasChest(valueInput);
		if (this.saddlefreeHorses$hasChest) {
			this.createInventory();
			AnimalChest.loadItems(valueInput, this.inventory);
		}
	}
}
