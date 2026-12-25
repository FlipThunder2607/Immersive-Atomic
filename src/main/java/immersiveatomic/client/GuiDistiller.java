package immersiveatomic.client;

import java.util.Collections;

import immersiveatomic.common.block.TileDistiller;
import immersiveatomic.common.gui.ContainerDistiller;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * Interface of the Distiller in THE standard: steam in the well, water or bleached oil | arrow | distilled water or insulating oil, salt | energy.
 * Over the row, which stands 4 pixels lower for it, the boiler's temperature.
 */
public class GuiDistiller extends GuiStandard
{
	public static final int ROW_DOWN = GuiEnrichmentUnit.ROW_DOWN;
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 66;

	final ContainerDistiller container;

	public GuiDistiller(ContainerDistiller container)
	{
		super(container, "distiller", ARROW_X, new int[]{39, 92}, ContainerDistiller.SLOT_X, new String[]{"salt"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.feed, container.distillate};
	}

	@Override
	protected FluidTank[] wells()
	{
		return new FluidTank[]{container.steam};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileDistiller.ENERGY_CAPACITY;
	}

	@Override
	protected int slotY(int slot) { return SLOT_Y + ROW_DOWN; }

	@Override
	protected int tankY() { return TANK_Y + ROW_DOWN; }

	@Override
	protected int energyY() { return ENERGY_Y + ROW_DOWN; }

	@Override
	protected int wellY() { return WELL_Y + ROW_DOWN; }

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		super.drawGuiContainerBackgroundLayer(partialTicks, mx, my);
		lyingBar(container.heat);
	}

	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		if(over(mx, my, barX(), BAR_Y, BAR_W, BAR_H))
		{
			int hot = container.onOil ? TileDistiller.OIL_HOT : TileDistiller.WATER_HOT, degrees = TileDistiller.COLD + (hot - TileDistiller.COLD) * container.heat / 1000;
			GuiUtils.drawHoveringText(Collections.singletonList(degrees + "/" + hot + " \u00b0C"), mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}
}
