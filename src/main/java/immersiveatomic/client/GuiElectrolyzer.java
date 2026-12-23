package immersiveatomic.client;

import immersiveatomic.common.block.TileElectrolyzer;
import immersiveatomic.common.gui.ContainerElectrolyzer;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Electrolyzer in THE standard (GuiStandard, gui_padrao.py electrolyzer): the insulating oil in a slim well at
 * the left, water (or steam) | arrow | hydrogen, oxygen, heavy water | energy. Pipes only (line 2): no container slots.
 */
public class GuiElectrolyzer extends GuiStandard
{
	static final int[] TANK_X = {27, 80, 104, 128};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 54;

	final ContainerElectrolyzer container;

	public GuiElectrolyzer(ContainerElectrolyzer container)
	{
		super(container, "electrolyzer", ARROW_X, TANK_X, new int[0], new String[0]);
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.water, container.h2, container.o2, container.heavyWater};
	}

	@Override
	protected FluidTank[] wells()
	{
		return new FluidTank[]{container.oil};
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
}
