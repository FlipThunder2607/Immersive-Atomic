package immersiveatomic.client;

import java.util.Collections;

import immersiveatomic.common.block.TileHydrofluorinator;
import immersiveatomic.common.gui.ContainerHydrofluorinator;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * Interface of the Hydrofluorinator in THE standard: the powder, acid | arrow | the green salt, dilute acid | energy. Over the row, which
 * stands 4 pixels lower for it, the reactors' heat, as the Enrichment Unit's rotation.
 */
public class GuiHydrofluorinator extends GuiStandard
{
	public static final int ROW_DOWN = GuiEnrichmentUnit.ROW_DOWN;
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 66;

	final ContainerHydrofluorinator container;

	public GuiHydrofluorinator(ContainerHydrofluorinator container)
	{
		super(container, "hydrofluorinator", ARROW_X, new int[]{39, 116}, ContainerHydrofluorinator.SLOT_X, new String[]{"powder", "salt"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.acid, container.dilute};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileHydrofluorinator.ENERGY_CAPACITY;
	}

	@Override
	protected int slotY(int slot) { return ContainerHydrofluorinator.SLOT_Y[slot]; }

	@Override
	protected int tankY() { return TANK_Y + ROW_DOWN; }

	@Override
	protected int energyY() { return ENERGY_Y + ROW_DOWN; }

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
		if(over(mx, my, BAR_X, BAR_Y, BAR_W, BAR_H))
		{
			int degrees = TileHydrofluorinator.COLD + (TileHydrofluorinator.HOT - TileHydrofluorinator.COLD) * container.heat / 1000;
			GuiUtils.drawHoveringText(Collections.singletonList(degrees + "/" + TileHydrofluorinator.HOT + " \u00b0C"), mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}
}
