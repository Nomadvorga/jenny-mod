package com.trolmastercard.sexmod.port.client.render;

import com.trolmastercard.sexmod.port.JennyPort;
import com.trolmastercard.sexmod.port.client.camera.JennyCameraTransition;
import com.trolmastercard.sexmod.port.entity.JennyEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.renderer.specialty.DynamicGeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

public final class JennyRenderer extends DynamicGeoEntityRenderer<JennyEntity> {
	static final Identifier PARTNER_ANATOMY_TEXTURE =
		JennyPort.id("dynamic/partner_anatomy");
	private static boolean anatomyTextureRegistered;

	private boolean renderingPartnerRig;
	private boolean renderingSmoothedSkin;

	public JennyRenderer(EntityRendererFactory.Context context) {
		super(context, new JennyModel());
		shadowRadius = 0.45f;
		registerAnatomyTexture();
		addRenderLayer(new BlockAndItemGeoLayer<JennyEntity>(this) {
			@Override
			@Nullable
			protected ItemStack getStackForBone(GeoBone bone, JennyEntity jenny) {
				return "itemRenderer".equals(bone.getName()) && jenny.shouldRenderOfferedItem()
					? jenny.getOfferedItem()
					: null;
			}

			@Override
			protected ModelTransformationMode getTransformTypeForStack(
				GeoBone bone,
				ItemStack stack,
				JennyEntity jenny
			) {
				return ModelTransformationMode.THIRD_PERSON_RIGHT_HAND;
			}

			@Override
			protected void renderStackForBone(
				MatrixStack matrices,
				GeoBone bone,
				ItemStack stack,
				JennyEntity jenny,
				VertexConsumerProvider vertexConsumers,
				float partialTick,
				int packedLight,
				int packedOverlay
			) {
				int copies = Math.min(stack.getCount(), 3);

				for (int copy = 0; copy < copies; copy++) {
					matrices.push();

					if (copy == 1) {
						matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-15.0f));
						matrices.translate(0.0, 0.0, -0.025);
					} else if (copy == 2) {
						matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(15.0f));
						matrices.translate(0.0, 0.0, 0.025);
					}

					super.renderStackForBone(
						matrices,
						bone,
						stack.copyWithCount(1),
						jenny,
						vertexConsumers,
						partialTick,
						packedLight,
						packedOverlay
					);
					matrices.pop();
				}
			}
		});
	}

	@Override
	@Nullable
	protected Identifier getTextureOverrideForBone(GeoBone bone, JennyEntity jenny, float partialTick) {
		if (!belongsToPartnerRig(bone)) {
			return null;
		}

		if (belongsToOriginalPartnerPart(bone)) {
			return PARTNER_ANATOMY_TEXTURE;
		}

		PlayerEntity rigPlayer = jenny.getActionState() == JennyEntity.ActionState.PAYMENT
			? jenny.getOwner()
			: jenny.getScenePlayer();
		return rigPlayer instanceof AbstractClientPlayerEntity clientPlayer
			? clientPlayer.getSkinTextures().texture()
			: null;
	}

	static void registerAnatomyTexture() {
		if (anatomyTextureRegistered) {
			return;
		}

		NativeImageBackedTexture texture = new NativeImageBackedTexture(64, 64, true);
		NativeImage image = texture.getImage();

		if (image != null) {
			// Exact colors and pixel rectangles used by the original 1.12.2 renderer.
			image.fillRect(0, 0, 4, 3, 0xFFF5C7A5);
			image.fillRect(4, 0, 3, 3, 0xFFF59DA9);
		}

		MinecraftClient.getInstance().getTextureManager().registerTexture(PARTNER_ANATOMY_TEXTURE, texture);
		texture.upload();
		anatomyTextureRegistered = true;
	}

	@Override
	public void renderRecursively(
		MatrixStack matrices,
		JennyEntity jenny,
		GeoBone bone,
		RenderLayer renderLayer,
		VertexConsumerProvider vertexConsumers,
		VertexConsumer buffer,
		boolean isReRender,
		float partialTick,
		int packedLight,
		int packedOverlay,
		int renderColor
	) {
		boolean previousPartnerRig = renderingPartnerRig;
		boolean previousSmoothedSkin = renderingSmoothedSkin;
		renderingPartnerRig = belongsToPartnerRig(bone);
		renderingSmoothedSkin = belongsToSmoothedSkin(bone);
		int boneLight = belongsToOriginalPartnerPart(bone)
			? LightmapTextureManager.applyEmission(packedLight, 8)
			: packedLight;

		try {
			super.renderRecursively(
				matrices,
				jenny,
				bone,
				renderLayer,
				vertexConsumers,
				buffer,
				isReRender,
				partialTick,
				boneLight,
				packedOverlay,
				renderColor
			);
		} finally {
			renderingPartnerRig = previousPartnerRig;
			renderingSmoothedSkin = previousSmoothedSkin;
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
		Identifier activeOverride = textureOverride;
		Vector3f renderNormal = normal;

		if (renderingSmoothedSkin) {
			Vector3f horizontalNormal = new Vector3f(normal.x(), 0.0f, normal.z());

			if (horizontalNormal.lengthSquared() > 0.0001f) {
				renderNormal = horizontalNormal.normalize();
			}
		}

		/*
		 * The Jenny atlas is a 4096 px nearest-neighbour upscale of a logical
		 * 64x64 atlas. DynamicGeoEntityRenderer otherwise scales the already
		 * normalized UVs by 4096/64 and tiles a player skin across every face.
		 */
		if (renderingPartnerRig) {
			textureOverride = null;
		}

		try {
			super.createVerticesOfQuad(
				quad,
				poseState,
				renderNormal,
				buffer,
				packedLight,
				packedOverlay,
				renderColor
			);
		} finally {
			textureOverride = activeOverride;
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
		JennyEntity jenny = getAnimatable();
		MinecraftClient client = MinecraftClient.getInstance();

		/*
		 * Keep the player's animated torso visible while hiding the head cube
		 * that would otherwise cover the first-person camera.
		 */
		if (jenny == null || client.player == null) {
			return false;
		}

		if ("steve".equals(bone.getName())
			&& jenny.getActionState().isDoggyScene()
			&& jenny.getScenePlayer() == client.player) {
			JennyCameraTransition.updateDoggyRigPosition(jenny, bone.getPosZ());
		}

		if (jenny.getActionState() == JennyEntity.ActionState.PAYMENT
			&& jenny.getOwner() == client.player
			&& belongsToPartnerRig(bone)) {
			return !belongsToPaymentVisiblePart(bone);
		}

		if (!jenny.getActionState().isPartnerScene()
			|| jenny.getScenePlayer() != client.player
			|| !belongsToFirstPersonHiddenPartnerPart(bone)) {
			return false;
		}

		// The head would cover the normal first-person paizuri view. It is only
		// useful after the original animation moves the camera to Jenny's side.
		return !isPaizuriAction(jenny.getActionState())
			|| !isPaizuriSideView(jenny, client);
	}

	private static boolean isPaizuriAction(JennyEntity.ActionState action) {
		return action == JennyEntity.ActionState.PAIZURI_START
			|| action == JennyEntity.ActionState.PAIZURI_SLOW
			|| action == JennyEntity.ActionState.PAIZURI_FAST
			|| action == JennyEntity.ActionState.PAIZURI_CUM;
	}

	private static boolean isPaizuriSideView(
		JennyEntity jenny,
		MinecraftClient client
	) {
		double yaw = Math.toRadians(jenny.getBodyYaw() + 90.0f);
		double sideX = -Math.sin(yaw);
		double sideZ = Math.cos(yaw);
		double deltaX = client.gameRenderer.getCamera().getPos().x - jenny.getX();
		double deltaZ = client.gameRenderer.getCamera().getPos().z - jenny.getZ();
		double lateralDistance = deltaX * sideX + deltaZ * sideZ;
		return Math.abs(lateralDistance) > 0.35;
	}

	private static boolean belongsToPartnerRig(GeoBone bone) {
		for (GeoBone current = bone; current != null; current = current.getParent()) {
			if ("steve".equals(current.getName())) {
				return true;
			}
		}

		return false;
	}

	private static boolean belongsToFirstPersonHiddenPartnerPart(GeoBone bone) {
		return "Head2".equals(bone.getName());
	}

	private static boolean belongsToPaymentVisiblePart(GeoBone bone) {
		if ("Torso2".equals(bone.getName())) {
			return true;
		}

		for (GeoBone current = bone; current != null; current = current.getParent()) {
			if ("RightArm".equals(current.getName())
				|| "LeftArm".equals(current.getName())) {
				return true;
			}
		}

		return false;
	}

	private static boolean belongsToOriginalPartnerPart(GeoBone bone) {
		for (GeoBone current = bone; current != null; current = current.getParent()) {
			if ("cock".equals(current.getName())) {
				return true;
			}
		}

		return false;
	}

	private static boolean belongsToSmoothedSkin(GeoBone bone) {
		for (GeoBone current = bone; current != null; current = current.getParent()) {
			String name = current.getName();

			if ("boobL".equals(name)
				|| "boobR".equals(name)
				|| "kneeL".equals(name)
				|| "kneeR".equals(name)) {
				return true;
			}
		}

		return false;
	}
}
