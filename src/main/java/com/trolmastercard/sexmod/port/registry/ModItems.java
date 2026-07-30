package com.trolmastercard.sexmod.port.registry;

import com.trolmastercard.sexmod.port.JennyPort;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;

public final class ModItems {
	private static final RegistryKey<Item> JENNY_SPAWN_EGG_KEY =
		RegistryKey.of(RegistryKeys.ITEM, JennyPort.id("jenny_spawn_egg"));
	private static final RegistryKey<Item> GALATH_SPAWN_EGG_KEY =
		RegistryKey.of(RegistryKeys.ITEM, JennyPort.id("galath_spawn_egg"));
	private static final RegistryKey<Item> MANGLELIE_SPAWN_EGG_KEY =
		RegistryKey.of(RegistryKeys.ITEM, JennyPort.id("manglelie_spawn_egg"));

	public static final Item JENNY_SPAWN_EGG = Registry.register(
		Registries.ITEM,
		JENNY_SPAWN_EGG_KEY,
		new SpawnEggItem(
			ModEntities.JENNY,
			new Item.Settings().registryKey(JENNY_SPAWN_EGG_KEY)
		)
	);
	public static final Item GALATH_SPAWN_EGG = Registry.register(
		Registries.ITEM,
		GALATH_SPAWN_EGG_KEY,
		new SpawnEggItem(
			ModEntities.GALATH,
			new Item.Settings().registryKey(GALATH_SPAWN_EGG_KEY)
		)
	);
	public static final Item MANGLELIE_SPAWN_EGG = Registry.register(
		Registries.ITEM,
		MANGLELIE_SPAWN_EGG_KEY,
		new SpawnEggItem(
			ModEntities.MANGLELIE,
			new Item.Settings().registryKey(MANGLELIE_SPAWN_EGG_KEY)
		)
	);

	public static final ItemGroup JENNY_GROUP = Registry.register(
		Registries.ITEM_GROUP,
		JennyPort.id("jenny"),
		FabricItemGroup.builder()
			.icon(() -> new ItemStack(JENNY_SPAWN_EGG))
			.displayName(Text.translatable("itemGroup.sexmod.jenny"))
			.entries((context, entries) -> {
				entries.add(JENNY_SPAWN_EGG);
				entries.add(GALATH_SPAWN_EGG);
				entries.add(MANGLELIE_SPAWN_EGG);
			})
			.build()
	);

	private ModItems() {
	}

	public static void initialize() {
		// Loading this class performs the registry work.
	}
}
