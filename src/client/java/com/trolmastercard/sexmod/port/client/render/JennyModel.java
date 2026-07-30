package com.trolmastercard.sexmod.port.client.render;

import com.trolmastercard.sexmod.port.JennyPort;
import com.trolmastercard.sexmod.port.entity.JennyEntity;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

public final class JennyModel extends GeoModel<JennyEntity> {
	/*
	 * The original GeckoLib 3 renderer hid these helper bones unless a scene
	 * or a vanilla armor layer explicitly needed them. Rendering the raw model
	 * without those rules draws the partner rig, props, cameras and all armor
	 * shells on top of Jenny at once.
	 */
	private static final String[] DEFAULT_HIDDEN_BONES = {
		"steve",
		"items",
		"boyCam",
		"girlCam",
		"armorHelmet",
		"armorShoulderR",
		"armorShoulderL",
		"armorChest",
		"armorBoobs",
		"armorBootyR",
		"armorBootyL",
		"armorPantsLowL",
		"armorPantsLowR",
		"armorPantsUpR",
		"armorPantsUpL",
		"armorHip",
		"armorShoesL",
		"armorShoesR"
	};

	@Override
	public Identifier getModelResource(JennyEntity animatable, GeoRenderer<JennyEntity> renderer) {
		return JennyPort.id(animatable.isDressed()
			? "geo/jenny/jennydressed.geo.json"
			: "geo/jenny/jennynude.geo.json");
	}

	@Override
	public Identifier getTextureResource(JennyEntity animatable, GeoRenderer<JennyEntity> renderer) {
		return JennyPort.id("textures/entity/jenny/jenny.png");
	}

	@Override
	public Identifier getAnimationResource(JennyEntity animatable) {
		return JennyPort.id("animations/jenny/jenny.animation.json");
	}

	@Override
	public void setCustomAnimations(
		JennyEntity animatable,
		long instanceId,
		AnimationState<JennyEntity> animationState
	) {
		for (String boneName : DEFAULT_HIDDEN_BONES) {
			GeoBone bone = getAnimationProcessor().getBone(boneName);

			if (bone != null) {
				bone.setHidden(true);
			}
		}

		boolean payment = animatable.getActionState() == JennyEntity.ActionState.PAYMENT;

		if (animatable.getActionState().isPartnerScene() || payment) {
			GeoBone partner = getAnimationProcessor().getBone("steve");

			if (partner != null) {
				partner.setHidden(false);
			}

			applyPlayerArmModel(payment ? animatable.getOwner() : animatable.getScenePlayer());
		}

		if (animatable.shouldRenderOfferedItem()) {
			setBoneHidden("items", false);
			setBoneHidden("itemRenderer", false);
		}
	}

	private void applyPlayerArmModel(PlayerEntity player) {
		boolean slim = player instanceof AbstractClientPlayerEntity clientPlayer
			&& clientPlayer.getSkinTextures().model() == SkinTextures.Model.SLIM;

		setBoneHidden("leftArmAlex", !slim);
		setBoneHidden("leftLowerArmAlex", !slim);
		setBoneHidden("rightArmAlex", !slim);
		setBoneHidden("rightLowerArmAlex", !slim);
		setBoneHidden("leftArmSteve", slim);
		setBoneHidden("leftLowerArmSteve", slim);
		setBoneHidden("rightArmSteve", slim);
		setBoneHidden("rightLowerArmSteve", slim);
	}

	private void setBoneHidden(String boneName, boolean hidden) {
		GeoBone bone = getAnimationProcessor().getBone(boneName);

		if (bone != null) {
			bone.setHidden(hidden);
		}
	}
}
