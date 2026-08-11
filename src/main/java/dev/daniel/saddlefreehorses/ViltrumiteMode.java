package dev.daniel.saddlefreehorses;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import dev.daniel.saddlefreehorses.entity.IronColossusAberrationEntity;
import dev.daniel.saddlefreehorses.entity.PrimevalTyrantEntity;
import dev.daniel.saddlefreehorses.mixin.EntityAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.AABB;

public final class ViltrumiteMode {
	private static final double MIN_BOOST_SPEED = 0.9D;
	private static final double MAX_BOOST_SPEED = 2.4D;
	private static final int BOOST_RAMP_TICKS = 200;
	private static final int FALL_FLYING_SHARED_FLAG = 7;
	private static final int DEBUG_LOG_INTERVAL_TICKS = 10;
	private static final double STUCK_DISTANCE_EPSILON = 0.03D;
	private static final int IMPACT_BREAK_RADIUS = 2;
	private static final int BOOST_TUNNEL_LENGTH_BLOCKS = 9;
	private static final int BOOST_TUNNEL_HALF_WIDTH = 1;
	private static final double BOOST_TUNNEL_SAMPLE_STEP = 0.5D;
	private static final double BOOST_TUNNEL_BODY_PADDING = 0.75D;
	private static final double BOOST_TUNNEL_FLOOR_PADDING = 0.75D;
	private static final double TUNNEL_ENTITY_SEARCH_PADDING = 2.0D;
	private static final float BOSS_TUNNEL_KILL_HEALTH_FRACTION = 0.2F;
	private static final int BOSS_DEATH_PARTICLE_COUNT = 160;
	private static final double BOSS_BAR_VISIBLE_RANGE = 256.0D;
	private static final double BOSS_BAR_VISIBLE_RANGE_SQUARED = BOSS_BAR_VISIBLE_RANGE * BOSS_BAR_VISIBLE_RANGE;
	private static final int BOSS_BAR_REMOVE_AFTER_TICKS = 40;
	private static final int BOSS_BAR_DEBUG_INTERVAL_TICKS = 100;
	private static final float ORDINARY_MOB_DAMAGE = 10000.0F;
	private static final float BOSS_DAMAGE = 60.0F;
	private static final float BOSS_DAMAGE_SPRINT_MULTIPLIER = 2.0F;
	private static final float BOSS_TUNNEL_DAMAGE = BOSS_DAMAGE * BOSS_DAMAGE_SPRINT_MULTIPLIER;
	private static final float BOSS_RETALIATION_MAX_HEALTH_FRACTION = 0.1F;
	private static final Set<UUID> ACTIVE_PLAYERS = new HashSet<>();
	private static final Set<UUID> WALL_DESTRUCTION_DISABLED_PLAYERS = new HashSet<>();
	private static final Set<UUID> BOOSTING_PLAYERS = new HashSet<>();
	private static final Set<UUID> SPRINTING_PLAYERS = new HashSet<>();
	private static final Map<UUID, Integer> BOOST_TICKS = new HashMap<>();
	private static final Map<UUID, BoostRay> BOOST_RAYS = new HashMap<>();
	private static final Map<UUID, Vec3> LAST_BOOST_POSITIONS = new HashMap<>();
	private static final Map<UUID, Integer> STUCK_TICKS = new HashMap<>();
	private static final Map<UUID, ServerBossEvent> BOSS_EVENTS = new HashMap<>();
	private static final Map<UUID, Long> BOSS_BAR_LAST_SEEN_TICKS = new HashMap<>();
	private static final Map<UUID, Long> BOSS_BAR_LAST_LOG_TICKS = new HashMap<>();

	private ViltrumiteMode() {
	}

