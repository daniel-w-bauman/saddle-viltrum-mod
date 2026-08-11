package dev.daniel.saddlefreehorses.client;

import dev.daniel.saddlefreehorses.ModEntities;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Bipedal theropod. The model is authored around the usual y=24 ground line and
 * stands roughly 62 units tall at the brow, which the renderer scales up to the
 * entity's hitbox height.
 *
 * <p>Every texOffs below is produced by {@code tools/generate_primeval_tyrant_texture.py},
 * which packs the cube nets into the 256x256 sheet. The {@code // cube_name}
 * comments are what that script's {@code --check} mode matches on, so keep them
 * attached to their addBox call when editing.
 */
public class PrimevalTyrantModel extends EntityModel<PrimevalTyrantRenderState> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ModEntities.id("primeval_tyrant"), "main");

	private static final int TEXTURE_SIZE = 256;

	// Resting pose. setupAnim assigns absolute rotations, so it needs these too.
	// NECK_X_ROT + HEAD_X_ROT is the head's resting pitch: a shade nose-down.
	private static final float BODY_PIVOT_Y = -8.0F;
	private static final float NECK_X_ROT = 0.72F;
	private static final float HEAD_X_ROT = -0.62F;
	private static final float ARM_X_ROT = -0.45F;
	private static final float ARM_Z_ROT = 0.15F;
	private static final float TAIL_X_ROT = 0.05F;
	private static final float TAIL_MID_X_ROT = -0.10F;
	private static final float TAIL_TIP_X_ROT = -0.12F;

	private static final float ATTACK_ANIMATION_TICKS = 12.0F;

	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart tail;
	private final ModelPart tailMid;
	private final ModelPart tailTip;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftThigh;
	private final ModelPart rightThigh;
	private final ModelPart leftShin;
	private final ModelPart rightShin;
	private final ModelPart leftFoot;
	private final ModelPart rightFoot;

	public PrimevalTyrantModel(ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.neck = this.body.getChild("neck");
		this.head = this.neck.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.tail = this.body.getChild("tail");
		this.tailMid = this.tail.getChild("tail_mid");
		this.tailTip = this.tailMid.getChild("tail_tip");
		this.leftArm = this.body.getChild("left_arm");
		this.rightArm = this.body.getChild("right_arm");

		ModelPart leftLeg = root.getChild("left_leg");
		ModelPart rightLeg = root.getChild("right_leg");
		this.leftThigh = leftLeg;
		this.rightThigh = rightLeg;
		this.leftShin = leftLeg.getChild("shin");
		this.rightShin = rightLeg.getChild("shin");
		this.leftFoot = this.leftShin.getChild("foot");
		this.rightFoot = this.rightShin.getChild("foot");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition body = root.addOrReplaceChild(
			"body",
			CubeListBuilder.create()
				.texOffs(0, 0) // ribcage
				.addBox(-10.0F, -13.0F, -24.0F, 20.0F, 21.0F, 32.0F)
				.texOffs(72, 53) // pelvis
				.addBox(-8.0F, -13.0F, 8.0F, 16.0F, 19.0F, 16.0F)
				.texOffs(104, 0) // ridge
				.addBox(-2.0F, -19.0F, -20.0F, 4.0F, 7.0F, 42.0F),
			PartPose.offset(0.0F, BODY_PIVOT_Y, 2.0F)
		);

		PartDefinition neck = body.addOrReplaceChild(
			"neck",
			CubeListBuilder.create()
				.texOffs(196, 53) // neck
				.addBox(-6.0F, -12.0F, -6.5F, 12.0F, 13.0F, 13.0F),
			PartPose.offsetAndRotation(0.0F, -13.0F, -22.0F, NECK_X_ROT, 0.0F, 0.0F)
		);

		PartDefinition head = neck.addOrReplaceChild(
			"head",
			CubeListBuilder.create()
				.texOffs(50, 92) // skull
				.addBox(-5.5F, -8.0F, -10.0F, 11.0F, 11.0F, 12.0F)
				.texOffs(38, 118) // snout
				.addBox(-4.0F, -5.0F, -20.0F, 8.0F, 8.0F, 10.0F)
				.texOffs(202, 118) // brow
				.addBox(-6.5F, -10.0F, -12.0F, 2.0F, 3.0F, 7.0F)
				.texOffs(202, 118) // brow
				.addBox(4.5F, -10.0F, -12.0F, 2.0F, 3.0F, 7.0F)
				.texOffs(168, 118) // upper_teeth
				.addBox(-4.0F, 3.0F, -19.0F, 8.0F, 2.0F, 9.0F),
			PartPose.offsetAndRotation(0.0F, -11.0F, 0.0F, HEAD_X_ROT, 0.0F, 0.0F)
		);

		// Closed, the lower tooth row tucks inside the upper one and is hidden;
		// it only shows once the jaw swings open.
		head.addOrReplaceChild(
			"jaw",
			CubeListBuilder.create()
				.texOffs(74, 118) // jaw
				.addBox(-4.5F, 2.0F, -11.0F, 9.0F, 5.0F, 12.0F)
				.texOffs(134, 118) // lower_teeth
				.addBox(-3.5F, 0.0F, -9.0F, 7.0F, 2.0F, 10.0F),
			PartPose.offset(0.0F, 3.0F, -9.0F)
		);

		PartDefinition tail = body.addOrReplaceChild(
			"tail",
			CubeListBuilder.create()
				.texOffs(0, 53) // tail
				.addBox(-7.0F, -9.0F, 0.0F, 14.0F, 17.0F, 22.0F)
				.texOffs(96, 92) // tail_ridge
				.addBox(-1.5F, -12.0F, 1.0F, 3.0F, 4.0F, 18.0F),
			PartPose.offsetAndRotation(0.0F, -2.0F, 22.0F, TAIL_X_ROT, 0.0F, 0.0F)
		);

		PartDefinition tailMid = tail.addOrReplaceChild(
			"tail_mid",
			CubeListBuilder.create()
				.texOffs(136, 53) // tail_mid
				.addBox(-5.0F, -6.0F, 0.0F, 10.0F, 12.0F, 20.0F)
				.texOffs(0, 118) // tail_mid_ridge
				.addBox(-1.5F, -8.0F, 1.0F, 3.0F, 3.0F, 16.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 21.0F, TAIL_MID_X_ROT, 0.0F, 0.0F)
		);

		tailMid.addOrReplaceChild(
			"tail_tip",
			CubeListBuilder.create()
				.texOffs(0, 92) // tail_tip
				.addBox(-3.5F, -4.0F, 0.0F, 7.0F, 8.0F, 18.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 19.0F, TAIL_TIP_X_ROT, 0.0F, 0.0F)
		);

		addArm(body, "left_arm", 10.0F, -ARM_Z_ROT);
		addArm(body, "right_arm", -10.0F, ARM_Z_ROT);
		addLeg(root, "left_leg", 9.0F);
		addLeg(root, "right_leg", -9.0F);

		return LayerDefinition.create(mesh, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	private static void addArm(PartDefinition body, String name, float x, float zRot) {
		body.addOrReplaceChild(
			name,
			CubeListBuilder.create()
				.texOffs(116, 118) // arm
				.addBox(-2.0F, -1.0F, -2.5F, 4.0F, 11.0F, 5.0F)
				.texOffs(220, 118) // hand
				.addBox(-2.0F, 10.0F, -5.0F, 4.0F, 3.0F, 5.0F),
			PartPose.offsetAndRotation(x, -4.0F, -21.0F, ARM_X_ROT, 0.0F, zRot)
		);
	}

	// Digitigrade: the thigh is buried in the hip, the shin angles back, and the
	// foot lies flat with its bottom face exactly on the y=24 ground line.
	private static void addLeg(PartDefinition root, String name, float x) {
		PartDefinition thigh = root.addOrReplaceChild(
			name,
			CubeListBuilder.create()
				.texOffs(196, 0) // thigh
				.addBox(-6.0F, -2.0F, -8.0F, 12.0F, 22.0F, 17.0F),
			PartPose.offset(x, BODY_PIVOT_Y, 10.0F)
		);

		PartDefinition shin = thigh.addOrReplaceChild(
			"shin",
			CubeListBuilder.create()
				.texOffs(138, 92) // shin
				.addBox(-4.0F, 0.0F, -6.0F, 8.0F, 9.0F, 12.0F),
			PartPose.offset(0.0F, 20.0F, -4.0F)
		);

		shin.addOrReplaceChild(
			"foot",
			CubeListBuilder.create()
				.texOffs(178, 92) // foot
				.addBox(-5.0F, 0.0F, -12.0F, 10.0F, 3.0F, 16.0F)
				.texOffs(0, 137) // toe
				.addBox(-5.0F, 1.0F, -16.0F, 10.0F, 2.0F, 4.0F),
			PartPose.offset(0.0F, 9.0F, -2.0F)
		);
	}

	@Override
	public void setupAnim(PrimevalTyrantRenderState renderState) {
		float walk = renderState.walkAnimationPos;
		float speed = Math.min(renderState.walkAnimationSpeed, 1.0F);
		float headYaw = renderState.yRot * Mth.DEG_TO_RAD;
		float headPitch = renderState.xRot * Mth.DEG_TO_RAD;
		float idle = renderState.ageInTicks;

		// Ticks count down from ATTACK_ANIMATION_TICKS, so this opens then closes.
		float bite = Mth.sin(Mth.clamp(renderState.attackTicksRemaining / ATTACK_ANIMATION_TICKS, 0.0F, 1.0F) * Mth.PI);

		float stride = walk * 0.5F;
		float leftSwing = Mth.cos(stride) * speed;
		float rightSwing = Mth.cos(stride + Mth.PI) * speed;

		// Thigh drives the stride; the knee folds only while that leg is travelling
		// forward, which is what sells a digitigrade walk.
		this.leftThigh.xRot = leftSwing * 0.55F;
		this.rightThigh.xRot = rightSwing * 0.55F;
		this.leftShin.xRot = -Math.min(0.0F, leftSwing) * 0.75F;
		this.rightShin.xRot = -Math.min(0.0F, rightSwing) * 0.75F;
		this.leftFoot.xRot = -this.leftThigh.xRot - this.leftShin.xRot * 0.6F;
		this.rightFoot.xRot = -this.rightThigh.xRot - this.rightShin.xRot * 0.6F;

		// Hips rise and fall twice per stride.
		this.body.y = BODY_PIVOT_Y - Mth.cos(stride * 2.0F) * 1.2F * speed;
		this.body.xRot = Mth.cos(stride * 2.0F) * 0.03F * speed;

		this.neck.xRot = NECK_X_ROT + headPitch * 0.15F + bite * 0.18F;
		this.neck.yRot = headYaw * 0.35F;
		this.head.xRot = HEAD_X_ROT + headPitch * 0.45F + bite * 0.22F;
		this.head.yRot = headYaw * 0.5F;
		this.jaw.xRot = bite * 0.95F;

		this.leftArm.xRot = ARM_X_ROT + leftSwing * 0.12F;
		this.rightArm.xRot = ARM_X_ROT + rightSwing * 0.12F;
		this.leftArm.zRot = -ARM_Z_ROT;
		this.rightArm.zRot = ARM_Z_ROT;

		// The tail counterbalances the stride and keeps drifting while idle.
		this.tail.xRot = TAIL_X_ROT + Mth.cos(idle * 0.04F) * 0.03F;
		this.tail.yRot = Mth.cos(idle * 0.05F) * 0.08F - Mth.cos(stride) * 0.14F * speed;
		this.tailMid.xRot = TAIL_MID_X_ROT + Mth.cos(idle * 0.045F + 1.0F) * 0.04F;
		this.tailMid.yRot = Mth.cos(idle * 0.055F + 0.8F) * 0.10F - Mth.cos(stride - 0.6F) * 0.12F * speed;
		this.tailTip.xRot = TAIL_TIP_X_ROT + Mth.cos(idle * 0.05F + 2.0F) * 0.05F;
		this.tailTip.yRot = Mth.cos(idle * 0.06F + 1.6F) * 0.12F - Mth.cos(stride - 1.2F) * 0.12F * speed;
	}
}
