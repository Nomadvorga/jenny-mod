package com.trolmastercard.sexmod.port.mixin.client;

import com.trolmastercard.sexmod.port.client.hud.JennyPaymentLock;
import com.trolmastercard.sexmod.port.client.hud.JennySceneHud;
import com.trolmastercard.sexmod.port.entity.JennyEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
	@Inject(
		method = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;"
			+ "Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;"
			+ "Lnet/minecraft/client/network/ClientPlayerEntity;I)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void sexmod$hideHeldItemsDuringScene(
		float tickDelta,
		MatrixStack matrices,
		VertexConsumerProvider.Immediate vertexConsumers,
		ClientPlayerEntity player,
		int light,
		CallbackInfo callback
	) {
		if (JennySceneHud.isActive()) {
			callback.cancel();
		}
	}

	@Inject(
		method = "renderFirstPersonItem",
		at = @At("HEAD"),
		cancellable = true
	)
	private void sexmod$hideVanillaPaymentHands(
		AbstractClientPlayerEntity player,
		float tickDelta,
		float pitch,
		Hand hand,
		float swingProgress,
		ItemStack item,
		float equipProgress,
		MatrixStack matrices,
		VertexConsumerProvider vertexConsumers,
		int light,
		CallbackInfo callback
	) {
		JennyEntity jenny = sexmod$getLocalJennyPayment();

		if (jenny == null) {
			return;
		}

		callback.cancel();
	}

	private static JennyEntity sexmod$getLocalJennyPayment() {
		MinecraftClient client = MinecraftClient.getInstance();

		if (client.player == null || client.world == null) {
			return null;
		}

		if (JennyPaymentLock.isActive()) {
			net.minecraft.entity.Entity entity =
				client.world.getEntityById(JennyPaymentLock.getEntityId());

			if (entity instanceof JennyEntity jenny
				&& jenny.getActionState() == JennyEntity.ActionState.PAYMENT) {
				return jenny;
			}
		}

		return client.world.getEntitiesByClass(
			JennyEntity.class,
			client.player.getBoundingBox().expand(64.0),
			jenny -> jenny.getActionState() == JennyEntity.ActionState.PAYMENT
				&& jenny.getOwner() == client.player
		).stream().findFirst().orElse(null);
	}
}
