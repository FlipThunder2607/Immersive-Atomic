package immersiveatomic.client;

import immersiveatomic.common.block.TileMetalExtractor;
import immersiveatomic.common.gui.ContainerMetalExtractor;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Metal Extractor in THE standard (approved 17/12/2026, gui_padrao.py metal_extractor): the insulating
 * oil in a slim well at the left, effluent (the vat) | arrow | depleted effluent, the deposit slot | energy at the right
 * margin. Nothing about the six plates: they go through their own port and their state shows on the model.
 */
public class GuiMetalExtractor extends GuiStandard
{
	static final int[] TANK_X = {39, 92}, SLOT_X = {116};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 66;

	final ContainerMetalExtractor container;

	public GuiMetalExtractor(ContainerMetalExtractor container)
	{
		super(container, "metal_extractor", ARROW_X, TANK_X, SLOT_X, new String[]{"deposit"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.vat, container.depleted};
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
		return TileMetalExtractor.ENERGY_CAPACITY;
	}
}
