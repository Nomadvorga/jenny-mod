package com.trolmastercard.sexmod.port.mixin.client;

import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface CameraAccessor {
	@Invoker("setPos")
	void sexmod$setPos(double x, double y, double z);

	@Invoker("setRotation")
	void sexmod$setRotation(float yaw, float pitch);
}
