package dev.daniel.saddlefreehorses;

import dev.daniel.saddlefreehorses.entity.IronColossusAberrationEntity;
import dev.daniel.saddlefreehorses.entity.PrimevalTyrantEntity;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

public final class ModEntities {
	private static final ResourceLocation IRON_COLOSSUS_ABERRATION_ID = id("iron_colossus_aberration");
	private static final ResourceLocation PRIMEVAL_TYRANT_ID = id("primeval_tyrant");
	private static final ResourceKey<EntityType<?>> IRON_COLOSSUS_ABERRATION_KEY = ResourceKey.create(Registries.ENTITY_TYPE, IRON_COLOSSUS_ABERRATION_ID);
	private static final ResourceKey<EntityType<?>> PRIMEVAL_TYRANT_KEY = ResourceKey.create(Registries.ENTITY_TYPE, PRIMEVAL_TYRANT_ID);
	private static final ResourceKey<Item> IRON_COLOSSUS_ABERRATION_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, id("iron_colossus_aberration_spawn_egg"));
	private static final ResourceKey<Item> PRIMEVAL_TYRANT_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, id("primeval_tyrant_spawn_egg"));

	public static final EntityType<IronColossusAberrationEntity> IRON_COLOSSUS_ABERRATION = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		IRON_COLOSSUS_ABERRATION_KEY,
		EntityType.Builder.of(IronColossusAberrationEntity::new, MobCategory.MONSTER)
			.sized(9.5F, 18.25F)
			.eyeHeight(15.5F)
			.clientTrackingRange(24)
			.updateInterval(2)
			.noLootTable()
			.notInPeaceful()
			.build(IRON_COLOSSUS_ABERRATION_KEY)
	);

	public static final Item IRON_COLOSSUS_ABERRATION_SPAWN_EGG = Registry.register(
		BuiltInRegistries.ITEM,
		IRON_COLOSSUS_ABERRATION_SPAWN_EGG_KEY,
		new SpawnEggItem(new Item.Properties()
			.spawnEgg(IRON_COLOSSUS_ABERRATION)
			.setId(IRON_COLOSSUS_ABERRATION_SPAWN_EGG_KEY))
	);

	public static final EntityType<PrimevalTyrantEntity> PRIMEVAL_TYRANT = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		PRIMEVAL_TYRANT_KEY,
		EntityType.Builder.of(PrimevalTyrantEntity::new, MobCategory.MONSTER)
			// Long rather than tall: the model runs ~18.7 blocks nose to tail, most of
			// which is neck and counterbalancing tail sticking out past the hitbox.
			.sized(8.0F, 9.0F)
			.eyeHeight(8.1F)
			.clientTrackingRange(24)
			.updateInterval(2)
			.noLootTable()
			.notInPeaceful()
			.build(PRIMEVAL_TYRANT_KEY)
	);

	public static final Item PRIMEVAL_TYRANT_SPAWN_EGG = Registry.register(
		BuiltInRegistries.ITEM,
		PRIMEVAL_TYRANT_SPAWN_EGG_KEY,
		new SpawnEggItem(new Item.Properties()
			.spawnEgg(PRIMEVAL_TYRANT)
			.setId(PRIMEVAL_TYRANT_SPAWN_EGG_KEY))
	);

	private ModEntities() {
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(IRON_COLOSSUS_ABERRATION, IronColossusAberrationEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(PRIMEVAL_TYRANT, PrimevalTyrantEntity.createAttributes());
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> {
			entries.accept(IRON_COLOSSUS_ABERRATION_SPAWN_EGG);
			entries.accept(PRIMEVAL_TYRANT_SPAWN_EGG);
		});
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(SaddlefreeHorses.MOD_ID, path);
	}
}
