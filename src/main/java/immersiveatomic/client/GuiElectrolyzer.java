package immersiveatomic.client;

import immersiveatomic.common.block.TileElectrolyzer;
import immersiveatomic.common.gui.ContainerElectrolyzer;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Electrolyzer in THE standard (05/12/2026, GuiStandard): water (or steam) | arrow | hydrogen, oxygen |
 * energy. Pipes only (line 2): no container slots.
 */
public class GuiElectrolyzer extends GuiStandard
{
	static final int[] TANK_X = {27, 80, 104};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 54;

	final ContainerElectrolyzer container;

	public GuiElectrolyzer(ContainerElectrolyzer container)
	{
		super(container, "electrolyzer", TANK_X, new int[0], new String[0]);
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.water, container.h2, container.o2};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileElectrolyzer.ENERGY_CAPACITY;
	}

	@Override
	protected int energyPerTick()
	{
		return container.steam ? TileElectrolyzer.ENERGY_PER_TICK_STEAM : TileElectrolyzer.ENERGY_PER_TICK;
	}
}
