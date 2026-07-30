package com.trolmastercard.sexmod.port.client.camera;

import com.trolmastercard.sexmod.port.client.hud.JennySceneHud;
import com.trolmastercard.sexmod.port.entity.GalathEntity;
import com.trolmastercard.sexmod.port.entity.JennyEntity;
import com.trolmastercard.sexmod.port.mixin.client.CameraAccessor;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3d;

/**
 * Interpolates scripted camera moves every rendered frame instead of moving
 * the player once per server tick. The server snaps the player to the same
 * final pose when the transition finishes.
 */
public final class JennyCameraTransition {
	private static final double DOGGY_RENDER_CAMERA_DISTANCE = 0.25;
	private static final double DOGGY_RIG_FOLLOW_STRENGTH = 0.75;
	private static boolean active;
	private static long startNanos;
	private static long durationNanos;
	private static double startX;
	private static double startY;
	private static double startZ;
	private static float startYaw;
	private static float startPitch;
	private static double targetX;
	private static double targetY;
	private static double targetZ;
	private static float targetYaw;
	private static float targetPitch;
	private static int doggyRigEntityId = -1;
	private static double doggyRigTargetOffset;
	private static double doggyRigSmoothedOffset;
	private static long doggyRigLastFrameNanos;
	private static int galathCowgirlEntityId = -1;
	private static double galathCowgirlHeadX;
	private static double galathCowgirlHeadY;
	private static double galathCowgirlHeadZ;
	private static boolean galathCowgirlHeadReady;
	private static double galathCowgirlSmoothedX;
	private static double galathCowgirlSmoothedY;
	private static double galathCowgirlSmoothedZ;
	private static boolean galathCowgirlSmoothingReady;
	private static long galathCowgirlLastFrameNanos;
	private static boolean galathThreesomeTracking;
	private static double galathThreesomeReferenceX;
	private static double galathThreesomeReferenceY;
	private static double galathThreesomeReferenceZ;

	private JennyCameraTransition() {
	}

	public static void initialize() {
		WorldRenderEvents.START.register(context -> apply(context.camera()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			active = false;
			resetDoggyRigMotion();
			resetGalathCowgirlCamera();
		});
	}

	public static void updateGalathCowgirlHead(GalathEntity galath, Vector3d headPosition) {
		updateGalathHead(
			galath,
			headPosition,
			isCowgirl(galath.getActionState()),
			false
		);
	}

	public static void updateGalathThreesomeHead(
		GalathEntity galath,
		Vector3d headPosition
	) {
		updateGalathHead(
			galath,
			headPosition,
			isThreesome(galath.getActionState()),
			true
		);
	}

	private static void updateGalathHead(
		GalathEntity galath,
		Vector3d headPosition,
		boolean validAction,
		boolean threesome
	) {
		MinecraftClient client = MinecraftClient.getInstance();

		if (client.player == null
			|| galath.getScenePlayer() != client.player
			|| !validAction
			|| headPosition.distance(
				new Vector3d(galath.getX(), galath.getY(), galath.getZ())
			) > 6.0) {
			return;
		}

		if (galathCowgirlEntityId != galath.getId()) {
			galathCowgirlEntityId = galath.getId();
			galathCowgirlSmoothingReady = false;
			galathCowgirlLastFrameNanos = 0L;
			galathThreesomeTracking = false;
		}

		if (threesome && !galathThreesomeTracking) {
			galathThreesomeReferenceX = headPosition.x;
			galathThreesomeReferenceY = headPosition.y;
			galathThreesomeReferenceZ = headPosition.z;
			galathCowgirlSmoothingReady = false;
			galathThreesomeTracking = true;
		} else if (!threesome) {
			galathThreesomeTracking = false;
		}

		galathCowgirlHeadX = headPosition.x;
		galathCowgirlHeadY = headPosition.y;
		galathCowgirlHeadZ = headPosition.z;
		galathCowgirlHeadReady = true;
	}

