package immersiveatomic.client;

import java.util.Collections;

import immersiveatomic.common.block.TileFluorinationUnit;
import immersiveatomic.common.gui.ContainerFluorinationUnit;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * Interface of the Fluorination Unit in THE standard, 16 pixels taller for a second row of slots: the oil's well, the green salt, acid | arrow |
 * hexafluoride, hydrogen | energy; under them the cells' three electrodes and the ash. Over the arrow, the fluorine charge.
 */
public class GuiFluorinationUnit extends GuiStandard
{
	public static final int ROW_DOWN = GuiEnrichmentUnit.ROW_DOWN;
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 78;

	final ContainerFluorinationUnit container;

	public GuiFluorinationUnit(ContainerFluorinationUnit container)
	{
		super(container, "fluorination_unit", ARROW_X, new int[]{51, 104, 128}, ContainerFluorinationUnit.SLOT_X, new String[]{"salt", "electrode", "electrode", "electrode", "ash"});
		this.container = container;
		ySize = HEIGHT + ContainerFluorinationUnit.TALLER;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.acid, container.hexafluoride, container.hydrogen};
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
		return TileFluorinationUnit.ENERGY_CAPACITY;
	}

	@Override
	protected int slotY(int slot) { return ContainerFluorinationUnit.SLOT_Y[slot]; }

	@Override
	protected int tankY() { return TANK_Y + ROW_DOWN; }

	@Override
	protected int wellY() { return WELL_Y + ROW_DOWN; }

	@Override
	protected int energyY() { return ENERGY_Y + ROW_DOWN; }

	@Override
	protected int invY() { return INV_Y + ContainerFluorinationUnit.TALLER; }

	@Override
	protected int barX() { return 68; }

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		super.drawGuiContainerBackgroundLayer(partialTicks, mx, my);
		lyingBar(container.charge);
	}

	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		if(over(mx, my, barX(), BAR_Y, BAR_W, BAR_H))
		{
			GuiUtils.drawHoveringText(Collections.singletonList(I18n.format(key + "charge", container.charge / 10)), mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}
}
