package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileIndustrialDryer;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/** Interface of the Industrial Dryer, in THE standard (GuiStandard): wet concentrate over the empty drums | arrow | yellowcake over the full drum, water. */
public class ContainerIndustrialDryer extends MachineContainer
{
	/** Blocks from the master, in the chamber, to the farthest corner. */
	public static final int REACH = 9;
	/** The frames of the slots (GuiIndustrialDryer), in this order: wet concentrate, empty drums, yellowcake, full drum; the items 2 px inside. */
	public static final int[] SLOT_X = {45, 45, 98, 98}, SLOT_Y = {22, 53, 22, 53};

	private final TileIndustrialDryer tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank water = new FluidTank(TileIndustrialDryer.WATER_CAPACITY), steam = new FluidTank(TileIndustrialDryer.SUPPLY_CAPACITY), solution = new FluidTank(TileIndustrialDryer.SUPPLY_CAPACITY);
	public int energy, heat;

	public ContainerIndustrialDryer(InventoryPlayer playerInv, TileIndustrialDryer tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[]{TileIndustrialDryer.SLOT_WET, TileIndustrialDryer.SLOT_DRUM_EMPTY, TileIndustrialDryer.SLOT_YELLOWCAKE, TileIndustrialDryer.SLOT_DRUM_FULL},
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
			case 0: set(water, FluidRegistry.WATER, data); break;
			case 1: set(steam, IAContent.fluidSteam, data); break;
			case 2: set(solution, IAContent.fluidStrippingSolution, data); break;
			case 3: energy = data; break;
			case 4: heat = data; break;
		}
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, REACH);
	}
}
