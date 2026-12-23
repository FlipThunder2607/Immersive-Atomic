package immersiveatomic.client;

import immersiveatomic.common.block.TileFilterPress;
import immersiveatomic.common.gui.ContainerFilterPress;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Filtration Unit in THE standard (approved 14/12/2026, gui_padrao.py filter_press): the supplies in two
 * slim wells at the left (wash water, hydraulic fluid), slurry | arrow | crude solution, chemical effluent, the residue
 * slot | energy at the right margin. Nothing about the cloths: their state shows on the model (RenderFilterPress).
 */
public class GuiFilterPress extends GuiStandard
{
	static final int[] TANK_X = {35, 84, 108}, SLOT_X = {132};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 60;

	final ContainerFilterPress container;

	public GuiFilterPress(ContainerFilterPress container)
	{
		super(container, "filter_press", ARROW_X, TANK_X, SLOT_X, new String[]{"residue"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.storage, container.solution, container.effluent};
	}

	@Override
	protected FluidTank[] wells()
	{
		return new FluidTank[]{container.wash, container.hydraulic};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileFilterPress.ENERGY_CAPACITY;
	}
}
