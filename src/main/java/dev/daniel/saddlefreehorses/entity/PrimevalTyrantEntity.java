package dev.daniel.saddlefreehorses.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The tyrant is far too wide for vanilla pathfinding to be useful: WalkNodeEvaluator
 * scans a (width + 1)-cube volume per candidate node, so almost every node comes back
 * BLOCKED and {@code moveTo} fails. MeleeAttackGoal repaths anyway every few ticks, and
 * MoveControl swings the yaw up to 90 degrees per tick towards whatever waypoint it does
 * get, which is what made the old build pivot on the spot instead of walking.
 *
 * <p>So this boss steers directly instead: the goals below feed MoveControl a position
 * every tick, {@link TyrantMoveControl} caps how fast it may turn and refuses to walk
 * until it is roughly facing the way it wants to go, and the chase goal stops moving
 * entirely once it is close enough to bite.
 */
public class PrimevalTyrantEntity extends Monster {
	private static final byte ATTACK_EVENT = 4;
	private static final int ATTACK_ANIMATION_TICKS = 12;
	private static final int ATTACK_INTERVAL_TICKS = 28;
	private static final int STOMP_COOLDOWN_TICKS = 55;
	private static final double MELEE_REACH = 10.0D;
	/** Stop closing in here; roughly where the snout reaches the target. */
	private static final double APPROACH_DISTANCE = 8.0D;
	private static final double STOMP_RADIUS = 15.0D;
	private static final float STOMP_DAMAGE = 20.0F;
	private static final double STOMP_KNOCKBACK = 2.9D;
	private int attackAnimationTick;
	private int stompCooldown;

