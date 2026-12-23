package immersiveatomic.client;

import immersiveatomic.common.block.TilePrecipitationUnit;
import immersiveatomic.common.gui.ContainerPrecipitationUnit;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Precipitation Unit in THE standard (05/12/2026, GuiStandard): input tank (purified solution),
 * agent slot | arrow | wet concentrate slot, liquor / effluent tank | energy. Pipes only: no bucket slots.
 */
public class GuiPrecipitationUnit extends GuiStandard
{
	static final int[] TANK_X = {15, 116}, SLOT_X = {39, 92};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 66;

	final ContainerPrecipitationUnit container;

	public GuiPrecipitationUnit(ContainerPrecipitationUnit container)
	{
		super(container, "precipitation_unit", ARROW_X, TANK_X, SLOT_X, new String[]{"slot_agent", "slot_concentrate"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.solution, container.effluent};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TilePrecipitationUnit.ENERGY_CAPACITY;
	}
}
