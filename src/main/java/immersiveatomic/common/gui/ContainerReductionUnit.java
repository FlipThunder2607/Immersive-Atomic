package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileMachinePart;
import immersiveatomic.common.block.TileReductionUnit;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/** Interface of the Reduction Unit, in THE standard (GuiStandard): the full drum over the empties, the hopper, hydrogen | arrow | the powder, water. */
public class ContainerReductionUnit extends MachineContainer
{
	/** Blocks from the master, in the middle, to the farthest corner. */
	public static final int REACH = 13;
	/** The frames of the slots (GuiReductionUnit), in this order: full drum, empties, hopper, powder; the items 2 px inside. */
	public static final int[] SLOT_X = {9, 9, 33, 108}, SLOT_Y = {18, 49, 33, 33};

	private final TileReductionUnit tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank hydrogen = new FluidTank(TileReductionUnit.TANK_CAPACITY), water = new FluidTank(TileReductionUnit.TANK_CAPACITY);
	public int energy;

	public ContainerReductionUnit(InventoryPlayer playerInv, TileReductionUnit tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[]{TileReductionUnit.SLOT_DRUM, TileReductionUnit.SLOT_EMPTY, TileReductionUnit.SLOT_HOPPER, TileReductionUnit.SLOT_POWDER},
				slots(), INV_X, INV_Y);
		this.tile = tile;
		read();
	}

	private static int[][] slots()
	{
		int[][] xy = new int[SLOT_X.length][];
		for(int i = 0; i < xy.length; i++)
			xy[i] = new int[]{SLOT_X[i] + 2, SLOT_Y[i] + 2};
		return xy;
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
			case 0: set(hydrogen, IAContent.fluidHydrogen, data); break;
			case 1: set(water, FluidRegistry.WATER, data); break;
			case 2: energy = data; break;
		}
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, REACH);
	}
}
