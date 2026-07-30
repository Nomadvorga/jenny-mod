package com.trolmastercard.sexmod.port.client.render;

import com.trolmastercard.sexmod.port.JennyPort;
import com.trolmastercard.sexmod.port.client.camera.JennyCameraTransition;
import com.trolmastercard.sexmod.port.entity.GalathEntity;
import com.trolmastercard.sexmod.port.entity.ManglelieEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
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

public final class ManglelieRenderer extends DynamicGeoEntityRenderer<ManglelieEntity> {
	private static final Identifier GALATH_TEXTURE =
		JennyPort.id("textures/entity/galath/galath.png");
	private boolean renderingTextureOverride;

	public ManglelieRenderer(EntityRendererFactory.Context context) {
		super(context, new ManglelieModel());
		shadowRadius = 0.4f;
		JennyRenderer.registerAnatomyTexture();
	}

	@Override
	@Nullable
	protected Identifier getTextureOverrideForBone(
		GeoBone bone,
		ManglelieEntity manglelie,
		float partialTick
	) {
		if (!manglelie.usesCombinedSceneModel()) {
			return null;
		}

		if (belongsTo(bone, "body") && !belongsTo(bone, "body2")) {
			return GALATH_TEXTURE;
		}

		GalathEntity galath = manglelie.getGalath();
		if (belongsTo(bone, "steve") && belongsToPlayerAnatomy(bone)) {
			return JennyRenderer.PARTNER_ANATOMY_TEXTURE;
		}

		if (belongsTo(bone, "steve")
			&& galath != null
			&& galath.getScenePlayer() instanceof AbstractClientPlayerEntity player) {
			return player.getSkinTextures().texture();
		}

		return null;
	}

	@Override
	public void renderRecursively(
		MatrixStack matrices,
		ManglelieEntity manglelie,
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
		renderingTextureOverride = belongsTo(bone, "body")
			|| belongsTo(bone, "steve");

		try {
			super.renderRecursively(
				matrices,
				manglelie,
				bone,
				renderLayer,
				vertexConsumers,
				buffer,
				isReRender,
				partialTick,
				packedLight,
				packedOverlay,
				renderColor
			);

			if (!isReRender
				&& "Head2".equals(bone.getName())
				&& manglelie.usesCombinedSceneModel()) {
				GalathEntity galath = manglelie.getGalath();

				if (galath != null) {
					Vector4f headCenter = bone.getWorldSpaceMatrix().transform(
						new Vector4f(0.0f, 2.0f / 16.0f, 0.0f, 1.0f)
					);

					JennyCameraTransition.updateGalathThreesomeHead(
						galath,
						new org.joml.Vector3d(
							headCenter.x(),
							headCenter.y(),
							headCenter.z()
						)
					);
				}
			}
		} finally {
			renderingTextureOverride = previous;
		}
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
		ManglelieEntity manglelie = getAnimatable();
		MinecraftClient client = MinecraftClient.getInstance();
		GalathEntity galath = manglelie == null ? null : manglelie.getGalath();

		/*
		 * The combined asset carries a Galath reference branch named "body",
		 * but Galath is rendered separately with pussy_licking. Drawing this
		 * reference branch produces the motionless extra girl seen in-game.
		 */
		if (manglelie != null
			&& manglelie.usesCombinedSceneModel()
			&& "body".equals(bone.getName())) {
			return true;
		}

		return manglelie != null
			&& manglelie.usesCombinedSceneModel()
			&& galath != null
			&& client.player != null
			&& galath.getScenePlayer() == client.player
			&& "Head2".equals(bone.getName());
	}

	private static boolean belongsTo(GeoBone bone, String rootName) {
		for (GeoBone current = bone; current != null; current = current.getParent()) {
			if (rootName.equals(current.getName())) {
				return true;
			}
		}

		return false;
	}

	private static boolean belongsToPlayerAnatomy(GeoBone bone) {
		for (GeoBone current = bone; current != null; current = current.getParent()) {
			if ("cock".equals(current.getName())) {
				return true;
			}
		}

		return false;
	}
}
