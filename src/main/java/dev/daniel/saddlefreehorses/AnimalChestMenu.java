package dev.daniel.saddlefreehorses;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A 15-slot (3 x {@link AnimalChest#COLUMNS}) chest menu for cow/sheep/pig, laid out like a chested
 * donkey's storage. The slot layout mirrors vanilla's {@code HorseInventoryMenu} storage grid so the
 * reused horse GUI texture lines up.
 */
public class AnimalChestMenu extends AbstractContainerMenu {
	private final Container container;

	/** Client-side factory: the real contents arrive via vanilla slot syncing. */
	public AnimalChestMenu(int id, Inventory playerInventory) {
		this(id, playerInventory, new SimpleContainer(AnimalChest.SLOTS));
	}

	/** Server-side: backed by the animal's real storage. */
	public AnimalChestMenu(int id, Inventory playerInventory, Container container) {
		super(ModMenus.ANIMAL_CHEST, id);
		checkContainerSize(container, AnimalChest.SLOTS);
		this.container = container;
		container.startOpen(playerInventory.player);

		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < AnimalChest.COLUMNS; col++) {
				this.addSlot(new Slot(container, col + row * AnimalChest.COLUMNS, 80 + col * 18, 18 + row * 18));
			}
		}

		this.addStandardInventorySlots(playerInventory, 8, 84);
	}

	@Override
	public boolean stillValid(Player player) {
		return this.container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		ItemStack result = ItemStack.EMPTY;
		Slot slot = this.slots.get(index);
		if (slot != null && slot.hasItem()) {
			ItemStack stack = slot.getItem();
			result = stack.copy();
			int containerSlots = this.container.getContainerSize();
			if (index < containerSlots) {
				if (!this.moveItemStackTo(stack, containerSlots, this.slots.size(), true)) {
					return ItemStack.EMPTY;
				}
			} else if (!this.moveItemStackTo(stack, 0, containerSlots, false)) {
				return ItemStack.EMPTY;
			}

			if (stack.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}
		}

		return result;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		this.container.stopOpen(player);
	}
}