	public static void register() {
		PayloadTypeRegistry.playC2S().register(ViltrumiteFlightPayload.TYPE, ViltrumiteFlightPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(ViltrumiteWallDestructionPayload.TYPE, ViltrumiteWallDestructionPayload.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(
			ViltrumiteFlightPayload.TYPE,
			(payload, context) -> setFlightInput(context.player(), payload)
		);
		ServerPlayerEvents.JOIN.register(player -> sendWallDestructionState(player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> deactivate(handler.player));
		ServerTickEvents.END_WORLD_TICK.register(ViltrumiteMode::cleanupBossBars);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			BOSS_EVENTS.clear();
			BOSS_BAR_LAST_SEEN_TICKS.clear();
			BOSS_BAR_LAST_LOG_TICKS.clear();
		});
	}

	public static boolean isActive(ServerPlayer player) {
		return ACTIVE_PLAYERS.contains(player.getUUID());
	}

	public static boolean setActive(ServerPlayer player, boolean active) {
		boolean changed;
		if (active) {
			changed = ACTIVE_PLAYERS.add(player.getUUID());
		} else {
			changed = ACTIVE_PLAYERS.remove(player.getUUID());
		}

		if (!active) {
			WALL_DESTRUCTION_DISABLED_PLAYERS.remove(player.getUUID());
			BOOSTING_PLAYERS.remove(player.getUUID());
			SPRINTING_PLAYERS.remove(player.getUUID());
			BOOST_TICKS.remove(player.getUUID());
			BOOST_RAYS.remove(player.getUUID());
			LAST_BOOST_POSITIONS.remove(player.getUUID());
			STUCK_TICKS.remove(player.getUUID());
			if (shouldGrantSurvivalFlight(player)) {
				player.noPhysics = false;
			}
			setFallFlyingVisual(player, false);
		}

		applyFlightAbility(player);
		sendWallDestructionState(player);
		return changed;
	}

	public static void deactivate(ServerPlayer player) {
		setActive(player, false);
	}

	public static void tick(ServerPlayer player) {
		if (!isActive(player)) {
			return;
		}

		player.clearFire();
		player.resetFallDistance();
		applyFlightAbility(player);
		applyBoost(player);
	}

	public static void setFlightInput(ServerPlayer player, ViltrumiteFlightPayload payload) {
		boolean sprintHeld = payload.sprintHeld();
		boolean thrusting = payload.thrusting();
		if (sprintHeld && isActive(player)) {
			SPRINTING_PLAYERS.add(player.getUUID());
		} else {
			SPRINTING_PLAYERS.remove(player.getUUID());
		}

		if (thrusting && isActive(player)) {
			player.noPhysics = isWallDestructionEnabled(player);
			BOOSTING_PLAYERS.add(player.getUUID());
			BOOST_RAYS.put(player.getUUID(), new BoostRay(
				new Vec3(payload.eyeX(), payload.eyeY(), payload.eyeZ()),
				new Vec3(payload.lookX(), payload.lookY(), payload.lookZ()).normalize(),
				payload.hasTarget() ? BlockPos.of(payload.targetPos()) : null
			));
			int boostTicks = BOOST_TICKS.getOrDefault(player.getUUID(), 0);
			if (boostTicks == 0 || boostTicks % DEBUG_LOG_INTERVAL_TICKS == 0) {
				SaddlefreeHorses.LOGGER.info(
					"[viltrumite-debug][server-input] player={} sprintHeld={} thrusting={} packetEye={} packetLook={} target={} serverPos={} serverDelta={} flying={} fallFlying={}",
					player.getScoreboardName(),
					sprintHeld,
					thrusting,
					formatVec(new Vec3(payload.eyeX(), payload.eyeY(), payload.eyeZ())),
					formatVec(new Vec3(payload.lookX(), payload.lookY(), payload.lookZ())),
					payload.hasTarget() ? BlockPos.of(payload.targetPos()).toShortString() : "none",
					formatVec(player.position()),
					formatVec(player.getDeltaMovement()),
					player.getAbilities().flying,
					player.isFallFlying()
				);
			}
		} else {
			boolean wasBoosting = BOOSTING_PLAYERS.remove(player.getUUID());
			BOOST_TICKS.remove(player.getUUID());
			BOOST_RAYS.remove(player.getUUID());
			LAST_BOOST_POSITIONS.remove(player.getUUID());
			STUCK_TICKS.remove(player.getUUID());
			if (shouldGrantSurvivalFlight(player)) {
				player.noPhysics = false;
			}
			if (wasBoosting && isActive(player) && shouldGrantSurvivalFlight(player)) {
				setFallFlyingVisual(player, false);
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.setDeltaMovement(Vec3.ZERO);
				SaddlefreeHorses.LOGGER.info(
					"[viltrumite-debug][server] boost stop player={} pos={} delta={} flying={} fallFlying={}",
					player.getScoreboardName(),
					formatVec(player.position()),
					formatVec(player.getDeltaMovement()),
					player.getAbilities().flying,
					player.isFallFlying()
				);
			}
		}
	}

	public static boolean canSuperBreak(ServerPlayer player, BlockState state) {
		return isActive(player) && isBreakable(state, player.level(), player.blockPosition());
	}

	public static boolean isWallDestructionEnabled(ServerPlayer player) {
		return isActive(player) && wantsWallDestructionEnabled(player);
	}

	public static boolean setWallDestructionEnabled(ServerPlayer player, boolean enabled) {
		boolean changed;
		if (enabled) {
			changed = WALL_DESTRUCTION_DISABLED_PLAYERS.remove(player.getUUID());
		} else {
			changed = WALL_DESTRUCTION_DISABLED_PLAYERS.add(player.getUUID());
		}

		player.noPhysics = enabled && isBoosting(player);
		sendWallDestructionState(player);
		return changed;
	}

	public static boolean isBoosting(ServerPlayer player) {
		return isActive(player) && BOOSTING_PLAYERS.contains(player.getUUID()) && shouldGrantSurvivalFlight(player);
	}

	public static Vec3 getBoostVelocity(ServerPlayer player) {
		Vec3 look = BOOST_RAYS.getOrDefault(
			player.getUUID(),
			new BoostRay(player.getEyePosition(), player.getLookAngle().normalize(), null)
		).look();
		return look.scale(getBoostSpeed(BOOST_TICKS.getOrDefault(player.getUUID(), 0)));
	}

	public static void breakImpactBlocks(ServerPlayer player, ServerLevel level, BlockPos origin) {
		if (!isWallDestructionEnabled(player) || !isImpactBreaking(player)) {
			return;
		}

		int radius = IMPACT_BREAK_RADIUS;
		int radiusSquared = radius * radius;
		BlockPos.betweenClosedStream(origin.offset(-radius, -radius, -radius), origin.offset(radius, radius, radius))
			.filter(pos -> pos.distSqr(origin) <= radiusSquared)
			.forEach(pos -> {
				BlockState state = level.getBlockState(pos);
				if (isBreakable(state, level, pos)) {
					level.destroyBlock(pos, true, player);
				}
			});
	}

	public static boolean trySuperAttack(ServerPlayer player, Entity target) {
		if (!isActive(player)) {
			return false;
		}

		LivingEntity livingTarget = getLivingAttackTarget(target);
		if (livingTarget == null || livingTarget instanceof ServerPlayer) {
			return false;
		}

		if (isBossTarget(livingTarget)) {
			livingTarget.hurtServer(player.level(), player.damageSources().playerAttack(player), getBossAttackDamage(player));
		} else if (livingTarget instanceof Mob) {
			livingTarget.hurtServer(player.level(), player.damageSources().playerAttack(player), ORDINARY_MOB_DAMAGE);
		} else {
			return false;
		}

		player.resetAttackStrengthTicker();
		return true;
	}

	public static boolean isBossDamageSource(net.minecraft.world.damagesource.DamageSource damageSource) {
		return isBossEntity(damageSource.getEntity()) || isBossEntity(damageSource.getDirectEntity());
	}

	public static float getBossRetaliationDamage(ServerPlayer player) {
		return player.getMaxHealth() * BOSS_RETALIATION_MAX_HEALTH_FRACTION;
	}

	public static void tickBossHealthBar(LivingEntity entity) {
		if (!isCustomBossBarTarget(entity) || !(entity.level() instanceof ServerLevel level)) {
			return;
		}

		BOSS_BAR_LAST_SEEN_TICKS.put(entity.getUUID(), level.getGameTime());
		updateBossBar(level, entity);
	}

	private static void applyFlightAbility(ServerPlayer player) {
		Abilities abilities = player.getAbilities();
		if (isActive(player) && shouldGrantSurvivalFlight(player)) {
			if (!abilities.mayfly) {
				abilities.mayfly = true;
				player.onUpdateAbilities();
			}
			return;
		}

		if (!player.isCreative() && !player.isSpectator() && (abilities.mayfly || abilities.flying)) {
			abilities.mayfly = false;
			abilities.flying = false;
			player.onUpdateAbilities();
		}
	}

	private static boolean shouldGrantSurvivalFlight(ServerPlayer player) {
		return !player.isCreative() && !player.isSpectator();
	}

	private static void applyBoost(ServerPlayer player) {
		if (!isBoosting(player)) {
			if (shouldGrantSurvivalFlight(player)) {
				player.noPhysics = false;
			}
			return;
		}

		player.noPhysics = isWallDestructionEnabled(player);
		setFallFlyingVisual(player, true);
		BOOST_TICKS.merge(player.getUUID(), 1, Integer::sum);
		TunnelBreakStats tunnelStats = breakBoostTunnel(player);
		Vec3 velocity = getBoostVelocity(player);
		player.setDeltaMovement(velocity);
		logServerBoost(player, velocity, tunnelStats);
	}

	public static double getBoostSpeed(int boostTicks) {
		double progress = Math.min(1.0D, boostTicks / (double)BOOST_RAMP_TICKS);
		return MIN_BOOST_SPEED + (MAX_BOOST_SPEED - MIN_BOOST_SPEED) * progress;
	}

	private static void setFallFlyingVisual(ServerPlayer player, boolean value) {
		((EntityAccessor)player).saddlefreeHorses$setSharedFlag(FALL_FLYING_SHARED_FLAG, value);
	}

	private static TunnelBreakStats breakBoostTunnel(ServerPlayer player) {
		if (!isWallDestructionEnabled(player)) {
			return TunnelBreakStats.empty();
		}

		ServerLevel level = player.level();
		BoostRay ray = BOOST_RAYS.getOrDefault(
			player.getUUID(),
			new BoostRay(player.getEyePosition(), player.getLookAngle().normalize(), null)
		);
		Set<BlockPos> positions = new HashSet<>();
		BlockPos anchor = ray.target() != null ? ray.target() : BlockPos.containing(ray.origin().add(ray.look().scale(1.0D)));

		collectAxisAlignedTunnel(positions, anchor, ray.look());
		collectPlayerSizedTunnel(positions, player, ray.look());

		int breakable = 0;
		int destroyed = 0;
		for (BlockPos pos : positions) {
			BlockState state = level.getBlockState(pos);
			if (isBreakable(state, level, pos)) {
				breakable++;
				if (level.destroyBlock(pos, true, player)) {
					destroyed++;
				}
			}
		}
		killBoostTunnelEntities(player, level, ray.look());

		return TunnelBreakStats.from(positions, breakable, destroyed, anchor, ray.target());
	}

	private static void killBoostTunnelEntities(ServerPlayer player, ServerLevel level, Vec3 look) {
		List<AABB> tunnelBoxes = collectEntityTunnelBoxes(player, look);
		AABB searchBox = enclosingBox(tunnelBoxes).inflate(TUNNEL_ENTITY_SEARCH_PADDING);
		Set<UUID> killed = new HashSet<>();
		for (Entity entity : level.getEntities(player, searchBox, entity -> entity != player && tunnelIntersects(tunnelBoxes, entity.getBoundingBox()))) {
			LivingEntity target = getLivingAttackTarget(entity);
			if (target == null || target == player || !killed.add(target.getUUID())) {
				continue;
			}

			if (isBossTarget(target)) {
				damageOrKillTunnelBoss(player, level, target);
				continue;
			}

			target.kill(level);
		}

		for (EnderDragon dragon : level.getEntitiesOfClass(EnderDragon.class, searchBox.inflate(32.0D), dragon -> dragonPartsIntersect(tunnelBoxes, dragon))) {
			if (!killed.add(dragon.getUUID())) {
				continue;
			}

			damageOrKillTunnelBoss(player, level, dragon);
		}
	}

	private static void damageOrKillTunnelBoss(ServerPlayer player, ServerLevel level, LivingEntity target) {
		if (canTunnelKillBoss(target)) {
			spawnBossTunnelDeathParticles(level, target);
			target.kill(level);
			return;
		}

		target.hurtServer(level, player.damageSources().playerAttack(player), BOSS_TUNNEL_DAMAGE);
	}

	private static List<AABB> collectEntityTunnelBoxes(ServerPlayer player, Vec3 look) {
		List<AABB> boxes = new ArrayList<>();
		AABB playerBox = player.getBoundingBox();
		AABB body = new AABB(
			playerBox.minX - BOOST_TUNNEL_BODY_PADDING,
			playerBox.minY - BOOST_TUNNEL_FLOOR_PADDING,
			playerBox.minZ - BOOST_TUNNEL_BODY_PADDING,
			playerBox.maxX + BOOST_TUNNEL_BODY_PADDING,
			playerBox.maxY + BOOST_TUNNEL_BODY_PADDING,
			playerBox.maxZ + BOOST_TUNNEL_BODY_PADDING
		);
		int samples = (int)Math.ceil(BOOST_TUNNEL_LENGTH_BLOCKS / BOOST_TUNNEL_SAMPLE_STEP);
		for (int sample = 0; sample <= samples; sample++) {
			double distance = sample * BOOST_TUNNEL_SAMPLE_STEP;
			boxes.add(body.move(look.scale(distance)));
		}
		return boxes;
	}

	private static AABB enclosingBox(List<AABB> boxes) {
		AABB result = boxes.get(0);
		for (int index = 1; index < boxes.size(); index++) {
			AABB box = boxes.get(index);
			result = new AABB(
				Math.min(result.minX, box.minX),
				Math.min(result.minY, box.minY),
				Math.min(result.minZ, box.minZ),
				Math.max(result.maxX, box.maxX),
				Math.max(result.maxY, box.maxY),
				Math.max(result.maxZ, box.maxZ)
			);
		}
		return result;
	}

	private static boolean tunnelIntersects(List<AABB> tunnelBoxes, AABB entityBox) {
		for (AABB tunnelBox : tunnelBoxes) {
			if (tunnelBox.intersects(entityBox)) {
				return true;
			}
		}
		return false;
	}

	private static boolean dragonPartsIntersect(List<AABB> tunnelBoxes, EnderDragon dragon) {
		if (tunnelIntersects(tunnelBoxes, dragon.getBoundingBox())) {
			return true;
		}

		for (EnderDragonPart part : dragon.getSubEntities()) {
			if (tunnelIntersects(tunnelBoxes, part.getBoundingBox())) {
				return true;
			}
		}
		return false;
	}

	private static boolean canTunnelKillBoss(LivingEntity target) {
		return target.getHealth() <= target.getMaxHealth() * BOSS_TUNNEL_KILL_HEALTH_FRACTION;
	}

	private static void spawnBossTunnelDeathParticles(ServerLevel level, LivingEntity target) {
		AABB box = target.getBoundingBox();
		double centerX = (box.minX + box.maxX) * 0.5D;
		double centerY = (box.minY + box.maxY) * 0.5D;
		double centerZ = (box.minZ + box.maxZ) * 0.5D;
		double width = Math.max(box.getXsize(), box.getZsize());
		double height = box.getYsize();
		level.sendParticles(ParticleTypes.EXPLOSION, centerX, centerY, centerZ, 8, width * 0.35D, height * 0.35D, width * 0.35D, 0.0D);
		level.sendParticles(ParticleTypes.CRIT, centerX, centerY, centerZ, BOSS_DEATH_PARTICLE_COUNT, width * 0.45D, height * 0.45D, width * 0.45D, 0.35D);
		level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, centerX, centerY, centerZ, BOSS_DEATH_PARTICLE_COUNT / 2, width * 0.4D, height * 0.4D, width * 0.4D, 0.2D);
	}

