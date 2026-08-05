package dev.daniel.saddlefreehorses.mixin;

import java.util.List;

import dev.daniel.saddlefreehorses.DogPortalTeleport;
import dev.daniel.saddlefreehorses.ViltrumiteMode;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	@Unique
	private List<Wolf> saddlefreeHorses$portalDogs = List.of();

	@Inject(method = "doTick", at = @At("TAIL"))
	private void saddlefreeHorses$tickViltrumiteMode(CallbackInfo ci) {
		ViltrumiteMode.tick((ServerPlayer)(Object)this);
	}

	@Inject(method = "teleport", at = @At("HEAD"))
	private void saddlefreeHorses$capturePortalDogs(TeleportTransition teleportTransition, CallbackInfoReturnable<ServerPlayer> cir) {
		ServerPlayer player = (ServerPlayer)(Object)this;
		ServerLevel origin = player.level();
		ServerLevel destination = teleportTransition.newLevel();

		if (!DogPortalTeleport.isNetherPortalTrip(origin, destination)) {
			this.saddlefreeHorses$portalDogs = List.of();
			return;
		}

		this.saddlefreeHorses$portalDogs = DogPortalTeleport.collectNearbyStandingOwnedDogs(player, origin);
	}

	@Inject(method = "teleport", at = @At("RETURN"))
	private void saddlefreeHorses$teleportPortalDogs(TeleportTransition teleportTransition, CallbackInfoReturnable<ServerPlayer> cir) {
		if (this.saddlefreeHorses$portalDogs.isEmpty() || cir.getReturnValue() == null) {
			this.saddlefreeHorses$portalDogs = List.of();
			return;
		}

		ServerPlayer player = cir.getReturnValue();
		DogPortalTeleport.teleportDogsToPlayer(this.saddlefreeHorses$portalDogs, player, teleportTransition.newLevel());
		this.saddlefreeHorses$portalDogs = List.of();
	}
}
