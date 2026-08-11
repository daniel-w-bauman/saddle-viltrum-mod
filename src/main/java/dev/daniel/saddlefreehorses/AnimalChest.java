package dev.daniel.saddlefreehorses;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Shared chest-storage helpers for the animals this mod fits with a chest but that have no vanilla
 * inventory of their own (cow, sheep, pig, goat, camel, and similar common mounts). Kept in one
 * place so the mixins stay thin and the save/load format lives next to the slot-count constants.
 *
 * <p>Plain horses get their chest through vanilla's own {@code AbstractHorse} inventory instead, so
 * they do not use this class. Donkeys, mules and llamas already support chests in vanilla.
 */
public final class AnimalChest {
	/** Storage columns, matching a vanilla donkey (3 rows). */
	public static final int COLUMNS = 5;
	/** Total slots (3 rows x {@link #COLUMNS}), i.e. 15 — same as a chested donkey. */
	public static final int SLOTS = COLUMNS * 3;

	private static final String CHEST_KEY = "SaddlefreeChest";
	private static final String ITEMS_KEY = "SaddlefreeChestItems";

	private AnimalChest() {
	}

	/**
	 * Animals that can be fitted with this mod's custom chest: the mod's common mounts except the
	 * llamas, which already carry chests in vanilla.
	 */
	public static boolean canCarryChest(Entity entity) {
		return RideableAnimals.canMountCommonAnimal(entity)
			&& entity.getType() != EntityType.LLAMA
			&& entity.getType() != EntityType.TRADER_LLAMA;
	}

	public static void playChestEquipSound(Animal animal) {
		animal.playSound(SoundEvents.DONKEY_CHEST, 1.0F, (animal.getRandom().nextFloat() - animal.getRandom().nextFloat()) * 0.2F + 1.0F);
	}

	/**
	 * Opens the chest screen for {@code player}, backed by {@code container}. Server-side only.
	 */
	public static void openChestMenu(Animal animal, SimpleContainer container, Player player) {
		player.openMenu(new SimpleMenuProvider(
			(id, playerInventory, ignored) -> new AnimalChestMenu(id, playerInventory, container),
			animal.getDisplayName()
		));
	}

	public static void save(ValueOutput output, boolean hasChest, SimpleContainer container) {
		if (!hasChest) {
			return;
		}

		output.putBoolean(CHEST_KEY, true);
		ValueOutput.TypedOutputList<ItemStackWithSlot> items = output.list(ITEMS_KEY, ItemStackWithSlot.CODEC);
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (!stack.isEmpty()) {
				items.add(new ItemStackWithSlot(slot, stack));
			}
		}
	}

	public static boolean readHasChest(ValueInput input) {
		return input.getBooleanOr(CHEST_KEY, false);
	}

	public static void loadItems(ValueInput input, SimpleContainer container) {
		for (ItemStackWithSlot item : input.listOrEmpty(ITEMS_KEY, ItemStackWithSlot.CODEC)) {
			if (item.isValidInContainer(container.getContainerSize())) {
				container.setItem(item.slot(), item.stack());
			}
		}
	}
}
