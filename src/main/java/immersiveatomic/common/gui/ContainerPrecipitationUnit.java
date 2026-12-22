package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TilePrecipitationUnit;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Precipitation Unit, in THE standard (05/12/2026, GuiStandard): 176 x 176, our inventory at (8, 94).
 * Pipes only: the item slots are the agent in and the wet concentrate out (the tile keeps its old bucket slots in the
 * save; anything left in them drops when it is broken). Tanks, energy, the batch (step, ticks), state and redstone mode
 * go to the client as window properties. The hammer on the redstone port inverts the mode (no button).
 */
public class ContainerPrecipitationUnit extends MachineContainer
{
	public static final int[][] SLOT_XY = {
			{41, 35},   // precipitating agent
			{94, 35},   // wet concentrate
	};
	/** The tile's slot behind each SLOT_XY. */
	public static final int[] SLOT_IDS = {TilePrecipitationUnit.SLOT_AGENT, TilePrecipitationUnit.SLOT_CONCENTRATE};

	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank solution = new FluidTank(TilePrecipitationUnit.STORAGE_CAPACITY);
	public final FluidTank effluent = new FluidTank(TilePrecipitationUnit.EFFLUENT_CAPACITY);
	/** The output tank's amount and liquid (liquor or chemical effluent), which may come in either order. */
	int outAmount;
	boolean outEffluent;
	public int inAmount, energy, phase, phaseTicks, state, material;
	public boolean redstoneInverted;

	public ContainerPrecipitationUnit(InventoryPlayer playerInv, TilePrecipitationUnit tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, SLOT_IDS, SLOT_XY, INV_X, INV_Y);
		read();
	}

	@Override
	protected void update(int id, int data)
	{
		switch(id)
		{
			case 0: inAmount = data; break;
			case 1: outAmount = data; break;
			case 2: energy = data; break;
			case 3: phase = data; break;
			case 4: phaseTicks = data; break;
			case 5: state = data; break;
			case 6: redstoneInverted = data != 0; break;
			case 7: material = data; break;
			case 8: outEffluent = data != 0; break;
		}
		solution.setFluid(inAmount > 0 ? new FluidStack(TilePrecipitationUnit.solutionOf(material), inAmount) : null);
		effluent.setFluid(outAmount > 0 ? new FluidStack(outEffluent ? IAContent.fluidEffluent : IAContent.fluidPrecipitationLiquor, outAmount) : null);
	}
}
