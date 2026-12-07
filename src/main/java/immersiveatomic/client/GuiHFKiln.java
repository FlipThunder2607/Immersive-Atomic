package immersiveatomic.client;

import immersiveatomic.common.block.TileHFKiln;
import immersiveatomic.common.gui.ContainerHFKiln;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the HF Kiln in THE standard (05/12/2026, GuiStandard): fluorite slot, sulfuric acid | arrow | hydrofluoric
 * acid, gypsum slot | energy. Pipes only (line 2): fluorite in and gypsum out are the only container slots.
 */
public class GuiHFKiln extends GuiStandard
{
	static final int[] TANK_X = {39, 92}, SLOT_X = {15, 116};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 66;

	final ContainerHFKiln container;

	public GuiHFKiln(ContainerHFKiln container)
	{
		super(container, "hf_kiln", TANK_X, SLOT_X, new String[]{"fluorite", "gypsum"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.acid, container.hf};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileHFKiln.ENERGY_CAPACITY;
	}

	@Override
	protected int energyPerTick()
	{
		return TileHFKiln.ENERGY_PER_TICK;
	}
}
