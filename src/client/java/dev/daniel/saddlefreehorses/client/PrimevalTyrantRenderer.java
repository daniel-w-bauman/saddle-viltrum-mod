package dev.daniel.saddlefreehorses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.daniel.saddlefreehorses.ModEntities;
import dev.daniel.saddlefreehorses.entity.PrimevalTyrantEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class PrimevalTyrantRenderer extends MobRenderer<PrimevalTyrantEntity, PrimevalTyrantRenderState, PrimevalTyrantModel> {
	/**
	 * The model stands 62.72 units tall at the brow, so this puts the top of its
	 * head at the entity's 9-block hitbox height and makes it about 18.7 blocks
	 * long nose to tail.
	 */
	private static final float SCALE = 2.3F;

	private static final ResourceLocation TEXTURE = ModEntities.id("textures/entity/primeval_tyrant.png");

	public PrimevalTyrantRenderer(EntityRendererProvider.Context context) {
		super(context, new PrimevalTyrantModel(context.bakeLayer(PrimevalTyrantModel.LAYER_LOCATION)), 3.2F);
	}

	@Override
	public ResourceLocation getTextureLocation(PrimevalTyrantRenderState renderState) {
		return TEXTURE;
	}

	@Override
	public PrimevalTyrantRenderState createRenderState() {
		return new PrimevalTyrantRenderState();
	}

	@Override
	public void extractRenderState(PrimevalTyrantEntity entity, PrimevalTyrantRenderState renderState, float partialTick) {
		super.extractRenderState(entity, renderState, partialTick);
		renderState.attackTicksRemaining = entity.getAttackAnimationTick() > 0 ? entity.getAttackAnimationTick() - partialTick : 0.0F;
	}

	@Override
	protected void scale(PrimevalTyrantRenderState renderState, PoseStack poseStack) {
		poseStack.scale(SCALE, SCALE, SCALE);
	}
}
