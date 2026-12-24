package immersiveatomic.client;

import java.util.ArrayList;

import blusunrize.immersiveengineering.client.ClientUtils;
import blusunrize.immersiveengineering.client.gui.GuiIEContainerBase;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.gui.MachineContainer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Container;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * THE interface standard (05/12/2026, design/PADRAO-INTERFACE.md), shared by the machines redone in it: one graphite
 * panel 176 x 176, the machine row (inputs | arrow | outputs | energy at x 149) over our own graphite inventory.
 * The machine's sheet (textures/gui/<machine>_simple_gui.png, ferramentas/gui_padrao.py --jogo, same numbers) is the
 * background: panel, groove, arrow, the energy well and its frame, the inventory cells. Here, at run time: IE's cell
 * insides, IE's slot and tank frames (tinted 0.8), our frames over them (the tanks' last, over IE's gauge), the fluid
 * and the energy. Tooltips: IE's tank basics, a hint on an empty machine slot, the energy; the arrow is JEI's.
 */
public abstract class GuiStandard extends GuiIEContainerBase
{
	static final String IE = "immersiveengineering:textures/gui/refinery.png";
	public static final int WIDTH = 176, HEIGHT = 176, INV_X = 8, INV_Y = 94;
	public static final int TANK_Y = 18, SLOT_Y = 33, ARROW_Y = 36, ARROW_W = 19, ARROW_H = 13;
	static final int ENERGY_X = 149, ENERGY_Y = 19, ENERGY_W = 11, ENERGY_H = 50;
	/** The supply wells (oil, wash water), slim like the energy's, 12 px apart from the left margin; with them the energy goes to the right margin. */
	public static final int WELL_X = 8, WELL_STEP = 12, WELL_Y = 19, WELL_W = 11, WELL_H = 50;
	static final int ENERGY_RIGHT = 157;
	static final int[] IE_SLOT = {35, 13, 20, 20}, IE_TANK = {11, 18, 20, 51};

	final String sheet, key;
	final int arrowX;
	final int[] tankX, slotX;
	final String[] slotTips;

	/**
	 * @param machine  the machine's name: its sheet <machine>_simple_gui.png and its lang keys gui.immersiveatomic.<machine>.
	 * @param arrowX   the arrow, which fills with the batch; -1: its arrow is not the standard's
	 * @param tankX    the tanks' frame x, in the order tanks() gives them
	 * @param slotX    the machine slots' frame x (the item at +2, y SLOT_Y + 2), in the container's slot order
	 * @param slotTips each machine slot's hint key (under gui.immersiveatomic.<machine>.), shown while it is empty
	 */
	protected GuiStandard(Container container, String machine, int arrowX, int[] tankX, int[] slotX, String[] slotTips)
	{
		super(container);
		this.sheet = ImmersiveAtomic.MODID + ":textures/gui/" + machine + "_simple_gui.png";
		this.key = "gui.immersiveatomic." + machine + ".";
		this.arrowX = arrowX;
		this.tankX = tankX;
		this.slotX = slotX;
		this.slotTips = slotTips;
		xSize = WIDTH;
		ySize = HEIGHT;
	}

	/** The client copies of the tanks, in tankX's order. */
	protected abstract FluidTank[] tanks();

	/** The client copies of the supplies in the wells at the left; the wells themselves are in the sheet. */
	protected FluidTank[] wells() { return new FluidTank[0]; }

	protected abstract int energy();

	protected abstract int energyCapacity();

	protected int slotY(int slot) { return SLOT_Y; }
	protected int tankY() { return TANK_Y; }
	protected int energyX() { return wells().length > 0 ? ENERGY_RIGHT : ENERGY_X; }
	protected int energyY() { return ENERGY_Y; }
	protected int energyHeight() { return ENERGY_H; }
	protected int wellX(int well) { return WELL_X + well * WELL_STEP; }
	protected int wellY() { return WELL_Y; }
	protected int wellHeight() { return WELL_H; }
	/** The inventory's top, for a taller interface (ySize), and the lying well's left. */
	protected int invY() { return INV_Y; }
	protected int barX() { return BAR_X; }

