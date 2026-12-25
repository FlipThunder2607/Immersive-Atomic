package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.block.TileDistiller;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/** Interface of the Distiller, in THE standard (GuiStandard): water or bleached oil | arrow | distilled water or insulating oil, salt. */
public class ContainerDistiller extends MachineContainer
{
	/** Blocks from the master, the column's foot, to the farthest corner. */
	public static final int REACH = 10;
	/** The frame of the salt's slot (GuiDistiller); the item 2 px inside. */
	public static final int[] SLOT_X = {116};

	private final TileDistiller tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank feed = new FluidTank(TileDistiller.TANK_CAPACITY), steam = new FluidTank(TileDistiller.STEAM_CAPACITY), distillate = new FluidTank(TileDistiller.TANK_CAPACITY);
	public int energy, heat;
	public boolean onOil;
	/** The amounts, kept until their fluid is known: they come one by one. */
	private int fed, made;
	private boolean madeOil;

	public ContainerDistiller(InventoryPlayer playerInv, TileDistiller tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[]{TileDistiller.SLOT_SALT}, new int[][]{{SLOT_X[0] + 2, 39}}, INV_X, INV_Y);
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
			case 0: fed = data; break;
			case 1: onOil = data != 0; break;
			case 2: set(steam, IAContent.fluidSteam, data); break;
			case 3: made = data; break;
			case 4: madeOil = data != 0; break;
			case 5: energy = data; break;
			case 6: heat = data; break;
		}
		if(id < 2)
			set(feed, onOil ? IAPlantFluids.bleachedOil : FluidRegistry.WATER, fed);
		else if(id == 3 || id == 4)
			set(distillate, madeOil ? IAPlantFluids.insulatingOil : IAPlantFluids.distilledWater, made);
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, REACH);
	}
}
