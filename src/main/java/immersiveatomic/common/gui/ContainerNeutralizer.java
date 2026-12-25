package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileMachinePart;
import immersiveatomic.common.block.TileNeutralizer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/** Interface of the Neutralizer, in THE standard (GuiStandard): quicklime, the residue | arrow | the solid, the liquid. */
public class ContainerNeutralizer extends MachineContainer
{
	/** Blocks from the master, under the vat, to the farthest corner. */
	public static final int REACH = 9;
	/** The frames of the slots (GuiNeutralizer), in this order: quicklime, solid; the items 2 px inside. */
	public static final int[] SLOT_X = {15, 92};
	static final int SLOT_Y = 33;

	private final TileNeutralizer tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank residue = new FluidTank(TileNeutralizer.TANK_CAPACITY), liquid = new FluidTank(TileNeutralizer.TANK_CAPACITY);
	public int energy;
	private final int[] got = new int[5];

	public ContainerNeutralizer(InventoryPlayer playerInv, TileNeutralizer tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[]{TileNeutralizer.SLOT_LIME, TileNeutralizer.SLOT_SOLID},
				new int[][]{{SLOT_X[0] + 2, SLOT_Y + 2}, {SLOT_X[1] + 2, SLOT_Y + 2}}, INV_X, INV_Y);
		this.tile = tile;
		read();
	}

	private static void set(FluidTank tank, Fluid fluid, int amount)
	{
		tank.setFluid(fluid != null && amount > 0 ? new FluidStack(fluid, amount) : null);
	}

	@Override
	protected void update(int id, int data)
	{
		got[id] = data;
		if(id < 2)
			set(residue, TileNeutralizer.residue(got[0]), got[1]);
		else if(id < 4)
			set(liquid, got[2] == 1 ? IAContent.fluidSludge : FluidRegistry.WATER, got[3]);
		else
			energy = data;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, REACH);
	}
}
