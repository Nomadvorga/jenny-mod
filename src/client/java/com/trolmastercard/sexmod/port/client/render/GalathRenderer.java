package com.trolmastercard.sexmod.port.client.render;

import com.trolmastercard.sexmod.port.JennyPort;
import com.trolmastercard.sexmod.port.client.camera.JennyCameraTransition;
import com.trolmastercard.sexmod.port.entity.GalathEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.renderer.specialty.DynamicGeoEntityRenderer;

public final class GalathRenderer extends DynamicGeoEntityRenderer<GalathEntity> {
	private static final Identifier MANGLELIE_TEXTURE =
		JennyPort.id("textures/entity/manglelie/manglelie.png");
	private boolean renderingTextureOverride;

	public GalathRenderer(EntityRendererFactory.Context context) {
		super(context, new GalathModel());
		shadowRadius = 0.6f;
	}

	@Override
	@Nullable
	protected Identifier getTextureOverrideForBone(GeoBone bone, GalathEntity galath, float partialTick) {
		if (belongsTo(bone, "body2")) {
			return MANGLELIE_TEXTURE;
		}

		if (belongsTo(bone, "steve")
			&& galath.getScenePlayer() instanceof AbstractClientPlayerEntity player) {
			return player.getSkinTextures().texture();
		}

		return null;
	}

	@Override
	public void renderRecursively(
		MatrixStack matrices,
		GalathEntity galath,
		GeoBone bone,
		net.minecraft.client.render.RenderLayer renderLayer,
		VertexConsumerProvider vertexConsumers,
		VertexConsumer buffer,
		boolean isReRender,
		float partialTick,
		int packedLight,
		int packedOverlay,
		int renderColor
	) {
		boolean previous = renderingTextureOverride;
		renderingTextureOverride = belongsTo(bone, "body2") || belongsTo(bone, "steve");
		int boneColor = belongsTo(bone, "steve") && isAnalAction(galath.getActionState())
			? (renderColor & 0x00FFFFFF) | 0x59000000
			: renderColor;

		try {
			super.renderRecursively(
				matrices,
				galath,
				bone,
				renderLayer,
				vertexConsumers,
				buffer,
				isReRender,
				partialTick,
				packedLight,
				packedOverlay,
				boneColor
			);

			if (!isReRender && "Head2".equals(bone.getName())) {
				/*
				 * Do not use boyCam here. It sits 3.5 model pixels in front
				 * of the player's head and, in this animation, that point is
				 * already inside Galath. Transform the actual centre of the
				 * player's head instead.
				 */
				bone.getWorldSpaceMatrix();
				Vector4f headCenter = bone.getWorldSpaceMatrix().transform(
					new Vector4f(0.0f, 2.0f / 16.0f, 0.0f, 1.0f)
				);
				double cowgirlYaw = Math.toRadians(galath.getBodyYaw());
				JennyCameraTransition.updateGalathCowgirlHead(
					galath,
					new org.joml.Vector3d(
						headCenter.x() - Math.sin(cowgirlYaw) * 0.45,
						headCenter.y() - 1.18,
						headCenter.z() + Math.cos(cowgirlYaw) * 0.45
					)
				);
			}
		} finally {
			renderingTextureOverride = previous;
		}
	}

	@Override
	@Nullable
	public RenderLayer getRenderType(
		GalathEntity galath,
		Identifier texture,
		@Nullable VertexConsumerProvider bufferSource,
		float partialTick
	) {
		if (isAnalAction(galath.getActionState())) {
			return RenderLayer.getEntityTranslucent(texture);
		}

		return super.getRenderType(galath, texture, bufferSource, partialTick);
	}

	@Override
	public void createVerticesOfQuad(
		GeoQuad quad,
		Matrix4f poseState,
		Vector3f normal,
		VertexConsumer buffer,
		int packedLight,
		int packedOverlay,
		int renderColor
	) {
		Identifier previous = textureOverride;

		if (renderingTextureOverride) {
			textureOverride = null;
		}

		try {
			super.createVerticesOfQuad(
				quad,
				poseState,
				normal,
				buffer,
				packedLight,
				packedOverlay,
				renderColor
			);
		} finally {
			textureOverride = previous;
		}
	}

	@Override
	protected boolean boneRenderOverride(
		MatrixStack matrices,
		GeoBone bone,
		VertexConsumerProvider vertexConsumers,
		VertexConsumer buffer,
		float partialTick,
		int packedLight,
		int packedOverlay,
		int renderColor
	) {
		GalathEntity galath = getAnimatable();
		MinecraftClient client = MinecraftClient.getInstance();

		if (galath == null
			|| client.player == null
			|| galath.getScenePlayer() != client.player
			|| !galath.getActionState().isScene()) {
			return false;
		}

		/*
		 * Manglelie's combined scene model owns the only player rig used by
		 * the threesome animation. The regular Galath model contains another
		 * complete steve branch; skipping its cubes here prevents the detached
		 * skin-textured torso that otherwise remains behind the player.
		 */
		if (galath.usesCombinedManglelieModel() && belongsTo(bone, "steve")) {
			return true;
		}

		/*
		 * The camera uses the eyes of the hidden real player while the
		 * animated "steve" rig supplies the visible body. Do not draw the
		 * rig's head around that first-person camera.
		 */
		return "Head2".equals(bone.getName());
	}

	private static boolean belongsTo(GeoBone bone, String rootName) {
		for (GeoBone current = bone; current != null; current = current.getParent()) {
			if (rootName.equals(current.getName())) {
				return true;
			}
		}

		return false;
	}

	private static boolean isAnalAction(GalathEntity.ActionState action) {
		return action == GalathEntity.ActionState.ANAL_SLOW
			|| action == GalathEntity.ActionState.ANAL_FAST
			|| action == GalathEntity.ActionState.ANAL_CUM;
	}
}
