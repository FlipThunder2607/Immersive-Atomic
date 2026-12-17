package immersiveatomic.common.gui;

import immersiveatomic.common.INContent;
import immersiveatomic.common.block.TileIndustrialDryer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.items.SlotItemHandler;

/**
 * Interface of the Industrial Dryer, in the interface standard (01/11), 270 x 239: the wet concentrate over its feed
 * valve, the drying chamber, the scrubber and the condenser, the yellowcake's box beside the discharge; along the bottom
 * the drum conveyor (empty drums in, the drum being filled under the yellowcake's chute, the full drum out); the
 * condensate column at the right; IE's inventory panel centred under it. The condensate tank, energy, the batch (step,
 * ticks), state and redstone mode go to the client as window properties (all below 32767). The hammer on the redstone
 * port inverts the mode (no button).
 */
public class ContainerIndustrialDryer extends Container
{
	public static final int WIDTH = 270, HEIGHT = 239, INV_X = 55, INV_Y = 157;
	/** Slot positions (top-left of the 16x16 item), shared with the GUI; in TileIndustrialDryer's slot order. */
	public static final int[][] SLOT_XY = {
			{46, 8},    // wet concentrate, over the funnel and the feed valve
			{155, 73},  // yellowcake, in its box beside the discharge
			{222, 39},  // empty container in, over the condensate tank
			{222, 119}, // condensate container out, under it
			{32, 119},  // empty drums, at the conveyor's start
			{155, 119}, // the drum being filled, under the yellowcake's chute
			{188, 119}, // the full drum, at the conveyor's end
	};
	public static final int BUTTON_REDSTONE = 0;

	final TileIndustrialDryer tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank condensate = new FluidTank(TileIndustrialDryer.CONDENSATE_CAPACITY);
	public int energy, phase, phaseTicks, state, fines;
	public boolean redstoneInverted;
	final int[] sent = {-1, -1, -1, -1, -1, -1, -1};

	public ContainerIndustrialDryer(InventoryPlayer playerInv, TileIndustrialDryer tile)
	{
		this.tile = tile;
		for(int i = 0; i < SLOT_XY.length; i++)
			addSlotToContainer(new SlotItemHandler(tile.getInventory(), i, SLOT_XY[i][0], SLOT_XY[i][1]));
		for(int i = 0; i < 3; i++)
			for(int j = 0; j < 9; j++)
				addSlotToContainer(new Slot(playerInv, j + i * 9 + 9, INV_X + j * 18, INV_Y + i * 18));
		for(int i = 0; i < 9; i++)
			addSlotToContainer(new Slot(playerInv, i, INV_X + i * 18, INV_Y + 58));
		read();
	}

	/** Server side: mirror the tile into the client copies, so the same fields can be read on both sides. */
	void read()
	{
		int[] v = tile.guiValues();
		for(int i = 0; i < v.length; i++)
			updateProgressBar(i, v[i]);
	}

	@Override
	public void detectAndSendChanges()
	{
		super.detectAndSendChanges();
		int[] v = tile.guiValues();
		for(int i = 0; i < v.length; i++)
			if(v[i] != sent[i])
			{
				for(IContainerListener l : listeners)
					l.sendWindowProperty(this, i, v[i]);
				sent[i] = v[i];
			}
		read();
	}

	@Override
	public void updateProgressBar(int id, int data)
	{
		switch(id)
		{
			case 0: condensate.setFluid(data > 0 ? new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, data) : null); break;
			case 1: energy = data; break;
			case 2: phase = data; break;
			case 3: phaseTicks = data; break;
			case 4: state = data; break;
			case 5: redstoneInverted = data != 0; break;
			case 6: fines = data; break;
		}
	}

	/** The redstone mode button comes back through the vanilla "enchant" button packet. */
	@Override
	public boolean enchantItem(EntityPlayer player, int id)
	{
		if(id != BUTTON_REDSTONE)
			return false;
		tile.toggleRedstone();
		return true;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return !tile.isInvalid() && tile.getWorld().getTileEntity(tile.getPos()) == tile
				&& player.getDistanceSq(tile.getPos().getX() + .5, tile.getPos().getY() + .5, tile.getPos().getZ() + .5) <= 100;
	}

	/** Shift click: machine to player; player to the first machine slot that takes the item. */
	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index)
	{
		Slot slot = inventorySlots.get(index);
		if(slot == null || !slot.getHasStack())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getStack();
		ItemStack copy = stack.copy();
		int machine = SLOT_XY.length;
		if(index < machine)
		{
			if(!mergeItemStack(stack, machine, inventorySlots.size(), true))
				return ItemStack.EMPTY;
		}
		else
		{
			// Slot by slot: mergeItemStack would also top up an output slot holding the same item (filled buckets)
			boolean moved = false;
			for(int i = 0; i < machine && !stack.isEmpty(); i++)
				if(inventorySlots.get(i).isItemValid(stack))
					moved |= mergeItemStack(stack, i, i + 1, false);
			if(!moved)
				return ItemStack.EMPTY;
		}
		if(stack.isEmpty())
			slot.putStack(ItemStack.EMPTY);
		else
			slot.onSlotChanged();
		if(stack.getCount() == copy.getCount())
			return ItemStack.EMPTY;
		slot.onTake(player, stack);
		return copy;
	}
}
