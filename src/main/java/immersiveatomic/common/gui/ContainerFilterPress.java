package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.block.TileFilterPress;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Filtration Unit in THE standard (14/12/2026, GuiFilterPress): wash water and hydraulic wells | slurry |
 * arrow | crude solution, chemical effluent, the residue slot | energy, over our own inventory. Pipes only; the cloths
 * go in and out through their port, not here. The tanks, energy, state, redstone mode and the fluids' kinds go to the
 * client as window properties.
 */
public class ContainerFilterPress extends MachineContainer
{
	/** The residue slot's item (top-left of the 16x16), inside its frame at x 132, y 33. */
	public static final int RESIDUE_X = 134, RESIDUE_Y = 35;

	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank storage = new FluidTank(TileFilterPress.TANK_CAPACITY);
	public final FluidTank solution = new FluidTank(TileFilterPress.TANK_CAPACITY);
	public final FluidTank effluent = new FluidTank(TileFilterPress.SUPPLY_CAPACITY);
	public final FluidTank wash = new FluidTank(TileFilterPress.SUPPLY_CAPACITY);
	public final FluidTank hydraulic = new FluidTank(TileFilterPress.SUPPLY_CAPACITY);
	public int energy, state;
	/** TileFilterPress.getKinds() (the feeds in storage and in the solution tank), 16 = hydraulic oil. */
	public int kinds;
	public boolean redstoneInverted;
	final int[] amounts = new int[5];

	public ContainerFilterPress(InventoryPlayer playerInv, TileFilterPress tile)
	{
		super(playerInv, tile, tile.getInventory(), () -> values(tile), new int[]{TileFilterPress.SLOT_RESIDUE}, new int[][]{{RESIDUE_X, RESIDUE_Y}}, INV_X, INV_Y);
		read();
	}

	static int[] values(TileFilterPress tile)
	{
		return new int[]{tile.getStorage(), tile.getSolution(), tile.getEffluent(), tile.getWash(), tile.getHydraulic(),
				tile.getEnergy(), tile.getState(), tile.isRedstoneInverted() ? 1 : 0, tile.getKinds() | (tile.isHydraulicOil() ? 16 : 0)};
	}

	static void set(FluidTank tank, Fluid fluid, int amount)
	{
		tank.setFluid(amount > 0 && fluid != null ? new FluidStack(fluid, amount) : null);
	}

	/** The tanks again, with the fluids the kinds say (the kinds may come before or after the amounts). */
	void refill()
	{
		set(storage, TileFilterPress.feedFluid(kinds & 3), amounts[0]);
		set(solution, TileFilterPress.liquidOf(kinds >> 2 & 3), amounts[1]);
		set(effluent, IAContent.fluidEffluent, amounts[2]);
		set(wash, immersiveatomic.common.IAContent.fluidStrippingSolution, amounts[3]);
		set(hydraulic, (kinds & 16) != 0 ? IAPlantFluids.hydraulicOil : FluidRegistry.WATER, amounts[4]);
	}

	@Override
	protected void update(int id, int data)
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
}
