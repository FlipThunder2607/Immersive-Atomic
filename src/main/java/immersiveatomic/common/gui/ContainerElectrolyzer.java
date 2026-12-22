package immersiveatomic.common.gui;

import immersiveatomic.common.INContent;
import immersiveatomic.common.INPlantFluids;
import immersiveatomic.common.block.TileElectrolyzer;
import immersiveatomic.common.block.TileMachinePart;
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
 * Interface of the Electrolyzer (GuiElectrolyzer): the tanks, the insulating oil, energy, the cycle's progress, state,
 * redstone mode and the oxygen valve's venting go to the client as window properties (all below 32767). The hammer on the redstone port inverts the mode (no button).
 */
public class ContainerElectrolyzer extends Container
{
	/** The interface standard (05/12/2026, GuiStandard): 176 x 176, our inventory at (8, 94). A line-2 machine: pipes
	 * only, no container slots (the tile keeps its 6 in the save; anything left in them drops when it is broken). */
	public static final int WIDTH = 176, HEIGHT = 176, INV_X = 8, INV_Y = 94;
	public static final int[][] SLOT_XY = {};
	/** The tile's slot behind each SLOT_XY. */
	public static final int[] SLOT_IDS = {};
	public static final int BUTTON_REDSTONE = 0;

	final TileElectrolyzer tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank water = new FluidTank(TileElectrolyzer.WATER_CAPACITY);
	public final FluidTank h2 = new FluidTank(TileElectrolyzer.H2_CAPACITY);
	public final FluidTank o2 = new FluidTank(TileElectrolyzer.O2_CAPACITY);
	public final FluidTank heavyWater = new FluidTank(TileElectrolyzer.HEAVY_WATER_CAPACITY);
	public final FluidTank oil = new FluidTank(TileElectrolyzer.OIL_CAPACITY);
	public int energy, progress, state, venting, waterAmount;
	public boolean redstoneInverted, steam;
	final int[] sent = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1};

	public ContainerElectrolyzer(InventoryPlayer playerInv, TileElectrolyzer tile)
	{
		this.tile = tile;
		for(int i = 0; i < SLOT_XY.length; i++)
			addSlotToContainer(new SlotItemHandler(tile.getInventory(), SLOT_IDS[i], SLOT_XY[i][0], SLOT_XY[i][1]));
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
			case 0: waterAmount = data; break;
			case 1: steam = data != 0; break;
			case 2: h2.setFluid(data > 0 ? new FluidStack(INContent.fluidHydrogen, data) : null); break;
			case 3: o2.setFluid(data > 0 ? new FluidStack(INContent.fluidOxygen, data) : null); break;
			case 4: energy = data; break;
			case 5: progress = data; break;
			case 6: state = data; break;
			case 7: redstoneInverted = data != 0; break;
			case 8: venting = data; break;
			case 9: oil.setFluid(data > 0 ? new FluidStack(INPlantFluids.insulatingOil, data) : null); break;
			case 10: heavyWater.setFluid(data > 0 ? new FluidStack(INPlantFluids.heavyWater, data) : null); break;
		}
		net.minecraftforge.fluids.Fluid f = steam ? INContent.fluidSteam : net.minecraftforge.fluids.FluidRegistry.WATER;
		water.setFluid(waterAmount > 0 ? new FluidStack(f, waterAmount) : null);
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
		return TileMachinePart.canUse(tile, player, 9);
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