	private static void collectPlayerSizedTunnel(Set<BlockPos> positions, ServerPlayer player, Vec3 look) {
		AABB playerBox = player.getBoundingBox();
		AABB body = new AABB(
			playerBox.minX - BOOST_TUNNEL_BODY_PADDING,
			playerBox.minY - BOOST_TUNNEL_FLOOR_PADDING,
			playerBox.minZ - BOOST_TUNNEL_BODY_PADDING,
			playerBox.maxX + BOOST_TUNNEL_BODY_PADDING,
			playerBox.maxY + BOOST_TUNNEL_BODY_PADDING,
			playerBox.maxZ + BOOST_TUNNEL_BODY_PADDING
		);
		int samples = (int)Math.ceil(BOOST_TUNNEL_LENGTH_BLOCKS / BOOST_TUNNEL_SAMPLE_STEP);
		for (int sample = 0; sample <= samples; sample++) {
			double distance = sample * BOOST_TUNNEL_SAMPLE_STEP;
			collectBoxBlocks(positions, body.move(look.scale(distance)));
		}
	}

	private static void collectBoxBlocks(Set<BlockPos> positions, AABB box) {
		int minX = (int)Math.floor(box.minX);
		int minY = (int)Math.floor(box.minY);
		int minZ = (int)Math.floor(box.minZ);
		int maxX = (int)Math.floor(box.maxX);
		int maxY = (int)Math.floor(box.maxY);
		int maxZ = (int)Math.floor(box.maxZ);

		BlockPos.betweenClosedStream(minX, minY, minZ, maxX, maxY, maxZ)
			.forEach(positions::add);
	}

