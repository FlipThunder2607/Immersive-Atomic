package immersiveatomic.client;

import immersiveatomic.common.block.TileReductionUnit;
import immersiveatomic.common.gui.ContainerReductionUnit;
import net.minecraftforge.fluids.FluidTank;

/** Interface of the Reduction Unit in THE standard: the full drum over the empties, the hopper, hydrogen | arrow | the powder, water | energy. */
public class GuiReductionUnit extends GuiStandard
{
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 83;

	final ContainerReductionUnit container;

	public GuiReductionUnit(ContainerReductionUnit container)
	{
		super(container, "reduction_unit", ARROW_X, new int[]{57, 132}, ContainerReductionUnit.SLOT_X, new String[]{"drum", "empty_drum", "hopper", "powder"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.hydrogen, container.water};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileReductionUnit.ENERGY_CAPACITY;
	}

	@Override
	protected int slotY(int slot) { return ContainerReductionUnit.SLOT_Y[slot]; }

	@Override
	protected int energyX() { return ENERGY_RIGHT; }
}
