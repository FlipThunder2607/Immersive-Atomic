package immersiveatomic.client;

import java.util.Collections;

import immersiveatomic.common.block.TileDownsCell;
import immersiveatomic.common.gui.ContainerDownsCell;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.client.config.GuiUtils;

/** Interface of the Downs Cell in THE standard (gui_padrao.py downs_cell): salt over the flux | arrow | liquid sodium, chlorine | energy. Over the row, 4 pixels lower for it, the bath's temperature. */
public class GuiDownsCell extends GuiStandard
{
	public static final int ROW_DOWN = GuiEnrichmentUnit.ROW_DOWN;
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 54;

	final ContainerDownsCell container;

	public GuiDownsCell(ContainerDownsCell container)
	{
		super(container, "downs_cell", ARROW_X, new int[]{80, 104}, ContainerDownsCell.SLOT_X, new String[]{"salt", "flux"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.sodium, container.chlorine};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileDownsCell.ENERGY_CAPACITY;
	}

	@Override
	protected int slotY(int slot) { return ContainerDownsCell.SLOT_Y[slot]; }

	@Override
	protected int tankY() { return TANK_Y + ROW_DOWN; }

	@Override
	protected int energyY() { return ENERGY_Y + ROW_DOWN; }

	@Override
	protected int barX() { return 44; }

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
			int hot = container.getSlot(1).getHasStack() ? TileDownsCell.FLUX_HOT : TileDownsCell.HOT, degrees = TileDownsCell.COLD + (hot - TileDownsCell.COLD) * container.heat / 1000;
			GuiUtils.drawHoveringText(Collections.singletonList(degrees + "/" + hot + " \u00b0C"), mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}
}