	private static void collectAxisAlignedTunnel(Set<BlockPos> positions, BlockPos anchor, Vec3 look) {
		Axis axis = Axis.fromLook(look);
		int stepX = step(look.x);
		int stepY = step(look.y);
		int stepZ = step(look.z);

		for (int length = 0; length <= BOOST_TUNNEL_LENGTH_BLOCKS; length++) {
			BlockPos center = anchor.offset(stepX * length, stepY * length, stepZ * length);
			for (int first = -BOOST_TUNNEL_HALF_WIDTH; first <= BOOST_TUNNEL_HALF_WIDTH; first++) {
				for (int second = -BOOST_TUNNEL_HALF_WIDTH; second <= BOOST_TUNNEL_HALF_WIDTH; second++) {
					positions.add(axis.offset(center, first, second));
				}
			}
		}
	}

	private static int step(double value) {
		if (Math.abs(value) < 0.2D) {
			return 0;
		}

		return value > 0.0D ? 1 : -1;
	}

	private static boolean isBreakable(BlockState state, ServerLevel level, BlockPos pos) {
		return !state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F;
	}

	private static boolean isImpactBreaking(ServerPlayer player) {
		return isSprintHeld(player);
	}

	private static boolean isSprintHeld(ServerPlayer player) {
		return SPRINTING_PLAYERS.contains(player.getUUID()) || player.isSprinting();
	}

