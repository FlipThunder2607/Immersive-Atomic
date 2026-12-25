package immersiveatomic.common.gui;

import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.block.TileMachinePart;
import immersiveatomic.common.block.TileDownsCell;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/** Interface of the Downs Cell, in THE standard (GuiStandard): salt over the flux | arrow | liquid sodium, chlorine. */
public class ContainerDownsCell extends MachineContainer
{
	/** Blocks from the master, the bottom of the vat, to the farthest corner. */
	public static final int REACH = 9;
	/** The frames of the slots (GuiDownsCell), salt and flux; the items 2 px inside. */
	public static final int[] SLOT_X = {27, 27}, SLOT_Y = {22, 53};

	private final TileDownsCell tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank sodium = new FluidTank(TileDownsCell.TANK_CAPACITY), chlorine = new FluidTank(TileDownsCell.TANK_CAPACITY);
	public int energy, heat;

	public ContainerDownsCell(InventoryPlayer playerInv, TileDownsCell tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[]{TileDownsCell.SLOT_SALT, TileDownsCell.SLOT_FLUX},
				new int[][]{{SLOT_X[0] + 2, SLOT_Y[0] + 2}, {SLOT_X[1] + 2, SLOT_Y[1] + 2}}, INV_X, INV_Y);
		this.tile = tile;
		read();
	}

	private static void set(FluidTank tank, Fluid fluid, int amount)
	{
		tank.setFluid(amount > 0 ? new FluidStack(fluid, amount) : null);
	}

	@Override
	protected void update(int id, int data)
	{
		switch(id)
		{
			case 0: set(sodium, IAPlantFluids.liquidSodium, data); break;
			case 1: set(chlorine, IAPlantFluids.chlorine, data); break;
			case 2: energy = data; break;
			case 3: heat = data; break;
		}
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, REACH);
	}
}
