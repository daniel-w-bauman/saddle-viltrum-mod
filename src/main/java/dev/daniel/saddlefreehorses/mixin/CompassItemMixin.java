package dev.daniel.saddlefreehorses.mixin;

import dev.daniel.saddlefreehorses.CompassTargeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CompassItem.class)
public abstract class CompassItemMixin {
	@Inject(method = "inventoryTick", at = @At("HEAD"))
	private void saddlefreeHorses$updateCompassTarget(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot equipmentSlot, CallbackInfo ci) {
		if (entity instanceof ServerPlayer player) {
			CompassTargeting.updateCompass(stack, player);
		}
	}
}
