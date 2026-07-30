package com.trolmastercard.sexmod.port.network;

import com.trolmastercard.sexmod.port.JennyPort;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public final class JennyPayloads {
	private JennyPayloads() {
	}

	public record OpenMenu(int entityId) implements CustomPayload {
		public static final Id<OpenMenu> ID = new Id<>(JennyPort.id("open_jenny_menu"));
		public static final PacketCodec<RegistryByteBuf, OpenMenu> CODEC =
			PacketCodec.tuple(PacketCodecs.VAR_INT, OpenMenu::entityId, OpenMenu::new);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public record SelectAction(int entityId, int actionId) implements CustomPayload {
		public static final Id<SelectAction> ID = new Id<>(JennyPort.id("select_jenny_action"));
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
		public static final Id<OpenSceneControls> ID =
			new Id<>(JennyPort.id("open_jenny_scene_controls"));
		public static final PacketCodec<RegistryByteBuf, OpenSceneControls> CODEC =
			PacketCodec.tuple(PacketCodecs.VAR_INT, OpenSceneControls::entityId, OpenSceneControls::new);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public record CloseSceneControls(int entityId) implements CustomPayload {
		public static final Id<CloseSceneControls> ID =
			new Id<>(JennyPort.id("close_jenny_scene_controls"));
		public static final PacketCodec<RegistryByteBuf, CloseSceneControls> CODEC =
			PacketCodec.tuple(PacketCodecs.VAR_INT, CloseSceneControls::entityId, CloseSceneControls::new);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public record CameraTransition(
		double x,
		double y,
		double z,
		float yaw,
		float pitch,
		int durationTicks
	) implements CustomPayload {
		public static final Id<CameraTransition> ID =
			new Id<>(JennyPort.id("jenny_camera_transition"));
		public static final PacketCodec<RegistryByteBuf, CameraTransition> CODEC = PacketCodec.tuple(
			PacketCodecs.DOUBLE,
			CameraTransition::x,
			PacketCodecs.DOUBLE,
			CameraTransition::y,
			PacketCodecs.DOUBLE,
			CameraTransition::z,
			PacketCodecs.FLOAT,
			CameraTransition::yaw,
			PacketCodecs.FLOAT,
			CameraTransition::pitch,
			PacketCodecs.VAR_INT,
			CameraTransition::durationTicks,
			CameraTransition::new
		);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public record SceneCommand(int entityId, int commandId) implements CustomPayload {
		public static final Id<SceneCommand> ID = new Id<>(JennyPort.id("jenny_scene_command"));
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
