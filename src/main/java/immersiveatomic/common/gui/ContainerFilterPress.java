package immersiveatomic.common.gui;

import immersiveatomic.common.INContent;
import immersiveatomic.common.INPlantFluids;
import immersiveatomic.common.block.TileFilterPress;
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
 * Interface of the Filtration Unit in THE standard (14/12/2026, GuiFilterPress): wash water and hydraulic wells | slurry |
 * arrow | crude solution, chemical effluent, the residue slot | energy, over our own inventory. Pipes only; the cloths
 * go in and out through their port, not here. The tanks, energy, state, redstone mode and the fluids' kinds go to the
 * client as window properties (all below 32767).
 */
public class ContainerFilterPress extends Container
{
	public static final int WIDTH = 176, HEIGHT = 176, INV_X = 8, INV_Y = 94;
	/** The residue slot's item (top-left of the 16x16), inside its frame at x 132, y 33. */
	public static final int RESIDUE_X = 134, RESIDUE_Y = 35;

	final TileFilterPress tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank storage = new FluidTank(TileFilterPress.TANK_CAPACITY);
	public final FluidTank solution = new FluidTank(TileFilterPress.TANK_CAPACITY);
	public final FluidTank effluent = new FluidTank(TileFilterPress.SUPPLY_CAPACITY);
	public final FluidTank wash = new FluidTank(TileFilterPress.SUPPLY_CAPACITY);
	public final FluidTank hydraulic = new FluidTank(TileFilterPress.SUPPLY_CAPACITY);
	public int energy, state;
	/** TileFilterPress.getKinds(): which tanks hold sludge and water instead of slurry and crude solution; 16 = hydraulic oil. */
	public int kinds;
	public boolean redstoneInverted;
	final int[] amounts = new int[5];
	final int[] sent = {-1, -1, -1, -1, -1, -1, -1, -1, -1};

	public ContainerFilterPress(InventoryPlayer playerInv, TileFilterPress tile)
	{
		this.tile = tile;
		addSlotToContainer(new SlotItemHandler(tile.getInventory(), TileFilterPress.SLOT_RESIDUE, RESIDUE_X, RESIDUE_Y));
		for(int i = 0; i < 3; i++)
			for(int j = 0; j < 9; j++)
				addSlotToContainer(new Slot(playerInv, j + i * 9 + 9, INV_X + j * 18, INV_Y + i * 18));
		for(int i = 0; i < 9; i++)
			addSlotToContainer(new Slot(playerInv, i, INV_X + i * 18, INV_Y + 58));
		read();
	}

	int[] values()
	{
		return new int[]{tile.getStorage(), tile.getSolution(), tile.getEffluent(), tile.getWash(), tile.getHydraulic(),
				tile.getEnergy(), tile.getState(), tile.isRedstoneInverted() ? 1 : 0, tile.getKinds() | (tile.isHydraulicOil() ? 16 : 0)};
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

	static void set(FluidTank tank, Fluid fluid, int amount)
	{
		tank.setFluid(amount > 0 && fluid != null ? new FluidStack(fluid, amount) : null);
	}

	/** The tanks again, with the fluids the kinds say (the kinds may come before or after the amounts). */
	void refill()
	{
		set(storage, (kinds & 1) != 0 ? INContent.fluidSludge : INContent.fluidSlurry, amounts[0]);
		set(solution, (kinds & 8) != 0 ? FluidRegistry.WATER : INContent.fluidCrudeSolution, amounts[1]);
		set(effluent, INContent.fluidEffluent, amounts[2]);
		set(wash, immersiveatomic.common.INContent.fluidStrippingSolution, amounts[3]);
		set(hydraulic, (kinds & 16) != 0 ? INPlantFluids.hydraulicOil : FluidRegistry.WATER, amounts[4]);
	}

	@Override
	public void updateProgressBar(int id, int data)
	{
		if(id < amounts.length)
			amounts[id] = data;
		else if(id == 5)
			energy = data;
		else if(id == 6)
			state = data;
		else if(id == 7)
			redstoneInverted = data != 0;
		else if(id == 8)
			kinds = data;
		refill();
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return !tile.isInvalid() && tile.getWorld().getTileEntity(tile.getPos()) == tile
				&& player.getDistanceSq(tile.getPos().getX() + .5, tile.getPos().getY() + .5, tile.getPos().getZ() + .5) <= 100;
	}

	/** Shift click: the residue to the player; nothing goes from the player into the machine (pipes and ports only). */
	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index)
	{
		Slot slot = inventorySlots.get(index);
		if(index != 0 || slot == null || !slot.getHasStack())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getStack();
		ItemStack copy = stack.copy();
		if(!mergeItemStack(stack, 1, inventorySlots.size(), true))
			return ItemStack.EMPTY;
		if(stack.isEmpty())
			slot.putStack(ItemStack.EMPTY);
		else
			slot.onSlotChanged();
		slot.onTake(player, stack);
		return copy;
	}
}
