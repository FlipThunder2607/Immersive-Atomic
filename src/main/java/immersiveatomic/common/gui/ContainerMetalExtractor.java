package immersiveatomic.common.gui;

import immersiveatomic.common.INContent;
import immersiveatomic.common.block.TileMetalExtractor;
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
 * Interface of the Metal Extractor in THE standard (17/12/2026, gui_padrao.py metal_extractor, GuiMetalExtractor): the
 * insulating oil's well | effluent (the vat) | arrow | depleted effluent, the deposit slot | energy, over our own
 * inventory. Pipes only, no buckets; the six plates go in and out through their own port and show on the model.
 * Vat, depleted tank, oil, energy, step, state and redstone mode go to the client as window properties (below 32767).
 */
public class ContainerMetalExtractor extends Container
{
	public static final int WIDTH = 176, HEIGHT = 176, INV_X = 8, INV_Y = 94;
	/** The deposit slot's item (top-left of the 16x16), inside its frame at x 116, y 33. */
	public static final int DEPOSIT_X = 118, DEPOSIT_Y = 35;

	final TileMetalExtractor tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank vat = new FluidTank(TileMetalExtractor.BATCH);
	public final FluidTank depleted = new FluidTank(TileMetalExtractor.DEPLETED_CAPACITY);
	public final FluidTank oil = new FluidTank(TileMetalExtractor.OIL_CAPACITY);
	public int energy, phase, phaseTicks, state;
	/** The cleaning's tick count, -1 with the platform down; whether it moved this tick. */
	public int collect = -1;
	public boolean vatDepleted, redstoneInverted, collecting;
	final int[] sent = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1};

	public ContainerMetalExtractor(InventoryPlayer playerInv, TileMetalExtractor tile)
	{
		this.tile = tile;
		addSlotToContainer(new SlotItemHandler(tile.getInventory(), TileMetalExtractor.SLOT_DEPOSIT, DEPOSIT_X, DEPOSIT_Y));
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
			case 0: vat.setFluid(data > 0 ? new FluidStack(vatDepleted ? INContent.fluidDepletedEffluent : INContent.fluidEffluent, data) : null); break;
			case 1:
				vatDepleted = data != 0;
				if(vat.getFluidAmount() > 0)
					vat.setFluid(new FluidStack(vatDepleted ? INContent.fluidDepletedEffluent : INContent.fluidEffluent, vat.getFluidAmount()));
				break;
			case 2: depleted.setFluid(data > 0 ? new FluidStack(INContent.fluidDepletedEffluent, data) : null); break;
			case 3: energy = data; break;
			case 4: phase = data; break;
			case 5: phaseTicks = data; break;
			case 6: state = data; break;
			case 7: redstoneInverted = data != 0; break;
			case 8: collect = data - 1; break;
			case 9: collecting = data != 0; break;
			case 10: oil.setFluid(data > 0 ? new FluidStack(immersiveatomic.common.INPlantFluids.insulatingOil, data) : null); break;
		}
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, 9);
	}

	/** Shift click: the deposit to the player; nothing goes from the player into the machine (pipes and ports only). */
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
