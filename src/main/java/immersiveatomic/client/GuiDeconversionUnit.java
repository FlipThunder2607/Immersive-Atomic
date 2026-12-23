package immersiveatomic.client;

import immersiveatomic.common.block.TileDeconversionUnit;
import immersiveatomic.common.gui.ContainerDeconversionUnit;
import net.minecraftforge.fluids.FluidTank;

/** Interface of the Deconversion Unit, in THE standard (GuiStandard): UF6 | steam -> HF | the waste (oxide) | energy. Pipes only. */
public class GuiDeconversionUnit extends GuiStandard
{
	static final int[] TANK_X = {16, 40, 93}, SLOT_X = {121};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 67;

	final ContainerDeconversionUnit container;

	public GuiDeconversionUnit(ContainerDeconversionUnit container)
	{
		super(container, "deconversion_unit", ARROW_X, TANK_X, SLOT_X, new String[]{"oxide"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.uf6, container.steam, container.hf};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileDeconversionUnit.ENERGY_CAPACITY;
	}
}