	private static float getBossAttackDamage(ServerPlayer player) {
		return isSprintHeld(player) ? BOSS_TUNNEL_DAMAGE : BOSS_DAMAGE;
	}

	private static boolean wantsWallDestructionEnabled(ServerPlayer player) {
		return !WALL_DESTRUCTION_DISABLED_PLAYERS.contains(player.getUUID());
	}

	private static void sendWallDestructionState(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, ViltrumiteWallDestructionPayload.TYPE)) {
			ServerPlayNetworking.send(player, new ViltrumiteWallDestructionPayload(wantsWallDestructionEnabled(player)));
		}
	}

	private static void logServerBoost(ServerPlayer player, Vec3 requestedVelocity, TunnelBreakStats tunnelStats) {
		UUID uuid = player.getUUID();
		Vec3 position = player.position();
		Vec3 lastPosition = LAST_BOOST_POSITIONS.put(uuid, position);
		double moved = lastPosition == null ? Double.MAX_VALUE : position.distanceTo(lastPosition);
		int stuckTicks;
		if (moved < STUCK_DISTANCE_EPSILON) {
			stuckTicks = STUCK_TICKS.merge(uuid, 1, Integer::sum);
		} else {
			stuckTicks = 0;
			STUCK_TICKS.put(uuid, 0);
		}

		int boostTicks = BOOST_TICKS.getOrDefault(uuid, 0);
		if (boostTicks == 1 || boostTicks % DEBUG_LOG_INTERVAL_TICKS == 0 || stuckTicks >= 3 || (tunnelStats.candidates() > 0 && tunnelStats.destroyed() == 0)) {
			SaddlefreeHorses.LOGGER.info(
				"[viltrumite-debug][server] player={} tick={} stuckTicks={} pos={} moved={} requested={} delta={} look={} hCollision={} vCollision={} noPhysics={} flying={} fallFlying={} tunnel={}",
				player.getScoreboardName(),
				boostTicks,
				stuckTicks,
				formatVec(position),
				formatDouble(moved == Double.MAX_VALUE ? 0.0D : moved),
				formatVec(requestedVelocity),
				formatVec(player.getDeltaMovement()),
				formatVec(player.getLookAngle()),
				player.horizontalCollision,
				player.verticalCollision,
				player.noPhysics,
				player.getAbilities().flying,
				player.isFallFlying(),
				tunnelStats
			);
		}
	}

	private static String formatVec(Vec3 value) {
		return "(" + formatDouble(value.x) + "," + formatDouble(value.y) + "," + formatDouble(value.z) + ")";
	}

	private static String formatDouble(double value) {
		return String.format(java.util.Locale.ROOT, "%.3f", value);
	}

	private static LivingEntity getLivingAttackTarget(Entity target) {
		if (target instanceof EnderDragonPart part) {
			return part.parentMob;
		}

		if (target instanceof LivingEntity livingTarget) {
			return livingTarget;
		}

		return null;
	}

	private static boolean isBossTarget(LivingEntity target) {
		return isBossEntity(target);
	}

	private static boolean isBossEntity(Entity entity) {
		if (entity instanceof EnderDragonPart part) {
			return isBossEntity(part.parentMob);
		}

		return entity instanceof EnderDragon
			|| entity instanceof WitherBoss
			|| entity instanceof Warden
			|| entity instanceof IronColossusAberrationEntity
			|| entity instanceof PrimevalTyrantEntity;
	}

	private static void cleanupBossBars(ServerLevel level) {
		long gameTime = level.getGameTime();
		BOSS_EVENTS.entrySet().removeIf(entry -> {
			long lastSeenTick = BOSS_BAR_LAST_SEEN_TICKS.getOrDefault(entry.getKey(), Long.MIN_VALUE);
			if (gameTime - lastSeenTick <= BOSS_BAR_REMOVE_AFTER_TICKS) {
				return false;
			}

			entry.getValue().removeAllPlayers();
			BOSS_BAR_LAST_SEEN_TICKS.remove(entry.getKey());
			BOSS_BAR_LAST_LOG_TICKS.remove(entry.getKey());
			SaddlefreeHorses.LOGGER.info("[viltrumite-bossbar] removed stale boss bar uuid={} level={} gameTime={}", entry.getKey(), level.dimension().location(), gameTime);
			return true;
		});
	}

	private static boolean isCustomBossBarTarget(LivingEntity entity) {
		return isBossTarget(entity)
			&& !entity.isRemoved()
			&& !entity.isDeadOrDying();
	}

	private static void updateBossBar(ServerLevel level, LivingEntity boss) {
		ServerBossEvent event = BOSS_EVENTS.get(boss.getUUID());
		if (event == null) {
			event = createBossBar(boss);
			BOSS_EVENTS.put(boss.getUUID(), event);
			SaddlefreeHorses.LOGGER.info(
				"[viltrumite-bossbar] created boss={} type={} uuid={} level={} pos={} health={}/{}",
				boss.getDisplayName().getString(),
				boss.getType().toShortString(),
				boss.getUUID(),
				level.dimension().location(),
				boss.blockPosition().toShortString(),
				formatDouble(boss.getHealth()),
				formatDouble(boss.getMaxHealth())
			);
		}

		event.setVisible(true);
		event.setName(boss.getDisplayName());
		float progress = Math.max(0.0F, Math.min(1.0F, boss.getHealth() / boss.getMaxHealth()));
		event.setProgress(progress);
		event.setColor(progress <= BOSS_TUNNEL_KILL_HEALTH_FRACTION ? BossEvent.BossBarColor.RED : getBossBarColor(boss));
		event.setOverlay(progress <= BOSS_TUNNEL_KILL_HEALTH_FRACTION ? BossEvent.BossBarOverlay.NOTCHED_10 : BossEvent.BossBarOverlay.PROGRESS);

		Set<UUID> visiblePlayers = new HashSet<>();
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(boss) > BOSS_BAR_VISIBLE_RANGE_SQUARED) {
				continue;
			}

			visiblePlayers.add(player.getUUID());
			event.addPlayer(player);
		}

		for (ServerPlayer player : new ArrayList<>(event.getPlayers())) {
			if (!visiblePlayers.contains(player.getUUID())) {
				event.removePlayer(player);
			}
		}

		logBossBarStatus(level, boss, event, progress, visiblePlayers.size());
	}

	private static ServerBossEvent createBossBar(LivingEntity boss) {
		ServerBossEvent event = new ServerBossEvent(boss.getDisplayName(), getBossBarColor(boss), BossEvent.BossBarOverlay.PROGRESS);
		event.setVisible(true);
		return event;
	}

	private static BossEvent.BossBarColor getBossBarColor(LivingEntity boss) {
		if (boss instanceof Warden) {
			return BossEvent.BossBarColor.BLUE;
		}
		if (boss instanceof WitherBoss) {
			return BossEvent.BossBarColor.WHITE;
		}
		if (boss instanceof IronColossusAberrationEntity) {
			return BossEvent.BossBarColor.YELLOW;
		}
		if (boss instanceof PrimevalTyrantEntity) {
			return BossEvent.BossBarColor.GREEN;
		}
		return BossEvent.BossBarColor.PURPLE;
	}

	private static void logBossBarStatus(ServerLevel level, LivingEntity boss, ServerBossEvent event, float progress, int visiblePlayerCount) {
		long gameTime = level.getGameTime();
		long lastLogTick = BOSS_BAR_LAST_LOG_TICKS.getOrDefault(boss.getUUID(), Long.MIN_VALUE);
		if (gameTime - lastLogTick < BOSS_BAR_DEBUG_INTERVAL_TICKS) {
			return;
		}

		BOSS_BAR_LAST_LOG_TICKS.put(boss.getUUID(), gameTime);
		SaddlefreeHorses.LOGGER.info(
			"[viltrumite-bossbar] tick boss={} type={} uuid={} level={} pos={} health={}/{} progress={} ready={} visiblePlayers={} eventPlayers={}",
			boss.getDisplayName().getString(),
			boss.getType().toShortString(),
			boss.getUUID(),
			level.dimension().location(),
			boss.blockPosition().toShortString(),
			formatDouble(boss.getHealth()),
			formatDouble(boss.getMaxHealth()),
			formatDouble(progress),
			progress <= BOSS_TUNNEL_KILL_HEALTH_FRACTION,
			visiblePlayerCount,
			event.getPlayers().size()
		);
	}

	private record BoostRay(Vec3 origin, Vec3 look, BlockPos target) {
	}

	private record TunnelBreakStats(
		int candidates,
		int breakable,
		int destroyed,
		BlockPos min,
		BlockPos max,
		BlockPos anchor,
		BlockPos target
	) {
		private static TunnelBreakStats from(Set<BlockPos> positions, int breakable, int destroyed, BlockPos anchor, BlockPos target) {
			BlockPos min = null;
			BlockPos max = null;
			for (BlockPos pos : positions) {
				if (min == null) {
					min = pos.immutable();
					max = pos.immutable();
					continue;
				}

				min = new BlockPos(
					Math.min(min.getX(), pos.getX()),
					Math.min(min.getY(), pos.getY()),
					Math.min(min.getZ(), pos.getZ())
				);
				max = new BlockPos(
					Math.max(max.getX(), pos.getX()),
					Math.max(max.getY(), pos.getY()),
					Math.max(max.getZ(), pos.getZ())
				);
			}

			return new TunnelBreakStats(
				positions.size(),
				breakable,
				destroyed,
				min,
				max,
				anchor,
				target
			);
		}

		private static TunnelBreakStats empty() {
			return new TunnelBreakStats(0, 0, 0, null, null, null, null);
		}

		@Override
		public String toString() {
			return "{candidates=" + candidates
				+ ",breakable=" + breakable
				+ ",destroyed=" + destroyed
				+ ",min=" + formatBlockPos(min)
				+ ",max=" + formatBlockPos(max)
				+ ",anchor=" + formatBlockPos(anchor)
				+ ",target=" + formatBlockPos(target)
				+ "}";
		}

		private static String formatBlockPos(BlockPos pos) {
			return pos == null ? "none" : pos.toShortString();
		}
	}

	private enum Axis {
		X {
			@Override
			BlockPos offset(BlockPos center, int first, int second) {
				return center.offset(0, first, second);
			}
		},
		Y {
			@Override
			BlockPos offset(BlockPos center, int first, int second) {
				return center.offset(first, 0, second);
			}
		},
		Z {
			@Override
			BlockPos offset(BlockPos center, int first, int second) {
				return center.offset(first, second, 0);
			}
		};

		abstract BlockPos offset(BlockPos center, int first, int second);

		private static Axis fromLook(Vec3 look) {
			double x = Math.abs(look.x);
			double y = Math.abs(look.y);
			double z = Math.abs(look.z);
			if (x >= y && x >= z) {
				return X;
			}
			if (y >= x && y >= z) {
				return Y;
			}
			return Z;
		}
	}
}
