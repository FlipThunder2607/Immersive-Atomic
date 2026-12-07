package immersiveatomic.client;

import immersiveatomic.common.block.TileSulfuricAcidUnit;
import immersiveatomic.common.gui.ContainerSulfuricAcidUnit;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Sulfuric Acid Unit in THE standard (05/12/2026, GuiStandard): sulfur slot, water | arrow | sulfuric
 * acid, steam | energy. Pipes only (line 2): the sulfur is the only container slot.
 */
public class GuiSulfuricAcidUnit extends GuiStandard
{
	static final int[] TANK_X = {39, 92, 116}, SLOT_X = {15};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 66;

	final ContainerSulfuricAcidUnit container;

	public GuiSulfuricAcidUnit(ContainerSulfuricAcidUnit container)
	{
		super(container, "sulfuric_acid_unit", TANK_X, SLOT_X, new String[]{"sulfur"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.water, container.acid, container.steam};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileSulfuricAcidUnit.ENERGY_CAPACITY;
	}

	@Override
	protected int energyPerTick()
	{
		return TileSulfuricAcidUnit.ENERGY_PER_TICK;
	}
}
