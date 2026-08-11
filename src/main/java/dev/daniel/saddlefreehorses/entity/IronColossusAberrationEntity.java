package dev.daniel.saddlefreehorses.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class IronColossusAberrationEntity extends Monster {
	private static final byte ATTACK_EVENT = 4;
	private static final int ATTACK_ANIMATION_TICKS = 10;
	private static final int STOMP_COOLDOWN_TICKS = 60;
	private static final double MELEE_REACH = 11.0D;
	private static final double STOMP_RADIUS = 14.0D;
	private static final float STOMP_DAMAGE = 18.0F;
	private static final double STOMP_KNOCKBACK = 2.6D;
	private int attackAnimationTick;
	private int stompCooldown;

	public IronColossusAberrationEntity(EntityType<? extends Monster> entityType, Level level) {
		super(entityType, level);
		this.xpReward = 250;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 1200.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.18D)
			.add(Attributes.FOLLOW_RANGE, 96.0D)
			.add(Attributes.ATTACK_DAMAGE, 45.0D)
			.add(Attributes.ATTACK_KNOCKBACK, 6.0D)
			.add(Attributes.ARMOR, 24.0D)
			.add(Attributes.ARMOR_TOUGHNESS, 16.0D)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
			.add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0D)
			.add(Attributes.STEP_HEIGHT, 4.0D);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new ColossusStompGoal(this));
		this.goalSelector.addGoal(2, new ColossusMeleeAttackGoal(this));
		this.goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8D));
		this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 32.0F));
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
			knockTargetSkyward(target);
			level.playSound(null, this.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 6.0F, 0.45F);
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
	protected void playStepSound(BlockPos pos, BlockState state) {
		this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.8F, 0.45F);
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource damageSource) {
		return SoundEvents.IRON_GOLEM_HURT;
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getDeathSound() {
		return SoundEvents.IRON_GOLEM_DEATH;
	}

	public int getAttackAnimationTick() {
		return this.attackAnimationTick;
	}

	public Crackiness.Level getCrackiness() {
		return Crackiness.GOLEM.byFraction(this.getHealth() / this.getMaxHealth());
	}

	private boolean canStomp() {
		return this.stompCooldown <= 0 && this.getTarget() != null && this.distanceToSqr(this.getTarget()) <= STOMP_RADIUS * STOMP_RADIUS;
	}

	private void stomp(ServerLevel level) {
		this.stompCooldown = STOMP_COOLDOWN_TICKS;
		level.broadcastEntityEvent(this, ATTACK_EVENT);
		level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 5.0F, 0.55F);
		level.sendParticles(
			ParticleTypes.EXPLOSION,
			this.getX(),
			this.getY() + 1.0D,
			this.getZ(),
			12,
			STOMP_RADIUS * 0.35D,
			1.0D,
			STOMP_RADIUS * 0.35D,
			0.0D
		);

		AABB area = this.getBoundingBox().inflate(STOMP_RADIUS, 3.0D, STOMP_RADIUS);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity != this && !entity.isAlliedTo(this))) {
			double distance = Math.max(1.0D, target.distanceTo(this));
			double strength = Math.max(0.15D, 1.0D - distance / STOMP_RADIUS);
			target.hurtServer(level, this.damageSources().mobAttack(this), STOMP_DAMAGE * (float)strength);
			Vec3 away = target.position().subtract(this.position()).normalize();
			target.push(away.x * STOMP_KNOCKBACK * strength, 0.65D + strength * 0.55D, away.z * STOMP_KNOCKBACK * strength);
		}
	}

	private static void knockTargetSkyward(Entity target) {
		Vec3 velocity = target.getDeltaMovement();
		target.setDeltaMovement(velocity.x, Math.max(velocity.y, 1.2D), velocity.z);
	}

	private static final class ColossusMeleeAttackGoal extends MeleeAttackGoal {
		private final IronColossusAberrationEntity colossus;

		private ColossusMeleeAttackGoal(IronColossusAberrationEntity colossus) {
			super(colossus, 1.0D, true);
			this.colossus = colossus;
		}

		@Override
		protected boolean canPerformAttack(LivingEntity target) {
			return this.colossus.distanceToSqr(target) <= MELEE_REACH * MELEE_REACH;
		}

		@Override
		protected int getAttackInterval() {
			return 30;
		}
	}

	private static final class ColossusStompGoal extends Goal {
		private final IronColossusAberrationEntity colossus;

		private ColossusStompGoal(IronColossusAberrationEntity colossus) {
			this.colossus = colossus;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return this.colossus.canStomp();
		}

		@Override
		public void start() {
			if (this.colossus.level() instanceof ServerLevel level) {
				this.colossus.stomp(level);
			}
		}
	}
}
