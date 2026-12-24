package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.block.TileFluorinationUnit;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/** Interface of the Fluorination Unit, in THE standard (GuiStandard) with a second row of slots: the green salt; the three electrodes and the ash under it. */
public class ContainerFluorinationUnit extends MachineContainer
{
	/** Blocks from the master, in the middle, to the farthest corner. */
	public static final int REACH = 13;
	/** How much taller than the standard's. */
	public static final int TALLER = 16;
	/** The frames of the slots (GuiFluorinationUnit), in the inventory's order; the items 2 px inside. */
	public static final int[] SLOT_X = {27, 27, 51, 75, 128}, SLOT_Y = {37, 76, 76, 76, 76};

	private final TileFluorinationUnit tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank acid = new FluidTank(TileFluorinationUnit.TANK_CAPACITY), hexafluoride = new FluidTank(TileFluorinationUnit.TANK_CAPACITY),
			hydrogen = new FluidTank(TileFluorinationUnit.TANK_CAPACITY), oil = new FluidTank(TileFluorinationUnit.OIL_CAPACITY);
	/** The fluorine charge, in thousandths. */
	public int energy, charge;

	public ContainerFluorinationUnit(InventoryPlayer playerInv, TileFluorinationUnit tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[]{0, 1, 2, 3, 4}, slots(), INV_X, INV_Y + TALLER);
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
			case 0: set(acid, IAContent.fluidHydrofluoricAcid, data); break;
			case 1: set(hexafluoride, IAContent.fluidUF6, data); break;
			case 2: set(hydrogen, IAContent.fluidHydrogen, data); break;
			case 3: set(oil, IAPlantFluids.insulatingOil, data); break;
			case 4: energy = data; break;
			case 5: charge = data; break;
		}
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, REACH);
	}
}
