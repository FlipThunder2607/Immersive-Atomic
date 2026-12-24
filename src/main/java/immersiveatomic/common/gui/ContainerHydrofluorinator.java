package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileMachinePart;
import immersiveatomic.common.block.TileHydrofluorinator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/** Interface of the Hydrofluorinator, in THE standard (GuiStandard), its row four pixels lower for the heat: the powder, acid | arrow | the green salt, dilute acid. */
public class ContainerHydrofluorinator extends MachineContainer
{
	/** Blocks from the master, in the middle, to the farthest corner. */
	public static final int REACH = 13;
	/** The frames of the slots (GuiHydrofluorinator), in this order: powder, green salt; the items 2 px inside. */
	public static final int[] SLOT_X = {15, 92}, SLOT_Y = {37, 37};

	private final TileHydrofluorinator tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank acid = new FluidTank(TileHydrofluorinator.TANK_CAPACITY), dilute = new FluidTank(TileHydrofluorinator.TANK_CAPACITY);
	/** The heat, in thousandths. */
	public int energy, heat;

	public ContainerHydrofluorinator(InventoryPlayer playerInv, TileHydrofluorinator tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[]{TileHydrofluorinator.SLOT_POWDER, TileHydrofluorinator.SLOT_SALT},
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
			case 0: set(acid, IAContent.fluidHydrofluoricAcid, data); break;
			case 1: set(dilute, IAContent.fluidDiluteHydrofluoricAcid, data); break;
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
