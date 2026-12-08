package immersiveatomic.common.gui;

import immersiveatomic.common.INContent;
import immersiveatomic.common.block.TileChemicalProcessor;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.items.SlotItemHandler;

/**
 * Interface of the Chemical Processing Unit (THE standard, 08/12/2026), 176 x 176: the two solids' slots one over the
 * other, the water and recycled liquor tanks, the arrow, the slurry tank and the energy, over our own inventory.
 * Liquids only go through the ports. The tanks and the energy go to the client as window properties (all below 32767).
 */
public class ContainerChemicalProcessor extends Container
{
	public static final int WIDTH = 176, HEIGHT = 176, INV_X = 8, INV_Y = 94;
	/** The solids' slots (top-left of the 16x16 item), shared with the GUI: the powder, the reagent under it. */
	public static final int[][] SLOT_XY = {{17, 20}, {17, 51}};

	final TileChemicalProcessor tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank water = new FluidTank(TileChemicalProcessor.TANK_CAPACITY);
	public final FluidTank slurry = new FluidTank(TileChemicalProcessor.TANK_CAPACITY);
	public final FluidTank recycled = new FluidTank(TileChemicalProcessor.TANK_CAPACITY);
	public int energy;
	final int[] got = new int[7], sent = {-1, -1, -1, -1, -1, -1, -1};

	public ContainerChemicalProcessor(InventoryPlayer playerInv, TileChemicalProcessor tile)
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

	/** Each tank's amount and which fluid it is, then the energy. */
	int[] values()
	{
		return new int[]{tile.getWater(), tile.holdsAcid() ? 1 : 0, tile.getRecycled(), tile.getRecycledType(), tile.getSlurry(), tile.getOutputMaterial(), tile.getEnergy()};
	}

	/** Server side: mirror the tile into the client copies, so the same fields can be read on both sides. */
	void read()
	{
		int[] v = values();
		for(int i = 0; i < v.length; i++)
			updateProgressBar(i, v[i]);
	}

	@Override
	public void detectAndSendChanges()
	{
		super.detectAndSendChanges();
		int[] v = values();
		for(int i = 0; i < v.length; i++)
			if(v[i] != sent[i])
			{
				for(IContainerListener l : listeners)
					l.sendWindowProperty(this, i, v[i]);
				sent[i] = v[i];
			}
		read();
	}

	static FluidStack stack(Fluid fluid, int amount)
	{
		return amount > 0 && fluid != null ? new FluidStack(fluid, amount) : null;
	}

	@Override
	public void updateProgressBar(int id, int data)
	{
		got[id] = data;
		switch(id / 2)
		{
			case 0: water.setFluid(stack(got[1] != 0 ? INContent.fluidHydrofluoricAcid : FluidRegistry.WATER, got[0])); break;
			case 1: recycled.setFluid(stack(got[3] == 2 ? INContent.fluidDepletedEffluent : got[3] == 3 ? INContent.fluidCondensate : INContent.fluidEffluent, got[2])); break;
			case 2: slurry.setFluid(stack(TileChemicalProcessor.outputOf(got[5]), got[4])); break;
			default: energy = data;
		}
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
			// Slot by slot: mergeItemStack would also top up an output slot holding the same item (empty buckets)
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
