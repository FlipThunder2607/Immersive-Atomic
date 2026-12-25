package immersiveatomic.client;

import java.util.Collections;

import immersiveatomic.common.block.TileIndustrialDryer;
import immersiveatomic.common.gui.ContainerIndustrialDryer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * Interface of the Industrial Dryer in THE standard: steam and stripping solution in the wells, wet concentrate over the empty drums | arrow |
 * yellowcake over the full drum, water | energy. Over the row, which stands 4 pixels lower for it, the chamber's temperature.
 */
public class GuiIndustrialDryer extends GuiStandard
{
	public static final int ROW_DOWN = GuiEnrichmentUnit.ROW_DOWN;
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 72;

	final ContainerIndustrialDryer container;

	public GuiIndustrialDryer(ContainerIndustrialDryer container)
	{
		super(container, "industrial_dryer", ARROW_X, new int[]{122}, ContainerIndustrialDryer.SLOT_X, new String[]{"wet", "drum_empty", "yellowcake", "drum_full"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.water};
	}

	@Override
	protected FluidTank[] wells()
	{
		return new FluidTank[]{container.steam, container.solution};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileIndustrialDryer.ENERGY_CAPACITY;
	}

	@Override
	protected int slotY(int slot) { return ContainerIndustrialDryer.SLOT_Y[slot]; }

	@Override
	protected int tankY() { return TANK_Y + ROW_DOWN; }

	@Override
	protected int energyY() { return ENERGY_Y + ROW_DOWN; }

	@Override
	protected int wellY() { return WELL_Y + ROW_DOWN; }

	@Override
	protected int barX() { return 62; }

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
			int degrees = TileIndustrialDryer.COLD + (TileIndustrialDryer.HOT - TileIndustrialDryer.COLD) * container.heat / 1000;
			GuiUtils.drawHoveringText(Collections.singletonList(degrees + "/" + TileIndustrialDryer.HOT + " \u00b0C"), mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}
}
