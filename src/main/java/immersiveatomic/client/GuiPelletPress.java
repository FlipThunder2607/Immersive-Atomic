package immersiveatomic.client;

import static immersiveatomic.common.gui.ContainerPelletPress.*;

import blusunrize.immersiveengineering.client.ClientUtils;
import blusunrize.immersiveengineering.client.gui.GuiIEContainerBase;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAAssembly;
import immersiveatomic.common.IAFuel;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.PelletPressRecipe;
import immersiveatomic.common.PressLot;
import immersiveatomic.common.block.TilePelletPress;
import immersiveatomic.common.gui.ContainerPelletPress;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.Slot;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * The Pellet Press' console (09/12/2026, the user's approved sketch), the Reconversion Unit's kind: on the green phosphor screen what
 * came in, the press at work with its mode and three stages, the boat's 64 places and the oil; under it the energy, the material and
 * its die, the lamp and the keys (run, mode, empty), the modules, the products and the empty drums.
 * The sheet and these numbers: ferramentas/gui_prensa_console.py. The white sprites are tinted here.
 */
public class GuiPelletPress extends GuiIEContainerBase
{
	static final String SHEET = ImmersiveAtomic.MODID + ":textures/gui/pellet_press_gui.png", K = "gui.immersiveatomic.pellet_press.";
	static final int LIGHT = 0xff7de888, MID = 0xff469654, DARK = 0xff1f482a, GLASS = 0xff09130d, SHADE = 0xff347440, LEGEND = 0xffd8d9db, GREEN = 0xff6fd06a;
	public static final int SX = 12, SY = 13;
	static final int SW = 152, SH = 72;
	/** The screen's columns: x, width. */
	static final int[] IN = {4, 35}, PRESS = {43, 44}, LOT = {90, 31}, OIL_BAR = {124, 24};
	/** The three stages' bars and the boat's places. */
	public static final int STAGE_X = 45, STAGE_Y = 63, STAGE_W = 12, STAGE_STEP = 14;
	static final int BOAT_X = 94, BOAT_Y = 19;
	static final int KEY_Y = 124, KEY_W = 17, KEY_H = 14;
	/** The keys: run, mode, empty. Their messages are ContainerPelletPress', in the same order. */
	static final int[] KEY_X = {63, 82, 101};
	/** Legends (run, pause, swap, empty): width, height. */
	static final int[][] LEGENDS = {{6, 6}, {5, 6}, {8, 6}, {8, 6}};
	static final int LAMP_X = 82, LAMP_Y = 98, ENERGY_X = 12, ENERGY_Y = 94, ENERGY_W = GuiStandard.ENERGY_W, ENERGY_H = GuiStandard.ENERGY_H;

	final ContainerPelletPress container;
	int pressed = -1;

	public GuiPelletPress(ContainerPelletPress container)
	{
		super(container);
		this.container = container;
		xSize = WIDTH;
		ySize = HEIGHT;
	}

	boolean over(int mx, int my, int x, int y, int w, int h)
	{
		return mx >= guiLeft + x && mx < guiLeft + x + w && my >= guiTop + y && my < guiTop + y + h;
	}

