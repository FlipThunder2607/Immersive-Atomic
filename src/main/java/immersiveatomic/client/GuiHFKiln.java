package immersiveatomic.client;

import immersiveatomic.common.block.TileHFKiln;
import immersiveatomic.common.gui.ContainerHFKiln;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the HF Kiln in THE standard (GuiStandard, gui_padrao.py hf_kiln): the sulfuric acid, which both recipes use, in a slim
 * well at the left, fluorite slot, dilute acid | arrow | hydrofluoric acid, gypsum slot | energy. Pipes only (line 2): fluorite in and gypsum out are the only container slots.
 */
public class GuiHFKiln extends GuiStandard
{
	static final int[] TANK_X = {51, 104}, SLOT_X = {27, 128};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 78;

	final ContainerHFKiln container;

	public GuiHFKiln(ContainerHFKiln container)
	{
		super(container, "hf_kiln", ARROW_X, TANK_X, SLOT_X, new String[]{"fluorite", "gypsum"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.dilute, container.hf};
	}

	@Override
	protected FluidTank[] wells()
	{
		return new FluidTank[]{container.acid};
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
}
