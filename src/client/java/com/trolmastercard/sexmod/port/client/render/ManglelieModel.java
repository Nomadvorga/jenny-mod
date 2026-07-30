package com.trolmastercard.sexmod.port.client.render;

import com.trolmastercard.sexmod.port.JennyPort;
import com.trolmastercard.sexmod.port.entity.GalathEntity;
import com.trolmastercard.sexmod.port.entity.ManglelieEntity;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

public final class ManglelieModel extends GeoModel<ManglelieEntity> {
	@Override
	public Identifier getModelResource(
		ManglelieEntity animatable,
		GeoRenderer<ManglelieEntity> renderer
	) {
		return JennyPort.id(animatable.usesCombinedSceneModel()
			? "geo/galath/galath_con_mang.geo.json"
			: "geo/manglelie/manglelie.geo.json");
	}

	@Override
	public Identifier getTextureResource(
		ManglelieEntity animatable,
		GeoRenderer<ManglelieEntity> renderer
	) {
		return JennyPort.id("textures/entity/manglelie/manglelie.png");
	}

	@Override
	public Identifier getAnimationResource(ManglelieEntity animatable) {
		return JennyPort.id("animations/manglelie/manglelie.animation.json");
	}

	@Override
	public void setCustomAnimations(
		ManglelieEntity manglelie,
		long instanceId,
		AnimationState<ManglelieEntity> animationState
	) {
		boolean scene = manglelie.usesCombinedSceneModel();
		setHidden("steve", !scene);
		// Galath is rendered separately with her own active animation.
		setHidden("body", scene);
		setHidden("boyCam", true);
		setHidden("girlCam", true);
		setHidden("skirt", scene);
		setHidden("cheekRBelowSkirt", !scene);
		setHidden("cheekLBelowSkirt", !scene);
		setHidden("sideRNoSkirt", !scene);
		setHidden("sideLNoSkirt", !scene);
		setHidden("sideRSkirt", scene);
		setHidden("sideLSkirt", scene);

		if (scene) {
			GalathEntity galath = manglelie.getGalath();
			applyPlayerArmModel(galath == null ? null : galath.getScenePlayer());
		}
	}

	private void applyPlayerArmModel(PlayerEntity player) {
		boolean slim = player instanceof AbstractClientPlayerEntity clientPlayer
			&& clientPlayer.getSkinTextures().model() == SkinTextures.Model.SLIM;
		setHidden("leftArmAlex", !slim);
		setHidden("leftLowerArmAlex", !slim);
		setHidden("rightArmAlex", !slim);
		setHidden("rightLowerArmAlex", !slim);
		setHidden("leftArmSteve", slim);
		setHidden("leftLowerArmSteve", slim);
		setHidden("rightArmSteve", slim);
		setHidden("rightLowerArmSteve", slim);
	}

	private void setHidden(String boneName, boolean hidden) {
		GeoBone bone = getAnimationProcessor().getBone(boneName);

		if (bone != null) {
			bone.setHidden(hidden);
		}
	}
}
