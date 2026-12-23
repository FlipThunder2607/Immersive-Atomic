package immersiveatomic.client;

import immersiveatomic.common.block.TileChemicalProcessor;
import immersiveatomic.common.gui.ContainerChemicalProcessor;
import net.minecraftforge.fluids.FluidTank;

/** Interface of the Chemical Processing Unit, in THE standard (GuiStandard): powder over reagent | water | recycled liquor -> slurry | energy. */
public class GuiChemicalProcessor extends GuiStandard
{
	static final int[] TANK_X = {39, 63, 116}, SLOT_X = {15, 15};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 90;

	final ContainerChemicalProcessor container;

	public GuiChemicalProcessor(ContainerChemicalProcessor container)
	{
		super(container, "chemical_processor", ARROW_X, TANK_X, SLOT_X, new String[]{"solids", "reagent"});
		this.container = container;
	}

	@Override
	protected int slotY(int slot)
	{
		return ContainerChemicalProcessor.SLOT_XY[slot][1] - 2;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.water, container.recycled, container.slurry};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileChemicalProcessor.ENERGY_CAPACITY;
	}
}
