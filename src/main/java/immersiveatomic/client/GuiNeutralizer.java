package immersiveatomic.client;

import immersiveatomic.common.block.TileNeutralizer;
import immersiveatomic.common.gui.ContainerNeutralizer;
import net.minecraftforge.fluids.FluidTank;

/** Interface of the Neutralizer in THE standard (gui_padrao.py neutralizer): quicklime, the residue | arrow | the solid, the liquid | energy. */
public class GuiNeutralizer extends GuiStandard
{
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 66;

	final ContainerNeutralizer container;

	public GuiNeutralizer(ContainerNeutralizer container)
	{
		super(container, "neutralizer", ARROW_X, new int[]{39, 116}, ContainerNeutralizer.SLOT_X, new String[]{"lime", "solid"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.residue, container.liquid};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileNeutralizer.ENERGY_CAPACITY;
	}
}
