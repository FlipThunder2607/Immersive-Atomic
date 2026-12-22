package immersiveatomic.common.gui;

import immersiveatomic.common.block.TileChemicalProcessor;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Chemical Processing Unit (THE standard, 08/12/2026), 176 x 176: the two solids' slots one over the
 * other, the water and recycled liquor tanks, the arrow, the slurry tank and the energy, over our own inventory.
 * Liquids only go through the ports. The tanks and the energy go to the client as window properties.
 */
public class ContainerChemicalProcessor extends MachineContainer
{
	/** The solids' slots (top-left of the 16x16 item), shared with the GUI: the powder, the reagent under it. */
	public static final int[][] SLOT_XY = {{17, 20}, {17, 51}};

	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank water = new FluidTank(TileChemicalProcessor.TANK_CAPACITY);
	public final FluidTank slurry = new FluidTank(TileChemicalProcessor.TANK_CAPACITY);
	public final FluidTank recycled = new FluidTank(TileChemicalProcessor.TANK_CAPACITY);
	public int energy;
	final int[] got = new int[7];

	public ContainerChemicalProcessor(InventoryPlayer playerInv, TileChemicalProcessor tile)
	{
		super(playerInv, tile, tile.getInventory(), () -> values(tile), new int[]{0, 1}, SLOT_XY, INV_X, INV_Y);
		read();
	}

	/** Each tank's amount and which fluid it is, then the energy. */
	static int[] values(TileChemicalProcessor tile)
	{
		return new int[]{tile.getWater(), tile.getWaterType(), tile.getRecycled(), tile.getRecycledType(), tile.getSlurry(), tile.getOutputMaterial(), tile.getEnergy()};
	}

	static FluidStack stack(Fluid fluid, int amount)
	{
		return amount > 0 && fluid != null ? new FluidStack(fluid, amount) : null;
	}

	@Override
	protected void update(int id, int data)
	{
		got[id] = data;
		switch(id / 2)
		{
			case 0: water.setFluid(stack(TileChemicalProcessor.firstLiquids()[got[1]], got[0])); break;
			case 1: recycled.setFluid(stack(TileChemicalProcessor.secondLiquids()[Math.max(1, got[3])], got[2])); break;
			case 2: slurry.setFluid(stack(TileChemicalProcessor.outputOf(got[5]), got[4])); break;
			default: energy = data;
		}
	}
}
