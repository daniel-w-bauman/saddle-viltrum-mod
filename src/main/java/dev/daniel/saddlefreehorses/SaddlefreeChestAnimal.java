package dev.daniel.saddlefreehorses;

import net.minecraft.world.SimpleContainer;

/**
 * Implemented (via mixin) by non-horse animals this mod can fit with a chest (cow, sheep, pig).
 * Horses reuse vanilla's own {@code AbstractHorse} inventory instead, so they do not go through this.
 */
public interface SaddlefreeChestAnimal {
	boolean saddlefreeHorses$hasChest();

	void saddlefreeHorses$setHasChest(boolean hasChest);

	/**
	 * The backing 15-slot storage. Lazily created; never null once accessed.
	 */
	SimpleContainer saddlefreeHorses$getChestInventory();
}
