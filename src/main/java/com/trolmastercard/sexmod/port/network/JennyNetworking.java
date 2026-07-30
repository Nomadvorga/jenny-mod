package com.trolmastercard.sexmod.port.network;

import com.trolmastercard.sexmod.port.entity.JennyEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;

public final class JennyNetworking {
	public static final double DOGGY_SCENE_PLAYER_ANCHOR = 0.81;

	private JennyNetworking() {
	}

	public static void initialize() {
		PayloadTypeRegistry.playS2C().register(JennyPayloads.OpenMenu.ID, JennyPayloads.OpenMenu.CODEC);
		PayloadTypeRegistry.playS2C().register(
			JennyPayloads.OpenSceneControls.ID,
			JennyPayloads.OpenSceneControls.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
			JennyPayloads.CloseSceneControls.ID,
			JennyPayloads.CloseSceneControls.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
			JennyPayloads.CameraTransition.ID,
			JennyPayloads.CameraTransition.CODEC
		);
		PayloadTypeRegistry.playC2S().register(JennyPayloads.SelectAction.ID, JennyPayloads.SelectAction.CODEC);
		PayloadTypeRegistry.playC2S().register(JennyPayloads.SceneCommand.ID, JennyPayloads.SceneCommand.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(JennyPayloads.SelectAction.ID, (payload, context) ->
			context.server().execute(() -> {
				Entity entity = context.player().getWorld().getEntityById(payload.entityId());

				if (entity instanceof JennyEntity jenny
					&& context.player().squaredDistanceTo(jenny) <= 64.0) {
					jenny.handleMenuAction(context.player(), JennyEntity.MenuAction.byId(payload.actionId()));
				}
			})
		);

		ServerPlayNetworking.registerGlobalReceiver(JennyPayloads.SceneCommand.ID, (payload, context) ->
			context.server().execute(() -> {
				Entity entity = context.player().getWorld().getEntityById(payload.entityId());

				if (entity instanceof JennyEntity jenny) {
					jenny.handleSceneCommand(
						context.player(),
						JennyEntity.SceneCommand.byId(payload.commandId())
					);
				}
			})
		);

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			JennyEntity.endSceneForDisconnect(handler.player)
		);
	}
}