	@Override
	protected void mouseClicked(int mx, int my, int button) throws IOException
	{
		for(int k = 0; button == 0 && k < KEY_X.length; k++)
			if(over(mx, my, KEY_X[k], KEY_Y, KEY_W, KEY_H))
			{
				pressed = k;
				mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1F));
				mc.playerController.sendEnchantPacket(container.windowId, k);
				return;
			}
		super.mouseClicked(mx, my, button);
	}

	@Override
	protected void mouseReleased(int mx, int my, int button)
	{
		pressed = -1;
		super.mouseReleased(mx, my, button);
	}

	// ---------- drawing ----------
	void sprite(int x, int y, int u, int v, int w, int h, int argb)
	{
		GlStateManager.color((argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, 1);
		Gui.drawModalRectWithCustomSizedTexture(guiLeft + x, guiTop + y, u, v, w, h, 256, 256);
	}

	/** On the screen. */
	void rect(int x, int y, int w, int h, int argb)
	{
		if(w <= 0 || h <= 0)
			return;
		drawRect(guiLeft + SX + x, guiTop + SY + y, guiLeft + SX + x + w, guiTop + SY + y + h, argb);
		GlStateManager.enableBlend();          // drawRect leaves it off
	}

	/** On the screen; the sheet must be bound. */
	void text(String s, int x, int y, int argb)
	{
		PhosphorText.draw(s, guiLeft + SX + x, guiTop + SY + y, argb, 246, 256, 256);
	}

	void centred(String s, int[] column, int y, int argb)
	{
		text(s, column[0] + (column[1] + 1 - PhosphorText.width(s)) / 2, y, argb);
	}

	boolean lot()
	{
		return container.value(LOT_MODE) > 0;
	}

	/** The mode shown: the lot's, or the next one's when there is none. */
	boolean fast()
	{
		return lot() ? container.value(LOT_MODE) == 2 : container.value(FAST) != 0;
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		GlStateManager.enableBlend();
		ClientUtils.bindTexture(SHEET);
		sprite(0, 0, 0, 0, xSize, ySize, -1);
		ClientUtils.bindTexture(GuiStandard.IE);          // IE's cells, as on every interface
		GuiGraphite.ieTint();
		for(Slot cell : container.inventorySlots)
			drawTexturedModalRect(guiLeft + cell.xPos, guiTop + cell.yPos, 37, 15, 16, 16);
		drawTexturedModalRect(guiLeft + LAMP_X + 1, guiTop + LAMP_Y + 1, 37, 15, 16, 16);
		int[] framed = {TilePelletPress.SLOT_IN, TilePelletPress.SLOT_PRODUCT, TilePelletPress.SLOT_DRUM};          // in and out: the standard's frame
		for(int i : framed)
			drawTexturedModalRect(guiLeft + AT[i][0] - 2, guiTop + AT[i][1] - 2, GuiStandard.IE_SLOT[0], GuiStandard.IE_SLOT[1], GuiStandard.IE_SLOT[2], GuiStandard.IE_SLOT[3]);
		GuiGraphite.endTint();
		for(int i : framed)
			GuiGraphite.slotRing(guiLeft + AT[i][0] - 2, guiTop + AT[i][1] - 2);
		int eh = (int)((ENERGY_H - 4) * Math.min(1, container.energy() / (float)TilePelletPress.ENERGY_CAPACITY));
		if(eh > 0)
			ClientUtils.drawGradientRect(guiLeft + ENERGY_X + 2, guiTop + ENERGY_Y + ENERGY_H - 2 - eh, guiLeft + ENERGY_X + ENERGY_W - 2, guiTop + ENERGY_Y + ENERGY_H - 2, 0xffb51500, 0xff600b00);
		GlStateManager.enableBlend();

		ClientUtils.bindTexture(SHEET);
		for(int k = 0; k < KEY_X.length; k++)
		{
			int down = pressed == k ? 1 : 0, l = k > 0 ? k + 1 : container.value(RUNNING) != 0 ? 1 : 0;
			boolean live = k != 2 || lot(), lit = l == 1 || k == 2 && container.value(EMPTYING) != 0;
			if(down == 1)
				sprite(KEY_X[k], KEY_Y, 199, 124, KEY_W, KEY_H, -1);
			int lx = KEY_X[k] + (KEY_W - LEGENDS[l][0]) / 2 + down, ly = KEY_Y + (KEY_H - LEGENDS[l][1]) / 2 + down;
			if(live)
				sprite(lx, ly + 1, 180 + 10 * l, 114, LEGENDS[l][0], LEGENDS[l][1], 0xff28292b);
			sprite(lx, ly, 180 + 10 * l, 114, LEGENDS[l][0], LEGENDS[l][1], !live ? 0xff404143 : lit ? GREEN : LEGEND);
		}
		sprite(LAMP_X + 3, LAMP_Y + 3, 179 + 12 * Math.max(0, container.value(LAMP)), 141, 12, 12, -1);
		ghost(TilePelletPress.SLOT_DIE, "fuel_pellet_die");
		ghost(TilePelletPress.SLOT_PRESS, "assembly_module_press");
		ghost(TilePelletPress.SLOT_PICK, "assembly_module_pick_and_place");
		screen();
		GlStateManager.color(1, 1, 1, 1);
	}

	/** What an empty slot waits for, faint. */
	void ghost(int slot, String icon)
	{
		if(container.getSlot(slot).getHasStack())
			return;
		ClientUtils.bindTexture(ImmersiveAtomic.MODID + ":textures/items/" + icon + ".png");
		GlStateManager.enableBlend();
		GlStateManager.color(0.6F, 0.6F, 0.6F, 0.28F);
		Gui.drawModalRectWithCustomSizedTexture(guiLeft + AT[slot][0], guiTop + AT[slot][1], 0, 0, 16, 16, 16, 16);
	}

	void screen()
	{
		int state = container.value(STATE), stage = container.value(STAGE), units = container.value(UNITS), left = container.value(LEFT), made = container.value(PRESSED);
		boolean work = state == TilePelletPress.STATE_RUNNING, drum = container.value(DRUM) != 0, pressing = lot() && stage == PressLot.PRESSING && made < container.value(TOTAL);
		Slot in = container.getSlot(TilePelletPress.SLOT_IN);
		// the plain shapes first, then the sprites: one texture bind
		int level = drum ? Math.min(11, lot() ? (left * 11 + units - 1) / Math.max(1, units) : 11) : 0;
		rect(17, 35 - level, 8, level, MID);
		int stroke = pressing && work && mc.world.getTotalWorldTime() % 20 > 12 ? 4 : 0;          // the upper punch comes down on the die
		rect(62, 20, 6, 5 + stroke, LIGHT);
		rect(60, 25 + stroke, 10, 4, LIGHT);
		rect(60, 37, 10, 5, pressing ? LIGHT : DARK);
		for(int i = 0; i < 3 && lot(); i++)
			rect(STAGE_X + STAGE_STEP * i, STAGE_Y, i < stage ? STAGE_W : i == stage ? STAGE_W * container.value(PROGRESS) / 1000 : 0, 5, work ? LIGHT : MID);
		int h = Math.min(30, (int)Math.ceil(30 * container.value(OIL) / (float)TilePelletPress.TANK_CAPACITY));
		rect(131, 49 - h, 9, h, MID);
		if(h > 0)
		{
			rect(131, 49 - h, 9, 1, LIGHT);
			rect(139, 50 - h, 1, h - 1, SHADE);
		}
		for(int k = 9; k < 32; k += 8)
			rect(130, 17 + k, 3, 1, h >= 32 - k ? GLASS : MID);

		ClientUtils.bindTexture(SHEET);
		if(drum)
			sprite(SX + 15, SY + 23, 198, 96, 12, 14, LIGHT);
		else
			sprite(SX + 13, SY + 21, 180, 96, 16, 16, lot() || in.getHasStack() ? LIGHT : DARK);
		centred(lot() ? left + "/" + units : "X" + in.getStack().getCount(), IN, 42, LIGHT);
		centred(I18n.format(K + (drum ? "drum" : "loose")), IN, 53, MID);
		centred(I18n.format(K + "mode." + (fast() ? 1 : 0)), PRESS, 54, LIGHT);
		int rows = made / 8, rest = made % 8;          // the boat fills up place by place
		sprite(SX + BOAT_X, SY + BOAT_Y, 216, 76, 24, 3 * rows, LIGHT);
		sprite(SX + BOAT_X, SY + BOAT_Y + 3 * rows, 216, 76, 3 * rest, rest > 0 ? 3 : 0, LIGHT);
		centred(made + "/" + (lot() ? container.value(TOTAL) : fast() ? PressLot.products(PressLot.BOAT, 1, true) : PressLot.BOAT), LOT, 53, made > 0 ? LIGHT : MID);
		centred(I18n.format(K + "lot"), LOT, 62, MID);
		centred(I18n.format(K + "oil"), OIL_BAR, 53, MID);
		// steady at work or paused; waiting or stopped, it blinks
		if(work || state == TilePelletPress.STATE_PAUSED || mc.world.getTotalWorldTime() % 20 < 13)
			text(I18n.format(K + (work ? container.value(EMPTYING) != 0 ? "emptying" : "stage." + stage : "short." + state)), 4, 5, LIGHT);
		String grade = container.value(GRADE) <= 0 ? "" : IAFuel.GRADES[Math.min(IAFuel.GRADES.length, container.value(GRADE)) - 1], product = product();
		text(grade, 100 - PhosphorText.width(grade), 5, MID);
		text(product, 148 - PhosphorText.width(product), 5, LIGHT);
		for(int x = 0; x < SW; x += 34)          // the scan lines
			sprite(SX + x, SY, 180, 0, Math.min(34, SW - x), SH, -1);
	}

	/** What the die makes, in one word. */
	String product()
	{
		PelletPressRecipe r = PelletPressRecipe.ofDie(container.getSlot(TilePelletPress.SLOT_DIE).getStack());
		return r == null ? "" : r.output.getItem() == IAFuel.itemGreenPellet ? I18n.format(K + "pellet") : r.output.getItem() == IAAssembly.itemSiliconWafer ? I18n.format(K + "wafer") : "";
	}

	// ---------- tooltips ----------
	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		List<String> tip = new ArrayList<>();
		for(int i = 0; i < KEY_X.length; i++)
			if(over(mx, my, KEY_X[i], KEY_Y, KEY_W, KEY_H))
			{
				tip.add(I18n.format(K + "key." + (i == 0 && container.value(RUNNING) != 0 ? 3 : i)));
				if(i == 1)
				{
					tip.add("§7" + I18n.format(K + "next", I18n.format(K + "mode_name." + container.value(FAST))));
					tip.add("§7" + I18n.format(K + "mode_info." + container.value(FAST)));
				}
				else if(i == 2)
					tip.add("§7" + I18n.format(K + "empty_info"));
			}
		if(over(mx, my, SX + OIL_BAR[0], SY + 17, OIL_BAR[1], 43))
		{
			tip.add(new FluidStack(IAPlantFluids.lubricatingOil, 1).getLocalizedName());
			tip.add("§7" + container.value(OIL) + "/" + TilePelletPress.TANK_CAPACITY + " mB");
			tip.add("§7" + I18n.format("gui.immersiveatomic.reconversion_unit.oil_info"));
		}
		for(int i = 0; i < MACHINE_SLOTS; i++)
			if(over(mx, my, AT[i][0], AT[i][1], 16, 16) && !container.getSlot(i).getHasStack() && mc.player.inventory.getItemStack().isEmpty())
			{
				tip.add(I18n.format(K + "slot." + i));
				if(i == TilePelletPress.SLOT_PRESS || i == TilePelletPress.SLOT_PICK)
					tip.add("§7" + I18n.format(K + "module_info"));
			}
		if(over(mx, my, LAMP_X + 1, LAMP_Y + 1, 16, 16))
			tip.add(I18n.format(K + "state." + container.value(STATE)));
		if(over(mx, my, ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H))
			tip.add(container.energy() + "/" + TilePelletPress.ENERGY_CAPACITY + " IF");
		if(!tip.isEmpty())
		{
			GuiUtils.drawHoveringText(tip, mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}
}
