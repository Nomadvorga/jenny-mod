package com.trolmastercard.sexmod.port.client.render;

import com.trolmastercard.sexmod.port.JennyPort;
import com.trolmastercard.sexmod.port.entity.GalathEntity;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

public final class GalathModel extends GeoModel<GalathEntity> {
	@Override
	public Identifier getModelResource(GalathEntity animatable, GeoRenderer<GalathEntity> renderer) {
		return JennyPort.id("geo/galath/galath.geo.json");
	}

	@Override
	public Identifier getTextureResource(GalathEntity animatable, GeoRenderer<GalathEntity> renderer) {
		return JennyPort.id("textures/entity/galath/galath.png");
	}

	@Override
	public Identifier getAnimationResource(GalathEntity animatable) {
		return JennyPort.id("animations/galath/galath.animation.json");
	}

	@Override
	public void setCustomAnimations(
		GalathEntity galath,
		long instanceId,
		AnimationState<GalathEntity> animationState
	) {
		setHidden("coin", true);
		setHidden("girlCam", true);
		setHidden("girlCam2", true);
		setHidden("boyCam", true);
		boolean scene = galath.getActionState().isScene();
		setHidden("nippleR", !scene);
		setHidden("nippleL", !scene);
		setHidden("braBoobL", scene);
		setHidden("braBoobR", scene);
		setHidden("slip", scene);
		setHidden("wings", galath.getActionState() != GalathEntity.ActionState.RIDE);

		boolean threesome = galath.usesCombinedManglelieModel();
		/*
		 * The three-person scene already renders the animated player through
		 * Manglelie's combined rig. Galath's own unanimated steve branch is
		 * only a duplicate standing at the scene origin.
		 */
		setHidden("steve", !scene || threesome);

		if (scene && !threesome) {
			applyPlayerArmModel(galath.getScenePlayer());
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
