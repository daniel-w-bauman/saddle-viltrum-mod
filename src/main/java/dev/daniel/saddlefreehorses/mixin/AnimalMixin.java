package dev.daniel.saddlefreehorses.mixin;

import dev.daniel.saddlefreehorses.AnimalChest;
import dev.daniel.saddlefreehorses.RideableAnimals;
import dev.daniel.saddlefreehorses.SaddlefreeChestAnimal;
import dev.daniel.saddlefreehorses.SaddlefreeMount;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Animal.class)
public abstract class AnimalMixin implements PlayerRideableJumping, SaddlefreeMount, SaddlefreeChestAnimal {
	@Unique
	private float saddlefreeHorses$pendingJumpScale;

	@Unique
	private boolean saddlefreeHorses$hasChest;

	@Unique
	private SimpleContainer saddlefreeHorses$chestInventory;

	@Inject(method = "mobInteract", at = @At("RETURN"), cancellable = true)
	private void saddlefreeHorses$mountCommonAnimal(Player player, InteractionHand interactionHand, CallbackInfoReturnable<InteractionResult> cir) {
		Animal animal = (Animal)(Object)this;
		if (!cir.getReturnValue().consumesAction()
			&& RideableAnimals.canMountCommonAnimal(animal)
			&& !animal.isVehicle()
			&& !player.isSecondaryUseActive()) {
			if (!animal.level().isClientSide()) {
				player.startRiding(animal);
			}

			cir.setReturnValue(InteractionResult.SUCCESS);
		}
	}

	// Attach a chest (holding one, right-click) or open storage (sneak, right-click). Runs before the
	// vanilla body so a held chest is not eaten by other interactions; chests are not used by any
	// vanilla cow/sheep/pig interaction, so nothing is stolen from milking/shearing/breeding.
	@Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
	private void saddlefreeHorses$chestInteract(Player player, InteractionHand interactionHand, CallbackInfoReturnable<InteractionResult> cir) {
		Animal animal = (Animal)(Object)this;
		if (!AnimalChest.canCarryChest(animal) || animal.isVehicle()) {
			return;
		}

		if (player.isSecondaryUseActive()) {
			if (this.saddlefreeHorses$hasChest) {
				if (!animal.level().isClientSide()) {
					AnimalChest.openChestMenu(animal, this.saddlefreeHorses$getChestInventory(), player);
				}

				cir.setReturnValue(InteractionResult.SUCCESS);
			}

			return;
		}

		ItemStack stack = player.getItemInHand(interactionHand);
		if (!this.saddlefreeHorses$hasChest && stack.is(Items.CHEST)) {
			if (!animal.level().isClientSide()) {
				this.saddlefreeHorses$hasChest = true;
				AnimalChest.playChestEquipSound(animal);
				stack.consume(1, player);
			}

			cir.setReturnValue(InteractionResult.SUCCESS);
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void saddlefreeHorses$saveChest(ValueOutput valueOutput, CallbackInfo ci) {
		AnimalChest.save(valueOutput, this.saddlefreeHorses$hasChest, this.saddlefreeHorses$getChestInventory());
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void saddlefreeHorses$loadChest(ValueInput valueInput, CallbackInfo ci) {
		this.saddlefreeHorses$hasChest = AnimalChest.readHasChest(valueInput);
		if (this.saddlefreeHorses$hasChest) {
			AnimalChest.loadItems(valueInput, this.saddlefreeHorses$getChestInventory());
		}
	}

	@Override
	public boolean saddlefreeHorses$hasChest() {
		return this.saddlefreeHorses$hasChest;
	}

	@Override
	public void saddlefreeHorses$setHasChest(boolean hasChest) {
		this.saddlefreeHorses$hasChest = hasChest;
	}

	@Override
	public SimpleContainer saddlefreeHorses$getChestInventory() {
		if (this.saddlefreeHorses$chestInventory == null) {
			this.saddlefreeHorses$chestInventory = new SimpleContainer(AnimalChest.SLOTS);
		}

		return this.saddlefreeHorses$chestInventory;
	}

	@Override
	public void onPlayerJump(int strength) {
		Animal animal = (Animal)(Object)this;
		if (RideableAnimals.canMountCommonAnimal(animal)) {
			this.saddlefreeHorses$pendingJumpScale = RideableAnimals.getPendingJumpScale(strength);
		}
	}

	@Override
	public boolean canJump() {
		return RideableAnimals.canMountCommonAnimal((Animal)(Object)this);
	}

	@Override
	public void handleStartJump(int strength) {
	}

	@Override
	public void handleStopJump() {
	}

	@Override
	public float saddlefreeHorses$getPendingJumpScale() {
		return this.saddlefreeHorses$pendingJumpScale;
	}

	@Override
	public void saddlefreeHorses$setPendingJumpScale(float scale) {
		this.saddlefreeHorses$pendingJumpScale = scale;
	}
}