	public PrimevalTyrantEntity(EntityType<? extends Monster> entityType, Level level) {
		super(entityType, level);
		this.xpReward = 275;
		this.moveControl = new TyrantMoveControl(this);
		this.lookControl = new TyrantLookControl(this);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 1350.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.2D)
			.add(Attributes.FOLLOW_RANGE, 104.0D)
			.add(Attributes.ATTACK_DAMAGE, 48.0D)
			.add(Attributes.ATTACK_KNOCKBACK, 6.5D)
			.add(Attributes.ARMOR, 22.0D)
			.add(Attributes.ARMOR_TOUGHNESS, 14.0D)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
			.add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0D)
			.add(Attributes.STEP_HEIGHT, 4.0D);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new TyrantStompGoal(this));
		this.goalSelector.addGoal(2, new TyrantChaseGoal(this));
		this.goalSelector.addGoal(7, new TyrantWanderGoal(this));
		this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 36.0F));
		this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.attackAnimationTick > 0) {
			this.attackAnimationTick--;
		}
		if (this.stompCooldown > 0) {
			this.stompCooldown--;
		}
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		this.attackAnimationTick = ATTACK_ANIMATION_TICKS;
		level.broadcastEntityEvent(this, ATTACK_EVENT);
		boolean hurt = super.doHurtTarget(level, target);
		if (hurt) {
			launchTarget(target);
			level.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 6.0F, 0.55F);
		}
		return hurt;
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (id == ATTACK_EVENT) {
			this.attackAnimationTick = ATTACK_ANIMATION_TICKS;
			return;
		}
		super.handleEntityEvent(id);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.RAVAGER_ROAR;
	}

	@Override
	protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource damageSource) {
		return SoundEvents.RAVAGER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.RAVAGER_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		this.playSound(SoundEvents.RAVAGER_STEP, 2.0F, 0.55F);
	}

	/** A head this heavy should not whip round to track things. */
	@Override
	public int getHeadRotSpeed() {
		return TyrantLookControl.MAX_HEAD_TURN_DEGREES;
	}

	public int getAttackAnimationTick() {
		return this.attackAnimationTick;
	}

	private boolean canStomp() {
		return this.stompCooldown <= 0 && this.getTarget() != null && this.distanceToSqr(this.getTarget()) <= STOMP_RADIUS * STOMP_RADIUS;
	}

	private void stomp(ServerLevel level) {
		this.stompCooldown = STOMP_COOLDOWN_TICKS;
		this.attackAnimationTick = ATTACK_ANIMATION_TICKS;
		level.broadcastEntityEvent(this, ATTACK_EVENT);
		level.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 5.5F, 0.5F);
		level.sendParticles(
			ParticleTypes.EXPLOSION,
			this.getX(),
			this.getY() + 1.0D,
			this.getZ(),
			14,
			STOMP_RADIUS * 0.38D,
			1.0D,
			STOMP_RADIUS * 0.38D,
			0.0D
		);

		AABB area = this.getBoundingBox().inflate(STOMP_RADIUS, 3.0D, STOMP_RADIUS);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity != this && !entity.isAlliedTo(this))) {
			double distance = Math.max(1.0D, target.distanceTo(this));
			double strength = Math.max(0.15D, 1.0D - distance / STOMP_RADIUS);
			target.hurtServer(level, this.damageSources().mobAttack(this), STOMP_DAMAGE * (float)strength);
			Vec3 away = target.position().subtract(this.position()).normalize();
			target.push(away.x * STOMP_KNOCKBACK * strength, 0.7D + strength * 0.6D, away.z * STOMP_KNOCKBACK * strength);
		}
	}

	private static void launchTarget(Entity target) {
		Vec3 velocity = target.getDeltaMovement();
		target.setDeltaMovement(velocity.x, Math.max(velocity.y, 1.35D), velocity.z);
	}

	/**
	 * Steers straight at the wanted position with a hard cap on how far the body may
	 * swing per tick, and only walks once it is roughly pointed the right way. Both
	 * halves matter: an uncapped turn looks like a spin, and walking mid-turn makes
	 * the mob orbit whatever it is chasing.
	 */
	private static final class TyrantMoveControl extends MoveControl {
		private static final float MAX_TURN_DEGREES = 6.0F;
		private static final float WALK_YAW_TOLERANCE = 70.0F;
		private static final double ARRIVAL_DISTANCE_SQR = 0.5D;

		private final PrimevalTyrantEntity tyrant;

		private TyrantMoveControl(PrimevalTyrantEntity tyrant) {
			super(tyrant);
			this.tyrant = tyrant;
		}

		@Override
		public void tick() {
			if (this.operation != MoveControl.Operation.MOVE_TO) {
				super.tick();
				return;
			}
			this.operation = MoveControl.Operation.WAIT;

			double dx = this.wantedX - this.tyrant.getX();
			double dz = this.wantedZ - this.tyrant.getZ();
			if (dx * dx + dz * dz < ARRIVAL_DISTANCE_SQR) {
				this.tyrant.setZza(0.0F);
				return;
			}

			float wantedYaw = (float)(Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
			this.tyrant.setYRot(Mth.approachDegrees(this.tyrant.getYRot(), wantedYaw, MAX_TURN_DEGREES));
			this.tyrant.yBodyRot = this.tyrant.getYRot();
			this.tyrant.setSpeed((float)(this.speedModifier * this.tyrant.getAttributeValue(Attributes.MOVEMENT_SPEED)));

			boolean aligned = Mth.degreesDifferenceAbs(this.tyrant.getYRot(), wantedYaw) < WALK_YAW_TOLERANCE;
			this.tyrant.setZza(aligned ? 1.0F : 0.0F);

			// Nothing is pathing for it, so it has to clear obstacles itself. Its step
			// height covers most terrain; this handles the rest.
			if (aligned && this.tyrant.horizontalCollision && this.tyrant.onGround()) {
				this.tyrant.getJumpControl().jump();
			}
		}
	}

	/** Clamps the head-turn rate that goals ask for, however fast they ask. */
	private static final class TyrantLookControl extends LookControl {
		private static final int MAX_HEAD_TURN_DEGREES = 8;

		private TyrantLookControl(PrimevalTyrantEntity tyrant) {
			super(tyrant);
		}

		@Override
		public void setLookAt(double x, double y, double z, float yMaxRotSpeed, float xMaxRotAngle) {
			super.setLookAt(x, y, z, Math.min(yMaxRotSpeed, MAX_HEAD_TURN_DEGREES), Math.min(xMaxRotAngle, MAX_HEAD_TURN_DEGREES));
		}
	}

	/**
	 * Walks the tyrant into biting range and then holds position. Deliberately does not
	 * touch the navigator; the old MeleeAttackGoal's repath-every-few-ticks loop is
	 * exactly what this replaces.
	 */
	private static final class TyrantChaseGoal extends Goal {
		private final PrimevalTyrantEntity tyrant;
		private int ticksUntilNextAttack;

		private TyrantChaseGoal(PrimevalTyrantEntity tyrant) {
			this.tyrant = tyrant;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			LivingEntity target = this.tyrant.getTarget();
			return target != null && target.isAlive();
		}

		@Override
		public boolean canContinueToUse() {
			return this.canUse();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.tyrant.getNavigation().stop();
		}

		@Override
		public void stop() {
			this.tyrant.setZza(0.0F);
		}

		@Override
		public void tick() {
			LivingEntity target = this.tyrant.getTarget();
			if (target == null) {
				return;
			}

			this.tyrant.getLookControl().setLookAt(target, 30.0F, 30.0F);

			double distanceSqr = this.tyrant.distanceToSqr(target);
			if (distanceSqr > APPROACH_DISTANCE * APPROACH_DISTANCE) {
				this.tyrant.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0D);
			} else {
				this.tyrant.getMoveControl().setWait();
				this.tyrant.setZza(0.0F);
			}

			if (this.ticksUntilNextAttack > 0) {
				this.ticksUntilNextAttack--;
			} else if (distanceSqr <= MELEE_REACH * MELEE_REACH && this.tyrant.getSensing().hasLineOfSight(target)) {
				this.ticksUntilNextAttack = ATTACK_INTERVAL_TICKS;
				if (this.tyrant.level() instanceof ServerLevel level) {
					this.tyrant.doHurtTarget(level, target);
				}
			}
		}
	}

	/** Idle drift. Also steers directly, so an idle tyrant does not pivot in place. */
	private static final class TyrantWanderGoal extends Goal {
		private static final int TRIGGER_CHANCE = 220;
		private static final int MAX_TICKS = 220;
		private static final double MIN_DISTANCE = 8.0D;
		private static final double MAX_EXTRA_DISTANCE = 14.0D;

		private final PrimevalTyrantEntity tyrant;
		private double wantedX;
		private double wantedZ;
		private int ticksRunning;

		private TyrantWanderGoal(PrimevalTyrantEntity tyrant) {
			this.tyrant = tyrant;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (this.tyrant.getTarget() != null || this.tyrant.isVehicle()) {
				return false;
			}
			if (this.tyrant.getRandom().nextInt(TRIGGER_CHANCE) != 0) {
				return false;
			}
			double angle = this.tyrant.getRandom().nextDouble() * Math.PI * 2.0D;
			double distance = MIN_DISTANCE + this.tyrant.getRandom().nextDouble() * MAX_EXTRA_DISTANCE;
			this.wantedX = this.tyrant.getX() + Math.cos(angle) * distance;
			this.wantedZ = this.tyrant.getZ() + Math.sin(angle) * distance;
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			return this.ticksRunning < MAX_TICKS
				&& this.tyrant.getTarget() == null
				&& this.tyrant.distanceToSqr(this.wantedX, this.tyrant.getY(), this.wantedZ) > 4.0D;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.ticksRunning = 0;
		}

		@Override
		public void stop() {
			this.tyrant.setZza(0.0F);
		}

		@Override
		public void tick() {
			this.ticksRunning++;
			this.tyrant.getMoveControl().setWantedPosition(this.wantedX, this.tyrant.getY(), this.wantedZ, 0.85D);
		}
	}

	private static final class TyrantStompGoal extends Goal {
		private final PrimevalTyrantEntity tyrant;

		private TyrantStompGoal(PrimevalTyrantEntity tyrant) {
			this.tyrant = tyrant;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return this.tyrant.canStomp();
		}

		@Override
		public void start() {
			if (this.tyrant.level() instanceof ServerLevel level) {
				this.tyrant.stomp(level);
			}
		}
	}
}
