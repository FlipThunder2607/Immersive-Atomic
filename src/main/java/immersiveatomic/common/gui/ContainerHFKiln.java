package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileHFKiln;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Hydrofluoric Acid Kiln in THE standard (GuiHFKiln). Pipes only: the item slots are the fluorite in and
 * the gypsum out (the tile keeps its container slots in the save; anything left in them drops when it is broken).
 */
public class ContainerHFKiln extends MachineContainer
{
	public static final int[][] SLOT_XY = {
			{29, 39},   // fluorite
			{130, 39},  // gypsum
	};
	/** The tile's slot behind each SLOT_XY. */
	public static final int[] SLOT_IDS = {TileHFKiln.SLOT_FLUORITE, TileHFKiln.SLOT_GYPSUM};

	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank acid = new FluidTank(TileHFKiln.ACID_CAPACITY);
	public final FluidTank dilute = new FluidTank(TileHFKiln.ACID_CAPACITY);
	public final FluidTank hf = new FluidTank(TileHFKiln.HF_CAPACITY);
	public int energy, progress, state, heat;
	public boolean redstoneInverted;

	public ContainerHFKiln(InventoryPlayer playerInv, TileHFKiln tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, SLOT_IDS, SLOT_XY, INV_X, INV_Y);
		read();
	}

	@Override
	protected void update(int id, int data)
	{
		switch(id)
		{
			case 0: acid.setFluid(data > 0 ? new FluidStack(IAContent.fluidSulfuricAcid, data) : null); break;
			case 1: hf.setFluid(data > 0 ? new FluidStack(IAContent.fluidHydrofluoricAcid, data) : null); break;
			case 2: energy = data; break;
			case 3: progress = data; break;
			case 4: state = data; break;
			case 5: redstoneInverted = data != 0; break;
			case 6: dilute.setFluid(data > 0 ? new FluidStack(IAContent.fluidDiluteHydrofluoricAcid, data) : null); break;
			case 7: heat = data; break;
		}
	}
}
