package immersiveatomic.common.gui;

import immersiveatomic.common.block.TileChemicalSeparator;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Chemical Separation Unit in THE standard (16/12/2026, GuiChemicalSeparator): solvent well | crude,
 * stripping | arrow | effluent, purified | energy, over our own inventory. Pipes only: no machine slots. The tile's
 * values go to the client as window properties (all below 32767).
 */
public class ContainerChemicalSeparator extends Container
{
	public static final int INV_X = 8, INV_Y = 94;
	public static final int V_CRUDE = 0, V_STRIPPING = 1, V_SOLVENT = 2, V_EFFLUENT = 3, V_PURIFIED = 4, V_LOADED = 5, V_ENERGY = 6,
			V_STATE = 7, V_REDSTONE = 8, V_A = 9, V_B = 13, V_FLOW = 17,
			// the materials (TileChemicalSeparator.MAT_*): of the crude, effluent and purified tanks, of each settler's batch, of
			// the stripping and solvent tanks
			V_CRUDE_M = 18, V_EFFLUENT_M = 19, V_PURIFIED_M = 20, V_A_M = 21, V_B_M = 22, V_STRIPPING_M = 23, V_SOLVENT_M = 24, VALUES = 25;

	final TileChemicalSeparator tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank crude = new FluidTank(TileChemicalSeparator.TANK_CAPACITY), stripping = new FluidTank(TileChemicalSeparator.TANK_CAPACITY),
			solvent = new FluidTank(TileChemicalSeparator.SOLVENT_CAPACITY), effluent = new FluidTank(TileChemicalSeparator.TANK_CAPACITY),
			purified = new FluidTank(TileChemicalSeparator.TANK_CAPACITY), loaded = new FluidTank(TileChemicalSeparator.TANK_CAPACITY);
	public final int[] values = new int[VALUES];
	final int[] sent = new int[VALUES];

	public ContainerChemicalSeparator(InventoryPlayer playerInv, TileChemicalSeparator tile)
	{
		this.tile = tile;
		java.util.Arrays.fill(sent, -1);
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

	static void set(FluidTank tank, Fluid fluid, int amount)
	{
		tank.setFluid(amount > 0 ? new FluidStack(fluid, amount) : null);
	}

	@Override
	public void updateProgressBar(int id, int data)
	{
		if(id < 0 || id >= VALUES)
			return;
		values[id] = data;
		switch(id)
		{
			case V_CRUDE: set(crude, TileChemicalSeparator.crudeOf(values[V_CRUDE_M]), data); break;
			case V_CRUDE_M: set(crude, TileChemicalSeparator.crudeOf(data), crude.getFluidAmount()); break;
			case V_EFFLUENT_M: set(effluent, TileChemicalSeparator.effluentOf(data), effluent.getFluidAmount()); break;
			case V_PURIFIED_M: set(purified, TileChemicalSeparator.purifiedOf(data), purified.getFluidAmount()); break;
			case V_STRIPPING: set(stripping, TileChemicalSeparator.strippingOf(values[V_STRIPPING_M]), data); break;
			case V_STRIPPING_M: set(stripping, TileChemicalSeparator.strippingOf(data), stripping.getFluidAmount()); break;
			case V_SOLVENT: set(solvent, TileChemicalSeparator.solventOf(values[V_SOLVENT_M]), data); break;
			case V_SOLVENT_M: set(solvent, TileChemicalSeparator.solventOf(data), solvent.getFluidAmount()); break;
			case V_EFFLUENT: set(effluent, TileChemicalSeparator.effluentOf(values[V_EFFLUENT_M]), data); break;
			case V_PURIFIED: set(purified, TileChemicalSeparator.purifiedOf(values[V_PURIFIED_M]), data); break;
			case V_LOADED: set(loaded, TileChemicalSeparator.solventOf(values[V_A_M]), data); break;
		}
	}

	public int energy()
	{
		return values[V_ENERGY];
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, 9);
	}

	/** Shift click: nothing to move, the machine has no slots (pipes only). */
	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index)
	{
		return ItemStack.EMPTY;
	}
}
