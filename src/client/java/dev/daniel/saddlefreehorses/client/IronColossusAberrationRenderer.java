package dev.daniel.saddlefreehorses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.daniel.saddlefreehorses.entity.IronColossusAberrationEntity;
import net.minecraft.client.model.IronGolemModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.IronGolemCrackinessLayer;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import net.minecraft.resources.ResourceLocation;

public class IronColossusAberrationRenderer extends MobRenderer<IronColossusAberrationEntity, IronGolemRenderState, IronGolemModel> {
	private static final float SCALE = 6.75F;
	private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/iron_golem/iron_golem.png");

	public IronColossusAberrationRenderer(EntityRendererProvider.Context context) {
		super(context, new IronGolemModel(context.bakeLayer(ModelLayers.IRON_GOLEM)), 4.7F);
		this.addLayer(new IronGolemCrackinessLayer(this));
	}

	@Override
	public ResourceLocation getTextureLocation(IronGolemRenderState renderState) {
		return TEXTURE;
	}

	@Override
	public IronGolemRenderState createRenderState() {
		return new IronGolemRenderState();
	}

	@Override
	public void extractRenderState(IronColossusAberrationEntity entity, IronGolemRenderState renderState, float partialTick) {
		super.extractRenderState(entity, renderState, partialTick);
		renderState.attackTicksRemaining = entity.getAttackAnimationTick() > 0 ? entity.getAttackAnimationTick() - partialTick : 0.0F;
		renderState.offerFlowerTick = 0;
		renderState.crackiness = entity.getCrackiness();
	}

	@Override
	protected void setupRotations(IronGolemRenderState renderState, PoseStack poseStack, float bodyRot, float scale) {
		super.setupRotations(renderState, poseStack, bodyRot, scale);
		if (renderState.walkAnimationSpeed < 0.01D) {
			return;
		}

		float stride = 13.0F;
		float offsetWalk = renderState.walkAnimationPos + 6.0F;
		float wobble = (Math.abs(offsetWalk % stride - 6.5F) - 3.25F) / 3.25F;
		poseStack.mulPose(Axis.ZP.rotationDegrees(6.5F * wobble));
	}

	@Override
	protected void scale(IronGolemRenderState renderState, PoseStack poseStack) {
		poseStack.scale(SCALE, SCALE, SCALE);
	}
}
