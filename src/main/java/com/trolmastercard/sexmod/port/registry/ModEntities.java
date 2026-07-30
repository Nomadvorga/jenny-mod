package com.trolmastercard.sexmod.port.registry;

import com.trolmastercard.sexmod.port.JennyPort;
import com.trolmastercard.sexmod.port.entity.GalathEntity;
import com.trolmastercard.sexmod.port.entity.JennyEntity;
import com.trolmastercard.sexmod.port.entity.ManglelieEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;

public final class ModEntities {
	private static final RegistryKey<EntityType<?>> JENNY_KEY =
		RegistryKey.of(RegistryKeys.ENTITY_TYPE, JennyPort.id("jenny"));
	private static final RegistryKey<EntityType<?>> GALATH_KEY =
		RegistryKey.of(RegistryKeys.ENTITY_TYPE, JennyPort.id("galath"));
	private static final RegistryKey<EntityType<?>> MANGLELIE_KEY =
		RegistryKey.of(RegistryKeys.ENTITY_TYPE, JennyPort.id("manglelie"));

	public static final EntityType<JennyEntity> JENNY = Registry.register(
		Registries.ENTITY_TYPE,
		JENNY_KEY,
		EntityType.Builder.create(JennyEntity::new, SpawnGroup.CREATURE)
			.dimensions(0.6f, 1.95f)
			.eyeHeight(1.75f)
			.maxTrackingRange(10)
			.build(JENNY_KEY)
	);
	public static final EntityType<GalathEntity> GALATH = Registry.register(
		Registries.ENTITY_TYPE,
		GALATH_KEY,
		EntityType.Builder.create(GalathEntity::new, SpawnGroup.CREATURE)
			.dimensions(0.75f, 2.25f)
			.eyeHeight(2.0f)
			.maxTrackingRange(12)
			.build(GALATH_KEY)
	);
	public static final EntityType<ManglelieEntity> MANGLELIE = Registry.register(
		Registries.ENTITY_TYPE,
		MANGLELIE_KEY,
		EntityType.Builder.create(ManglelieEntity::new, SpawnGroup.CREATURE)
			.dimensions(0.58f, 1.72f)
			.eyeHeight(1.52f)
			.maxTrackingRange(10)
			.build(MANGLELIE_KEY)
	);

	private ModEntities() {
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(JENNY, JennyEntity.createJennyAttributes());
		FabricDefaultAttributeRegistry.register(GALATH, GalathEntity.createGalathAttributes());
		FabricDefaultAttributeRegistry.register(MANGLELIE, ManglelieEntity.createManglelieAttributes());
	}
}