	/** IE's pieces and our rings round the slots (the tanks' rings come last). */
	protected void drawFrames()
	{
		ClientUtils.bindTexture(IE);
		GuiGraphite.ieTint();
		for(int r = 0; r < 4; r++)
			for(int c = 0; c < 9; c++)
				drawTexturedModalRect(guiLeft + INV_X + c * 18, guiTop + invY() + (r < 3 ? r * 18 : 58), 37, 15, 16, 16);
		for(int i = 0; i < slotX.length; i++)
			drawTexturedModalRect(guiLeft + slotX[i], guiTop + slotY(i), IE_SLOT[0], IE_SLOT[1], IE_SLOT[2], IE_SLOT[3]);
		for(int x : tankX)
			drawTexturedModalRect(guiLeft + x, guiTop + tankY(), IE_TANK[0], IE_TANK[1], IE_TANK[2], IE_TANK[3]);
		GuiGraphite.endTint();
		for(int i = 0; i < slotX.length; i++)
			GuiGraphite.slotRing(guiLeft + slotX[i], guiTop + slotY(i));
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		GlStateManager.color(1, 1, 1, 1);
		GlStateManager.enableBlend();
		ClientUtils.bindTexture(sheet);
		Gui.drawModalRectWithCustomSizedTexture(guiLeft, guiTop, 0, 0, xSize, ySize, 256, 256);

		int done = arrowX < 0 ? 0 : ((MachineContainer)inventorySlots).arrow;
		if(done > 0)
		{
			ClientUtils.bindTexture(GuiGraphite.SHEET);
			GuiGraphite.arrow(guiLeft + arrowX, guiTop + ARROW_Y + tankY() - TANK_Y, done);
		}

		// IE's pieces, a little darker: the inventory cells' inside (the cells are ours, in the sheet), slots, tanks
		drawFrames();
		GlStateManager.color(1, 1, 1, 1);
		FluidTank[] tanks = tanks();
		for(int i = 0; i < tanks.length; i++)
			ClientUtils.handleGuiTank(tanks[i], guiLeft + tankX[i] + 2, guiTop + tankY() + 2, 16, 47, 177, 31, 20, 51, mx, my, IE, null);
		for(int x : tankX)                // our frames last: IE's gauge overlay is drawn over the frame and would hide them
			GuiGraphite.tankRing(guiLeft + x, guiTop + tankY());
		GlStateManager.color(1, 1, 1, 1);

		int eh = (int)((energyHeight() - 4) * (energy() / (float)Math.max(1, energyCapacity())));
		if(eh > 0)
			ClientUtils.drawGradientRect(guiLeft + energyX() + 2, guiTop + energyY() + energyHeight() - 2 - eh,
					guiLeft + energyX() + ENERGY_W - 2, guiTop + energyY() + energyHeight() - 2, 0xffb51500, 0xff600b00);
		GlStateManager.color(1, 1, 1, 1);
		// the supplies inside their wells (7 wide, as the energy's red), from the bottom
		FluidTank[] wells = wells();
		for(int i = 0; i < wells.length; i++)
		{
			int h = (int)((wellHeight() - 4) * wells[i].getFluidAmount() / (float)wells[i].getCapacity());
			if(h > 0)
				ClientUtils.drawRepeatedFluidSprite(wells[i].getFluid(), guiLeft + wellX(i) + 2, guiTop + wellY() + wellHeight() - 2 - h, 7, h);
		}
		GlStateManager.color(1, 1, 1, 1);
	}

	/** The well lying over the arrow (a rotation, a heat), in the sheets that have one (gui_padrao.py, rpm). */
	static final int BAR_X = 56, BAR_Y = 8, BAR_W = 40, BAR_H = 11;

	/** Filled so many thousandths with the energy's gradient, dark to bright, column by column. */
	void lyingBar(int thousandths)
	{
		int full = Math.round((BAR_W - 4) * thousandths / 1000F);
		for(int i = 0; i < full; i++)
		{
			float k = i / (float)(BAR_W - 5);
			int c = 0xff000000 | (int)(0x60 + (0xb5 - 0x60) * k) << 16 | (int)(0x0b + (0x15 - 0x0b) * k) << 8;
			drawRect(guiLeft + barX() + 2 + i, guiTop + BAR_Y + 2, guiLeft + barX() + 3 + i, guiTop + BAR_Y + BAR_H - 2, c);
		}
		GlStateManager.color(1, 1, 1, 1);
	}

	boolean over(int mx, int my, int x, int y, int w, int h)
	{
		return mx >= guiLeft + x && mx < guiLeft + x + w && my >= guiTop + y && my < guiTop + y + h;
	}

	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		ArrayList<String> tip = new ArrayList<>();
		FluidTank[] tanks = tanks();
		for(int i = 0; i < tanks.length; i++)       // only IE's basics: "Empty" or the fluid's name, and the amount
			ClientUtils.handleGuiTank(tanks[i], guiLeft + tankX[i] + 2, guiTop + tankY() + 2, 16, 47, 177, 31, 20, 51, mx, my, IE, tip);
		FluidTank[] wells = wells();
		for(int i = 0; i < wells.length; i++)
			if(over(mx, my, wellX(i), wellY(), WELL_W, wellHeight()))
			{
				if(wells[i].getFluid() == null)
					tip.add(I18n.format("gui.immersiveengineering.empty"));
				else
					ClientUtils.addFluidTooltip(wells[i].getFluid(), tip, wells[i].getCapacity());
			}
		for(int i = 0; i < slotX.length; i++)
			if(over(mx, my, slotX[i] + 2, slotY(i) + 2, 16, 16) && inventorySlots.getSlot(i).getStack().isEmpty())
				tip.add(I18n.format(key + slotTips[i]));
		if(over(mx, my, energyX(), energyY(), ENERGY_W, energyHeight()))
			tip.add(energy() + "/" + energyCapacity() + " IF");
		if(!tip.isEmpty())
		{
			GuiUtils.drawHoveringText(tip, mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}
}
