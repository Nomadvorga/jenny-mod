package com.trolmastercard.sexmod.port.network;

import com.trolmastercard.sexmod.port.entity.GalathEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;

public final class GalathNetworking {
	private GalathNetworking() {
	}

	public static void initialize() {
		PayloadTypeRegistry.playS2C().register(GalathPayloads.OpenMenu.ID, GalathPayloads.OpenMenu.CODEC);
		PayloadTypeRegistry.playS2C().register(
			GalathPayloads.OpenSceneControls.ID,
			GalathPayloads.OpenSceneControls.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
			GalathPayloads.CloseSceneControls.ID,
			GalathPayloads.CloseSceneControls.CODEC
		);
		PayloadTypeRegistry.playC2S().register(
			GalathPayloads.SelectAction.ID,
			GalathPayloads.SelectAction.CODEC
		);
		PayloadTypeRegistry.playC2S().register(
			GalathPayloads.SceneCommand.ID,
			GalathPayloads.SceneCommand.CODEC
		);

		ServerPlayNetworking.registerGlobalReceiver(GalathPayloads.SelectAction.ID, (payload, context) ->
			context.server().execute(() -> {
				Entity entity = context.player().getWorld().getEntityById(payload.entityId());

				if (entity instanceof GalathEntity galath
					&& context.player().squaredDistanceTo(galath) <= 100.0) {
					galath.handleMenuAction(context.player(), GalathEntity.MenuAction.byId(payload.actionId()));
				}
			})
		);

		ServerPlayNetworking.registerGlobalReceiver(GalathPayloads.SceneCommand.ID, (payload, context) ->
			context.server().execute(() -> {
				Entity entity = context.player().getWorld().getEntityById(payload.entityId());

				if (entity instanceof GalathEntity galath) {
					galath.handleSceneCommand(context.player(), GalathEntity.SceneCommand.byId(payload.commandId()));
				}
			})
		);

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			GalathEntity.endSceneForDisconnect(handler.player)
		);
	}
}
