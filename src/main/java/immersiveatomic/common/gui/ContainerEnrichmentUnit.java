package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileEnrichmentUnit;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.items.wrapper.EmptyHandler;

/** Interface of the Enrichment Unit, in THE standard (GuiStandard): pipes only, no slots; the grade's key comes back through enchantItem. */
public class ContainerEnrichmentUnit extends MachineContainer
{
	/** Blocks from the master, in the head, to the last module's far corner. */
	public static final int REACH = 22;

	private final TileEnrichmentUnit tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank feed = new FluidTank(TileEnrichmentUnit.TANK_CAPACITY), product = new FluidTank(TileEnrichmentUnit.TANK_CAPACITY), tails = new FluidTank(TileEnrichmentUnit.TANK_CAPACITY);
	public int energy, modules, grade, spin;
	private int productAmount, productGrade;

	public ContainerEnrichmentUnit(InventoryPlayer playerInv, TileEnrichmentUnit tile)
	{
		super(playerInv, tile, EmptyHandler.INSTANCE, tile::guiValues, new int[0], new int[0][], INV_X, INV_Y);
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
			case 0: set(feed, IAContent.fluidUF6, data); break;
			case 1: productAmount = data; break;
			case 2: set(tails, IAContent.fluidUF6Depleted, data); break;
			case 3: energy = data; break;
			case 4: modules = data; break;
			case 5: grade = MathHelper.clamp(data, 0, TileEnrichmentUnit.GRADES - 1); break;
			case 7: spin = data; break;
			case 6: productGrade = MathHelper.clamp(data, 0, TileEnrichmentUnit.GRADES - 1); break;
		}
		set(product, TileEnrichmentUnit.fluidOf(productGrade), productAmount);
	}

	@Override
	public boolean enchantItem(EntityPlayer player, int id)
	{
		if(id != 0)
			return false;
		tile.nextGrade();
		return true;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, REACH);
	}
}