	public static void updateDoggyRigPosition(JennyEntity jenny, float stevePositionZ) {
		double neutralPosition = switch (jenny.getActionState()) {
			case DOGGY_GO_BED -> 16.5;
			case DOGGY_START -> 14.55;
			case DOGGY_SLOW, DOGGY_FAST, DOGGY_CUM -> 13.46;
			default -> Double.NaN;
		};

		if (!Double.isFinite(neutralPosition)) {
			return;
		}

		if (doggyRigEntityId != jenny.getId()) {
			doggyRigEntityId = jenny.getId();
			doggyRigSmoothedOffset = 0.0;
			doggyRigLastFrameNanos = 0L;
		}

		// GeckoLib bone positions are model pixels. Following the animated
		// Steve Z translation keeps the view attached to his forward motion.
		doggyRigTargetOffset = -(stevePositionZ - neutralPosition)
			/ 16.0
			* DOGGY_RIG_FOLLOW_STRENGTH;
	}

	public static void start(
		double x,
		double y,
		double z,
		float yaw,
		float pitch,
		int durationTicks
	) {
		MinecraftClient client = MinecraftClient.getInstance();
		Camera camera = client.gameRenderer.getCamera();
		Vec3d startPos = camera.isReady()
			? camera.getPos()
			: client.player == null ? Vec3d.ZERO : client.player.getEyePos();

		startX = startPos.x;
		startY = startPos.y;
		startZ = startPos.z;
		startYaw = camera.isReady()
			? camera.getYaw()
			: client.player == null ? 0.0f : client.player.getYaw();
		startPitch = camera.isReady()
			? camera.getPitch()
			: client.player == null ? 0.0f : client.player.getPitch();
		targetX = x;
		targetY = y;
		targetZ = z;
		targetYaw = yaw;
		targetPitch = pitch;
		durationNanos = Math.max(1, durationTicks) * 50_000_000L;
		startNanos = System.nanoTime();
		active = true;
	}

	private static void apply(Camera camera) {
		if (!camera.isReady()) {
			return;
		}

		if (!active) {
			applyDoggyCameraMotion(camera);
			applyGalathCowgirlCamera(camera);
			return;
		}

		double progress = MathHelper.clamp(
			(double)(System.nanoTime() - startNanos) / durationNanos,
			0.0,
			1.0
		);
		// Quintic smootherstep starts and stops without a visible velocity jump.
		double smooth = progress * progress * progress
			* (progress * (progress * 6.0 - 15.0) + 10.0);
		float yawDelta = MathHelper.wrapDegrees(targetYaw - startYaw);
		CameraAccessor accessor = (CameraAccessor)(Object)camera;
		accessor.sexmod$setPos(
			MathHelper.lerp(smooth, startX, targetX),
			MathHelper.lerp(smooth, startY, targetY),
			MathHelper.lerp(smooth, startZ, targetZ)
		);
		accessor.sexmod$setRotation(
			startYaw + yawDelta * (float)smooth,
			MathHelper.lerp((float)smooth, startPitch, targetPitch)
		);

		if (progress >= 1.0) {
			active = false;
		}
	}

	private static void applyDoggyCameraMotion(Camera camera) {
		MinecraftClient client = MinecraftClient.getInstance();

		if (!JennySceneHud.isActive() || client.player == null || client.world == null) {
			resetDoggyRigMotion();
			return;
		}

		Entity entity = client.world.getEntityById(JennySceneHud.getEntityId());

		if (!(entity instanceof JennyEntity jenny)
			|| !jenny.getActionState().isDoggyScene()
			|| jenny.getScenePlayer() != client.player) {
			resetDoggyRigMotion();
			return;
		}

		long now = System.nanoTime();

		if (doggyRigLastFrameNanos == 0L) {
			doggyRigLastFrameNanos = now;
		}

		double deltaSeconds = Math.min(
			0.05,
			(now - doggyRigLastFrameNanos) / 1_000_000_000.0
		);
		doggyRigLastFrameNanos = now;
		double blend = 1.0 - Math.exp(-18.0 * deltaSeconds);
		doggyRigSmoothedOffset +=
			(doggyRigTargetOffset - doggyRigSmoothedOffset) * blend;
		double radians = Math.toRadians(jenny.getBodyYaw());
		double forwardX = -Math.sin(radians);
		double forwardZ = Math.cos(radians);
		double fixedCameraOffset = DOGGY_RENDER_CAMERA_DISTANCE
			- com.trolmastercard.sexmod.port.network.JennyNetworking.DOGGY_SCENE_PLAYER_ANCHOR;
		double totalCameraOffset = fixedCameraOffset + doggyRigSmoothedOffset;
		Vec3d position = camera.getPos();
		((CameraAccessor)(Object)camera).sexmod$setPos(
			position.x + forwardX * totalCameraOffset,
			position.y,
			position.z + forwardZ * totalCameraOffset
		);
	}

