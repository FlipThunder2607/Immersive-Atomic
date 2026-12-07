package immersiveatomic.client;

import java.util.ArrayList;

import blusunrize.immersiveengineering.client.ClientUtils;
import blusunrize.immersiveengineering.client.gui.GuiIEContainerBase;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileDeconversionUnit;
import immersiveatomic.common.gui.ContainerDeconversionUnit;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * Interface of the Deconversion Unit, v8 (05/12/2026): nothing drawn of the machine and no animation (the user: "only
 * what matters: tanks, energy and the waste output"); no container slots (pipes only), as IP's high-pressure refinery:
 *   UF6 tank | steam tank  ->  HF tank | the waste (oxide) slot | energy
 * Our sheet (textures/gui/deconversion_unit_gui.png, made by ferramentas/gui_desconversao_v8_simples.py --jogo with the
 * same numbers) is the background: one graphite panel, the machine over our own inventory (the wiki's gold line between
 * them), the gold-rimmed arrow and the energy well with its frame. IE's slot, tanks and cell insides are drawn over it
 * here, our mid-grey frames over IE's. The state, the cycle's progress and
 * the redstone mode are in the arrow's tooltip.
 */
public class GuiDeconversionUnit extends GuiIEContainerBase
{
	static final String IE = "immersiveengineering:textures/gui/refinery.png";
	static final String SHEET = ImmersiveAtomic.MODID + ":textures/gui/deconversion_unit_gui.png";
	static final int SHEET_SIZE = 256;

	// Layout (same as gui_desconversao_v8_simples.py)
	static final int[] TANK_X = {16, 40, 93};
	static final int TANK_Y = 18;
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 67, ARROW_Y = 36, ARROW_W = 19, ARROW_H = 13;
	static final int ENERGY_X = 149, ENERGY_Y = 19, ENERGY_W = 11, ENERGY_H = 50;

	// IE's pieces in refinery.png
	static final int[] IE_SLOT = {35, 13, 20, 20}, IE_TANK = {11, 18, 20, 51};

	final ContainerDeconversionUnit container;

	public GuiDeconversionUnit(ContainerDeconversionUnit container)
	{
		super(container);
		this.container = container;
		xSize = ContainerDeconversionUnit.WIDTH;
		ySize = ContainerDeconversionUnit.HEIGHT;
	}

	void piece(int[] p, int x, int y)
	{
		drawTexturedModalRect(guiLeft + x, guiTop + y, p[0], p[1], p[2], p[3]);
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		GlStateManager.color(1, 1, 1, 1);
		GlStateManager.enableBlend();
		ClientUtils.bindTexture(SHEET);
		Gui.drawModalRectWithCustomSizedTexture(guiLeft, guiTop, 0, 0, xSize, ySize, SHEET_SIZE, SHEET_SIZE);

		// IE's pieces, a little darker: the inventory cells' inside (the cells are ours, in the sheet), the slot, the tanks
		ClientUtils.bindTexture(IE);
		GuiGraphite.ieTint();
		for(int r = 0; r < 4; r++)
			for(int c = 0; c < 9; c++)
				drawTexturedModalRect(guiLeft + ContainerDeconversionUnit.INV_X + c * 18, guiTop + ContainerDeconversionUnit.INV_Y + (r < 3 ? r * 18 : 58), 37, 15, 16, 16);
		for(int[] p : ContainerDeconversionUnit.SLOT_XY)
			piece(IE_SLOT, p[0] - 2, p[1] - 2);     // the waste slot: just the slot, no mark
		for(int x : TANK_X)
			piece(IE_TANK, x, TANK_Y);
		GuiGraphite.endTint();
		for(int[] p : ContainerDeconversionUnit.SLOT_XY)                 // our rings over IE's frames (option A, 05/12)
			GuiGraphite.slotRing(guiLeft + p[0] - 2, guiTop + p[1] - 2);
		GlStateManager.color(1, 1, 1, 1);
		FluidTank[] tanks = {container.uf6, container.steam, container.hf};
		for(int i = 0; i < 3; i++)
			ClientUtils.handleGuiTank(tanks[i], guiLeft + TANK_X[i] + 2, guiTop + TANK_Y + 2, 16, 47, 177, 31, 20, 51, mx, my, IE, null);
		for(int x : TANK_X)            // the rings last: IE's gauge overlay is drawn over the frame and would hide them
			GuiGraphite.tankRing(guiLeft + x, guiTop + TANK_Y);
		GlStateManager.color(1, 1, 1, 1);

		// Energy (IE's red gradient, inside IE's 7 px)
		int eh = (int)((ENERGY_H - 4) * (container.energy / (float)TileDeconversionUnit.ENERGY_CAPACITY));
		if(eh > 0)
			ClientUtils.drawGradientRect(guiLeft + ENERGY_X + 2, guiTop + ENERGY_Y + ENERGY_H - 2 - eh, guiLeft + ENERGY_X + ENERGY_W - 2, guiTop + ENERGY_Y + ENERGY_H - 2, 0xffb51500, 0xff600b00);
		GlStateManager.color(1, 1, 1, 1);
	}

	boolean over(int mx, int my, int x, int y, int w, int h)
	{
		return mx >= guiLeft + x && mx < guiLeft + x + w && my >= guiTop + y && my < guiTop + y + h;
	}

	static final String K = "gui.immersiveatomic.deconversion_unit.";

	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		ArrayList<String> tip = new ArrayList<>();
		FluidTank[] tt = {container.uf6, container.steam, container.hf};
		for(int i = 0; i < 3; i++)       // only IE's basics: "Empty" or the fluid's name, and the amount (the user, 05/12)
			ClientUtils.handleGuiTank(tt[i], guiLeft + TANK_X[i] + 2, guiTop + TANK_Y + 2, 16, 47, 177, 31, 20, 51, mx, my, IE, tip);
		// the arrow: only JEI's own "Show all recipes" (the user, 05/12)
		String[] slotTips = {"oxide"};
		int[][] xy = ContainerDeconversionUnit.SLOT_XY;
		for(int i = 0; i < xy.length; i++)
			if(over(mx, my, xy[i][0], xy[i][1], 16, 16) && container.getSlot(i).getStack().isEmpty())
				tip.add(I18n.format(K + slotTips[i]));
		if(over(mx, my, ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H))
		{
			tip.add(container.energy + "/" + TileDeconversionUnit.ENERGY_CAPACITY + " IF");
			tip.add("§7" + I18n.format(K + "energy", TileDeconversionUnit.ENERGY_PER_TICK));
		}
		if(!tip.isEmpty())
		{
			// Long lines wrap, and the tooltip stays on the screen
			GuiUtils.drawHoveringText(tip, mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}
}
