package immersiveatomic.client;

import java.util.Collections;

import immersiveatomic.common.block.TileHFKiln;
import immersiveatomic.common.gui.ContainerHFKiln;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * Interface of the HF Kiln in THE standard (GuiStandard, gui_padrao.py hf_kiln): the sulfuric acid, which both recipes use, in a slim
 * well at the left, fluorite slot, dilute acid | arrow | hydrofluoric acid, gypsum slot | energy. Pipes only: fluorite in and gypsum out are the only
 * container slots. Over the row, which stands 4 pixels lower for it, the drum's temperature.
 */
public class GuiHFKiln extends GuiStandard
{
	public static final int ROW_DOWN = GuiEnrichmentUnit.ROW_DOWN;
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

	@Override
	protected int barX() { return 68; }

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
			int degrees = TileHFKiln.COLD + (TileHFKiln.HOT - TileHFKiln.COLD) * container.heat / 1000;
			GuiUtils.drawHoveringText(Collections.singletonList(degrees + "/" + TileHFKiln.HOT + " \u00b0C"), mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}
}
