package immersiveatomic.common.gui;

import immersiveatomic.common.block.TileChemicalSeparator;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Chemical Separation Unit in THE standard (16/12/2026, GuiChemicalSeparator): solvent well | crude,
 * stripping | arrow | effluent, purified | energy, over our own inventory. Pipes only: no machine slots. The tile's
 * values go to the client as window properties.
 */
public class ContainerChemicalSeparator extends MachineContainer
{
	public static final int V_CRUDE = 0, V_STRIPPING = 1, V_SOLVENT = 2, V_EFFLUENT = 3, V_PURIFIED = 4, V_LOADED = 5, V_ENERGY = 6,
			V_STATE = 7, V_REDSTONE = 8, V_A = 9, V_B = 13, V_FLOW = 17,
			// the materials (TileChemicalSeparator.MAT_*): of the crude, effluent and purified tanks, of each settler's batch, of
			// the stripping and solvent tanks
			V_CRUDE_M = 18, V_EFFLUENT_M = 19, V_PURIFIED_M = 20, V_A_M = 21, V_B_M = 22, V_STRIPPING_M = 23, V_SOLVENT_M = 24, VALUES = 25;

	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank crude = new FluidTank(TileChemicalSeparator.TANK_CAPACITY), stripping = new FluidTank(TileChemicalSeparator.TANK_CAPACITY),
			solvent = new FluidTank(TileChemicalSeparator.SOLVENT_CAPACITY), effluent = new FluidTank(TileChemicalSeparator.TANK_CAPACITY),
			purified = new FluidTank(TileChemicalSeparator.TANK_CAPACITY), loaded = new FluidTank(TileChemicalSeparator.TANK_CAPACITY);
	public final int[] values = new int[VALUES];

	public ContainerChemicalSeparator(InventoryPlayer playerInv, TileChemicalSeparator tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[0], new int[0][], INV_X, INV_Y);
		read();
	}

	static void set(FluidTank tank, Fluid fluid, int amount)
	{
		tank.setFluid(amount > 0 ? new FluidStack(fluid, amount) : null);
	}

	@Override
	protected void update(int id, int data)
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
}
