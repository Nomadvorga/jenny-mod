package com.trolmastercard.sexmod.port.network;

import com.trolmastercard.sexmod.port.JennyPort;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public final class GalathPayloads {
	private GalathPayloads() {
	}

	public record OpenMenu(int entityId) implements CustomPayload {
		public static final Id<OpenMenu> ID = new Id<>(JennyPort.id("open_galath_menu"));
		public static final PacketCodec<RegistryByteBuf, OpenMenu> CODEC =
			PacketCodec.tuple(PacketCodecs.VAR_INT, OpenMenu::entityId, OpenMenu::new);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public record SelectAction(int entityId, int actionId) implements CustomPayload {
		public static final Id<SelectAction> ID = new Id<>(JennyPort.id("select_galath_action"));
		public static final PacketCodec<RegistryByteBuf, SelectAction> CODEC = PacketCodec.tuple(
			PacketCodecs.VAR_INT,
			SelectAction::entityId,
			PacketCodecs.VAR_INT,
			SelectAction::actionId,
			SelectAction::new
		);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public record OpenSceneControls(int entityId) implements CustomPayload {
		public static final Id<OpenSceneControls> ID = new Id<>(JennyPort.id("open_galath_scene_controls"));
		public static final PacketCodec<RegistryByteBuf, OpenSceneControls> CODEC =
			PacketCodec.tuple(PacketCodecs.VAR_INT, OpenSceneControls::entityId, OpenSceneControls::new);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public record CloseSceneControls(int entityId) implements CustomPayload {
		public static final Id<CloseSceneControls> ID = new Id<>(JennyPort.id("close_galath_scene_controls"));
		public static final PacketCodec<RegistryByteBuf, CloseSceneControls> CODEC =
			PacketCodec.tuple(PacketCodecs.VAR_INT, CloseSceneControls::entityId, CloseSceneControls::new);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public record SceneCommand(int entityId, int commandId) implements CustomPayload {
		public static final Id<SceneCommand> ID = new Id<>(JennyPort.id("galath_scene_command"));
		public static final PacketCodec<RegistryByteBuf, SceneCommand> CODEC = PacketCodec.tuple(
			PacketCodecs.VAR_INT,
			SceneCommand::entityId,
			PacketCodecs.VAR_INT,
			SceneCommand::commandId,
			SceneCommand::new
		);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}
}
