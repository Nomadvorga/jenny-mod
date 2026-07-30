package com.trolmastercard.sexmod.port.client.hud;

import com.trolmastercard.sexmod.port.entity.JennyEntity;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.PlayerInput;

/**
 * Locks local input immediately after choosing a paid action. The server owns
 * the actual velocity stop; camera rotation deliberately remains unrestricted.
 */
public final class JennyPaymentLock {
	private static int entityId = -1;
	private static int waitTicks;
	private static boolean sawPayment;

	private JennyPaymentLock() {
	}

	public static void initialize() {
		ClientTickEvents.START_CLIENT_TICK.register(JennyPaymentLock::lockKeys);
		ClientTickEvents.END_CLIENT_TICK.register(JennyPaymentLock::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
	}

	public static void begin(int requestedEntityId) {
		entityId = requestedEntityId;
		waitTicks = 0;
		sawPayment = false;
	}

	public static boolean isActive() {
		return entityId >= 0;
	}

	public static int getEntityId() {
		return entityId;
	}

	private static void lockKeys(MinecraftClient client) {
		if (!isActive() || client.player == null) {
			return;
		}

		client.options.forwardKey.setPressed(false);
		client.options.backKey.setPressed(false);
		client.options.leftKey.setPressed(false);
		client.options.rightKey.setPressed(false);
		client.options.jumpKey.setPressed(false);
		client.options.sneakKey.setPressed(false);
		client.options.sprintKey.setPressed(false);
	}

	private static void tick(MinecraftClient client) {
		if (!isActive() || client.player == null || client.world == null) {
			return;
		}

		client.player.input.playerInput = PlayerInput.DEFAULT;
		client.player.input.movementForward = 0.0f;
		client.player.input.movementSideways = 0.0f;
		client.player.setVelocity(0.0, 0.0, 0.0);

		Entity entity = client.world.getEntityById(entityId);
		boolean payment = entity instanceof JennyEntity jenny
			&& jenny.getActionState() == JennyEntity.ActionState.PAYMENT;

		if (payment) {
			sawPayment = true;
			return;
		}

		waitTicks++;

		if (sawPayment || waitTicks > 40) {
			reset();
		}
	}

	private static void reset() {
		entityId = -1;
		waitTicks = 0;
		sawPayment = false;
	}
}