	private static void resetDoggyRigMotion() {
		doggyRigEntityId = -1;
		doggyRigTargetOffset = 0.0;
		doggyRigSmoothedOffset = 0.0;
		doggyRigLastFrameNanos = 0L;
	}

	private static void applyGalathCowgirlCamera(Camera camera) {
		MinecraftClient client = MinecraftClient.getInstance();

		if (!galathCowgirlHeadReady
			|| !JennySceneHud.isActive()
			|| client.player == null
			|| client.world == null) {
			resetGalathCowgirlCamera();
			return;
		}

		Entity entity = client.world.getEntityById(galathCowgirlEntityId);

		if (!(entity instanceof GalathEntity galath)
			|| galath.getScenePlayer() != client.player
			|| (!isCowgirl(galath.getActionState())
				&& !isThreesome(galath.getActionState()))) {
			resetGalathCowgirlCamera();
			return;
		}

		long now = System.nanoTime();

		if (!galathCowgirlSmoothingReady) {
			Vec3d current = camera.getPos();
			galathCowgirlSmoothedX = current.x;
			galathCowgirlSmoothedY = current.y;
			galathCowgirlSmoothedZ = current.z;
			galathCowgirlSmoothingReady = true;
			galathCowgirlLastFrameNanos = now;
		}

		double deltaSeconds = Math.min(
			0.05,
			(now - galathCowgirlLastFrameNanos) / 1_000_000_000.0
		);
		galathCowgirlLastFrameNanos = now;
		double blend = 1.0 - Math.exp(-14.0 * deltaSeconds);
		galathCowgirlSmoothedX += (galathCowgirlHeadX - galathCowgirlSmoothedX) * blend;
		galathCowgirlSmoothedY += (galathCowgirlHeadY - galathCowgirlSmoothedY) * blend;
		galathCowgirlSmoothedZ += (galathCowgirlHeadZ - galathCowgirlSmoothedZ) * blend;
		double cameraX;
		double cameraY;
		double cameraZ;

		/*
		 * During the combined scene the real invisible player remains the
		 * stable camera anchor. Add a guaranteed one-block forward offset to
		 * that anchor, then apply only Head2's animated delta. Using Head2 as
		 * the absolute anchor could cancel the requested offset because the
		 * imported rig itself starts roughly one block behind the player.
		 */
		if (isThreesome(galath.getActionState())) {
			Vec3d anchor = camera.getPos();
			double yawRadians = Math.toRadians(camera.getYaw());
			cameraX = anchor.x
				- Math.sin(yawRadians)
				+ galathCowgirlSmoothedX
				- galathThreesomeReferenceX;
			cameraY = anchor.y
				+ galathCowgirlSmoothedY
				- galathThreesomeReferenceY;
			cameraZ = anchor.z
				+ Math.cos(yawRadians)
				+ galathCowgirlSmoothedZ
				- galathThreesomeReferenceZ;
		} else {
			cameraX = galathCowgirlSmoothedX;
			cameraY = galathCowgirlSmoothedY;
			cameraZ = galathCowgirlSmoothedZ;
		}

		((CameraAccessor)(Object)camera).sexmod$setPos(
			cameraX,
			cameraY,
			cameraZ
		);
	}

	private static void resetGalathCowgirlCamera() {
		galathCowgirlEntityId = -1;
		galathCowgirlHeadReady = false;
		galathCowgirlSmoothingReady = false;
		galathCowgirlLastFrameNanos = 0L;
		galathThreesomeTracking = false;
	}

	private static boolean isCowgirl(GalathEntity.ActionState action) {
		return action == GalathEntity.ActionState.COWGIRL_INTRO
			|| action == GalathEntity.ActionState.COWGIRL_SLOW
			|| action == GalathEntity.ActionState.COWGIRL_FAST
			|| action == GalathEntity.ActionState.COWGIRL_CUM;
	}

	private static boolean isThreesome(GalathEntity.ActionState action) {
		return action == GalathEntity.ActionState.THREESOME_SLOW
			|| action == GalathEntity.ActionState.THREESOME_FAST
			|| action == GalathEntity.ActionState.THREESOME_CUM;
	}

}
