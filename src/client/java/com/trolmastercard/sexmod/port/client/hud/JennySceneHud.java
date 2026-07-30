package com.trolmastercard.sexmod.port.client.hud;

import com.trolmastercard.sexmod.port.JennyPort;
import com.trolmastercard.sexmod.port.entity.GalathEntity;
import com.trolmastercard.sexmod.port.entity.JennyEntity;
import com.trolmastercard.sexmod.port.network.GalathPayloads;
import com.trolmastercard.sexmod.port.network.JennyPayloads;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.PlayerInput;
import org.lwjgl.glfw.GLFW;

public final class JennySceneHud {
	private static final Identifier HORNY_METER =
		JennyPort.id("textures/gui/hornymeter.png");
	private static final Identifier BUTTONS =
		JennyPort.id("textures/gui/buttons.png");

	private static int entityId = -1;
	private static Perspective previousPerspective;
	private static boolean previousNoClip;
	private static boolean noClipCaptured;
	private static boolean shiftDown;
	private static boolean jumpDown;
	private static boolean fastCommandKnown;
	private static boolean lastFastCommand;
	private static boolean completionTriggered;
	private static float appearance;
	private static float displayedArousal;

	private JennySceneHud() {
	}

	public static void initialize() {
		ClientTickEvents.START_CLIENT_TICK.register(JennySceneHud::lockMovementAndReadControls);
		ClientTickEvents.END_CLIENT_TICK.register(JennySceneHud::tick);
		HudRenderCallback.EVENT.register((context, tickCounter) -> render(context));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset(client));
	}

	public static void open(int requestedEntityId) {
		MinecraftClient client = MinecraftClient.getInstance();

		if (entityId < 0) {
			previousPerspective = client.options.getPerspective();

			if (client.player != null) {
				previousNoClip = client.player.noClip;
				noClipCaptured = true;
			}
		}

		entityId = requestedEntityId;
		appearance = 0.0f;
		displayedArousal = 0.0f;
		completionTriggered = false;
		fastCommandKnown = false;
		lastFastCommand = false;
		client.options.setPerspective(Perspective.FIRST_PERSON);
		client.setScreen(null);
	}

	public static void close(int requestedEntityId) {
		if (entityId != requestedEntityId) {
			return;
		}

		reset(MinecraftClient.getInstance());
	}

	public static boolean isActive() {
		return entityId >= 0;
	}

	public static int getEntityId() {
		return entityId;
	}

	private static void reset(MinecraftClient client) {
		entityId = -1;
		shiftDown = false;
		jumpDown = false;
		fastCommandKnown = false;
		lastFastCommand = false;
		completionTriggered = false;
		appearance = 0.0f;
		displayedArousal = 0.0f;

		if (noClipCaptured && client.player != null) {
			client.player.noClip = previousNoClip;
		}

		previousNoClip = false;
		noClipCaptured = false;

		if (previousPerspective != null) {
			client.options.setPerspective(previousPerspective);
			previousPerspective = null;
		}
	}

	private static void lockMovementAndReadControls(MinecraftClient client) {
		if (entityId < 0) {
			return;
		}

		long window = client.getWindow().getHandle();
		shiftDown = InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_LEFT_SHIFT)
			|| InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
		jumpDown = InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_SPACE);

		client.options.forwardKey.setPressed(false);
		client.options.backKey.setPressed(false);
		client.options.leftKey.setPressed(false);
		client.options.rightKey.setPressed(false);
		client.options.jumpKey.setPressed(false);
		client.options.sneakKey.setPressed(false);
		client.options.sprintKey.setPressed(false);
	}

	private static void tick(MinecraftClient client) {
		if (entityId < 0 || client.player == null || client.world == null) {
			return;
		}

		client.player.input.playerInput = PlayerInput.DEFAULT;
		client.player.input.movementForward = 0.0f;
		client.player.input.movementSideways = 0.0f;
		client.player.setVelocity(0.0, 0.0, 0.0);
		client.player.noClip = true;

		JennyEntity jenny = getJenny(client);

		if (jenny != null) {
			tickJenny(jenny);
			return;
		}

		GalathEntity galath = getGalath(client);

		if (galath != null) {
			tickGalath(galath);
		}
	}

	private static void tickJenny(JennyEntity jenny) {
		JennyEntity.ActionState action = jenny.getActionState();

		if (action.isControllableLoop()) {
			appearance = Math.min(1.0f, appearance + 0.04f);

			if (!fastCommandKnown || shiftDown != lastFastCommand) {
				fastCommandKnown = true;
				lastFastCommand = shiftDown;

				if (shiftDown) {
					send(JennyEntity.SceneCommand.FAST);
				} else {
					send(JennyEntity.SceneCommand.SLOW);
				}
			}

			if (jumpDown && !completionTriggered && jenny.getSceneArousal() >= 0.999f) {
				completionTriggered = true;
				send(JennyEntity.SceneCommand.FINISH);
			}
		}
	}

	private static void tickGalath(GalathEntity galath) {
		GalathEntity.ActionState action = galath.getActionState();

		if (!action.isControllableLoop()) {
			return;
		}

		appearance = Math.min(1.0f, appearance + 0.04f);

		if (!fastCommandKnown || shiftDown != lastFastCommand) {
			fastCommandKnown = true;
			lastFastCommand = shiftDown;

			if (shiftDown) {
				send(GalathEntity.SceneCommand.FAST);
			} else {
				send(GalathEntity.SceneCommand.SLOW);
			}
		}

		if (jumpDown && !completionTriggered && galath.getSceneArousal() >= 0.999f) {
			completionTriggered = true;
			send(GalathEntity.SceneCommand.FINISH);
		}
	}

	private static JennyEntity getJenny(MinecraftClient client) {
		Entity entity = client.world == null ? null : client.world.getEntityById(entityId);
		return entity instanceof JennyEntity jenny ? jenny : null;
	}

	private static GalathEntity getGalath(MinecraftClient client) {
		Entity entity = client.world == null ? null : client.world.getEntityById(entityId);
		return entity instanceof GalathEntity galath ? galath : null;
	}

	private static void send(JennyEntity.SceneCommand command) {
		ClientPlayNetworking.send(new JennyPayloads.SceneCommand(entityId, command.ordinal()));
	}

	private static void send(GalathEntity.SceneCommand command) {
		ClientPlayNetworking.send(new GalathPayloads.SceneCommand(entityId, command.ordinal()));
	}

	private static void render(DrawContext context) {
		if (entityId < 0) {
			return;
		}

		MinecraftClient client = MinecraftClient.getInstance();
		JennyEntity jenny = getJenny(client);
		GalathEntity galath = getGalath(client);
		boolean controllable = jenny != null
			? jenny.getActionState().isControllableLoop()
			: galath != null && galath.getActionState().isControllableLoop();

		if ((jenny == null && galath == null) || (appearance <= 0.0f && !controllable)) {
			return;
		}

		float targetArousal = jenny != null ? jenny.getSceneArousal() : galath.getSceneArousal();
		displayedArousal += (targetArousal - displayedArousal) * 0.2f;
		displayedArousal = Math.clamp(displayedArousal, 0.0f, 1.0f);

		renderButtons(context);
		renderMeter(context);
	}

	private static void renderButtons(DrawContext context) {
		context.getMatrices().push();
		context.getMatrices().scale(0.35f, 0.35f, 1.0f);

		int jumpTextureY = completionTriggered ? 162 : 108;
		context.drawTexture(
			RenderLayer::getGuiTextured,
			BUTTONS,
			240,
			160,
			0.0f,
			jumpTextureY,
			256,
			52,
			256,
			256
		);

		if (!completionTriggered) {
			int shiftX = Math.round(lerp(-200.0f, 98.0f, appearance));
			int shiftTextureY = shiftDown ? 54 : 0;
			context.drawTexture(
				RenderLayer::getGuiTextured,
				BUTTONS,
				shiftX,
				405,
				0.0f,
				shiftTextureY,
				158,
				54,
				256,
				256
			);
		}

		context.getMatrices().pop();
	}

	private static void renderMeter(DrawContext context) {
		context.getMatrices().push();
		context.getMatrices().scale(0.75f, 0.75f, 1.0f);

		int backgroundY = Math.round(lerp(-200.0f, 10.0f, appearance));
		context.drawTexture(
			RenderLayer::getGuiTextured,
			HORNY_METER,
			10,
			backgroundY,
			0.0f,
			0.0f,
			146,
			175,
			256,
			256
		);

		int fillHeight = Math.round(160.0f * displayedArousal);
		int fillTextureY = Math.round(167.0f - 159.0f * displayedArousal);
		int fillTargetY = Math.round(178.0f - 160.0f * displayedArousal);
		int fillY = Math.round(lerp(-45.0f, fillTargetY, appearance));

		if (!completionTriggered && fillHeight > 0) {
			context.drawTexture(
				RenderLayer::getGuiTextured,
				HORNY_METER,
				67,
				fillY,
				159.0f,
				fillTextureY,
				32,
				fillHeight,
				256,
				256
			);

			int sideY = Math.round(149.0f + 29.0f * displayedArousal);
			int sideTextureY = Math.round(141.0f + 28.0f * displayedArousal);
			int sideHeight = Math.max(1, Math.round(29.0f - 28.0f * displayedArousal));
			int animatedSideY = Math.round(lerp(-58.0f, sideY, appearance));

			context.drawTexture(
				RenderLayer::getGuiTextured,
				HORNY_METER,
				18,
				animatedSideY,
				212.0f,
				sideTextureY,
				28,
				sideHeight,
				256,
				256
			);
			context.drawTexture(
				RenderLayer::getGuiTextured,
				HORNY_METER,
				120,
				animatedSideY,
				212.0f,
				sideTextureY,
				28,
				sideHeight,
				256,
				256
			);
		}

		context.getMatrices().pop();
	}

	private static float lerp(float start, float end, float delta) {
		return start + (end - start) * delta;
	}
}
