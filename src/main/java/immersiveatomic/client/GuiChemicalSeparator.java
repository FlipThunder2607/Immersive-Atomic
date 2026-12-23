package immersiveatomic.client;

import java.util.ArrayList;

import blusunrize.immersiveengineering.client.ClientUtils;
import immersiveatomic.common.block.TileChemicalSeparator;
import immersiveatomic.common.gui.ContainerChemicalSeparator;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * Interface of the Chemical Separation Unit in THE standard (approved 16/12/2026, gui_padrao.py chemical_separator): the
 * extraction solvent in a slim well at the left (a supply, mostly recycled), crude and stripping solution | arrow |
 * chemical effluent, purified solution | energy at the right margin. Pipes only. The settlers and mixers show on the
 * model (their windows), not here.
 */
public class GuiChemicalSeparator extends GuiStandard
{
	static final int[] TANK_X = {27, 51, 104, 128};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 78;
	public static final int WELL_X = 8, WELL_Y = 19, WELL_H = 50;
	static final int ENERGY_RIGHT = 157;

	final ContainerChemicalSeparator container;

	public GuiChemicalSeparator(ContainerChemicalSeparator container)
	{
		super(container, "chemical_separator", ARROW_X, TANK_X, new int[0], new String[0]);
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.crude, container.stripping, container.effluent, container.purified};
	}

	@Override
	protected int energy()
	{
		return container.energy();
	}

	@Override
	protected int energyCapacity()
	{
		return TileChemicalSeparator.ENERGY_CAPACITY;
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
		// the solvent inside its well (7 wide, as the energy's red), from the bottom
		FluidTank s = container.solvent;
		int h = (int)((WELL_H - 4) * s.getFluidAmount() / (float)s.getCapacity());
		if(h > 0)
			ClientUtils.drawRepeatedFluidSprite(s.getFluid(), guiLeft + WELL_X + 2, guiTop + WELL_Y + WELL_H - 2 - h, 7, h);
		GlStateManager.color(1, 1, 1, 1);
	}

	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		if(!over(mx, my, WELL_X, WELL_Y, 11, WELL_H))
			return;
		// IE's basics, as the tanks: the fluid's name and the amount, or "Empty"
		ArrayList<String> tip = new ArrayList<>();
		FluidTank s = container.solvent;
		if(s.getFluid() == null)
			tip.add(I18n.format("gui.immersiveengineering.empty"));
		else
			ClientUtils.addFluidTooltip(s.getFluid(), tip, s.getCapacity());
		GuiUtils.drawHoveringText(tip, mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
		RenderHelper.enableGUIStandardItemLighting();
	}
}
