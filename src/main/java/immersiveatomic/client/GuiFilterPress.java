package immersiveatomic.client;

import java.util.ArrayList;

import blusunrize.immersiveengineering.client.ClientUtils;
import immersiveatomic.common.block.TileFilterPress;
import immersiveatomic.common.gui.ContainerFilterPress;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * Interface of the Filtration Unit in THE standard (approved 14/12/2026, gui_padrao.py filter_press): the supplies in two
 * slim wells at the left (wash water, hydraulic fluid), slurry | arrow | crude solution, chemical effluent, the residue
 * slot | energy at the right margin. Nothing about the cloths: their state shows on the model (RenderFilterPress).
 */
public class GuiFilterPress extends GuiStandard
{
	static final int[] TANK_X = {35, 84, 108}, SLOT_X = {132};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 60;
	static final int WELL_Y = 19, WELL_H = 50, ENERGY_RIGHT = 157;
	static final int[] WELL_X = {8, 20};

	final ContainerFilterPress container;

	public GuiFilterPress(ContainerFilterPress container)
	{
		super(container, "filter_press", TANK_X, SLOT_X, new String[]{"residue"});
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.storage, container.solution, container.effluent};
	}

	FluidTank[] wells()
	{
		return new FluidTank[]{container.wash, container.hydraulic};
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileFilterPress.ENERGY_CAPACITY;
	}

	@Override
	protected int energyX()
	{
		return ENERGY_RIGHT;
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		super.drawGuiContainerBackgroundLayer(partialTicks, mx, my);
		// the supplies inside their wells (7 wide, as the energy's red), from the bottom
		FluidTank[] wells = wells();
		for(int i = 0; i < wells.length; i++)
		{
			int h = (int)((WELL_H - 4) * wells[i].getFluidAmount() / (float)wells[i].getCapacity());
			if(h > 0)
				ClientUtils.drawRepeatedFluidSprite(wells[i].getFluid(), guiLeft + WELL_X[i] + 2, guiTop + WELL_Y + WELL_H - 2 - h, 7, h);
		}
		GlStateManager.color(1, 1, 1, 1);
	}

	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		FluidTank[] wells = wells();
		for(int i = 0; i < wells.length; i++)
			if(over(mx, my, WELL_X[i], WELL_Y, 11, WELL_H))
			{
				// IE's basics, as the tanks: the fluid's name and the amount, or "Empty"
				ArrayList<String> tip = new ArrayList<>();
				if(wells[i].getFluid() == null)
					tip.add(net.minecraft.client.resources.I18n.format("gui.immersiveengineering.empty"));
				else
					ClientUtils.addFluidTooltip(wells[i].getFluid(), tip, wells[i].getCapacity());
				GuiUtils.drawHoveringText(tip, mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
				RenderHelper.enableGUIStandardItemLighting();
			}
	}
}
