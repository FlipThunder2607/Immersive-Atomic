package immersiveatomic.client;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.client.ClientUtils;
import blusunrize.immersiveengineering.client.gui.GuiIEContainerBase;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.AssemblyStationRecipe;
import immersiveatomic.common.IAAssembly;
import immersiveatomic.common.block.TileAssemblyStation;
import immersiveatomic.common.gui.ContainerAssemblyStation;
import immersiveatomic.common.item.ItemStationModule;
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
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * The Modular Assembly Station's console (06/12/2026, the user's approved sketch gui_estacao_larga_previa.py), built as the Reconversion
 * Unit's: one graphite panel and a wide green phosphor screen, which only shows (the keys do everything). On it, left to right: the
 * blueprint's list (the cursor's row lit, a check on the chosen item), what the item under the cursor takes (held / needed), the item in
 * assembly with its progress and the five modules' life. Under it the blueprint and the jig, the supplies with the tapes or the tank (only
 * with the jig that uses them), the keys and the products; the reserves page changes only the supplies' and the products' places. The five
 * modules in use, the lamp and the energy stay beside the inventory. The sheet and these numbers: ferramentas/gui_estacao_console.py.
 */
public class GuiAssemblyStation extends GuiIEContainerBase
{
	static final String SHEET = ImmersiveAtomic.MODID + ":textures/gui/assembly_station_gui.png", K = "gui.immersiveatomic.assembly_station.";
	static final int SHEET_W = 512, SHEET_H = 256;
	static final int LIGHT = 0xff7de888, MID = 0xff469654, DARK = 0xff1f482a, ROW = 0xff12301b, GLASS = 0xff0b1710, LEGEND = 0xffd8d9db, GREEN = 0xff6fd06a;
	/** The glass; on it the list, the materials, the item in assembly. */
	static final int SX = 12, SY = 13, SW = 232, SH = 72, ROWS = 3, ROW_Y = 17, ROW_H = 17, LIST_W = 96, NAME_W = 64, IN_X = 107, IN_STEP = 41, NOW_X = 192, NOW_W = 36;
	/** Up, OK, down, run. */
	static final int[][] KEYS = {{140, 105}, {159, 105}, {140, 121}, {159, 121}};
	static final int KEY_W = 17, KEY_H = 14, UP = 0, OK = 1, RUN = 3;
	/** Legends (up, OK, down, run, pause): width, height. */
	static final int[][] LEGENDS = {{8, 4}, {8, 6}, {8, 4}, {6, 6}, {5, 6}};
	static final int PAUSE = 4;
	static final int TANK_X = 92, TANK_Y = 95, LAMP_X = 215, LAMP_Y = 179, ENERGY_X = 237, ENERGY_Y = 156, ENERGY_W = GuiStandard.ENERGY_W, ENERGY_H = GuiStandard.ENERGY_H;
	static final int TAB_X = 177, TAB_Y = 210, TAB_STEP = 36, TAB_W = 35, TAB_H = 22;
	/** The five places, each its own colour (the user, 22/11/2026): the jig decides which module goes in each; its reserves have the same colour. */
	static final int[] PLACE = {0xffe84434, 0xfff09a30, 0xffe8c030, 0xff5cc860, 0xff4a8ae0};
	/** What the console says it is doing; the lamp of each (1 green, 2 amber, 3 red). */
	static final String[] STATUS = {"paused", "assembling", "redstone", "no_power", "output_full", "no_blueprint", "choose_item", "no_jig", "wrong_jig", "no_module", "no_material"};
	static final int[] LAMPS = {3, 1, 3, 3, 3, 2, 2, 2, 3, 3, 2};
	/** What an item lacking or not at work keeps of its light on the screen. */
	static final float DIM = 0.42F;

	final ContainerAssemblyStation container;
	final TileAssemblyStation tile;
	final PhosphorIcons icons = new PhosphorIcons();
	/** The cursor on the list and the first row shown. */
	int cursor, top, pressed = -1;
	boolean cursorRead;

	public GuiAssemblyStation(ContainerAssemblyStation container)
	{
		super(container);
		this.container = container;
		this.tile = container.tile;
		xSize = ContainerAssemblyStation.WIDTH;
		ySize = ContainerAssemblyStation.HEIGHT;
	}

	@Override
	public void onGuiClosed()
	{
		super.onGuiClosed();
		icons.clear();
	}

	boolean over(int mx, int my, int x, int y, int w, int h)
	{
		return mx >= guiLeft + x && mx < guiLeft + x + w && my >= guiTop + y && my < guiTop + y + h;
	}

	boolean production()
	{
		return container.page == ContainerAssemblyStation.PAGE_PRODUCTION;
	}

	// ---------- the keys ----------
	void click()
	{
		mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1F));
	}

	void send(int id)
	{
		mc.playerController.sendEnchantPacket(container.windowId, id);
	}

	@Override
	protected void mouseClicked(int mx, int my, int button) throws IOException
	{
		if(button == 0)
		{
			for(int t = 0; t < 2; t++)
				if(over(mx, my, TAB_X + TAB_STEP * t, TAB_Y, TAB_W, TAB_H))
				{
					if(container.page != t)
						click();
					container.page = t;
					return;
				}
			for(int k = 0; k < KEYS.length; k++)
				if(over(mx, my, KEYS[k][0], KEYS[k][1], KEY_W, KEY_H))
				{
					click();
					pressed = k;
					press(k);
					return;
				}
		}
		super.mouseClicked(mx, my, button);
	}

	void press(int key)
	{
		List<AssemblyStationRecipe> r = tile.recipes();
		if(key == RUN)
			send(ContainerAssemblyStation.KEY_RUN);
		else if(key == OK)
		{
			if(cursor < r.size() && r.get(cursor).defined)
				send(cursor);
		}
		else
		{
			int to = cursor + (key == UP ? -1 : 1);
			if(to < 0 || to >= r.size())
				return;
			cursor = to;
			send(ContainerAssemblyStation.CURSOR + cursor);
		}
	}

	@Override
	protected void mouseReleased(int mx, int my, int button)
	{
		pressed = -1;
		super.mouseReleased(mx, my, button);
	}

	/** Without power the screen and the lamp are dark. */
	boolean lit()
	{
		return container.energy > 0;
	}

	/** Index in STATUS: the station's state, and for a waiting one what it waits for. */
	int status()
	{
		switch(container.state)
		{
			case TileAssemblyStation.STATE_RUNNING:
				return 1;
			case TileAssemblyStation.STATE_DISABLED:
				return 2;
			case TileAssemblyStation.STATE_NO_POWER:
				return 3;
			case TileAssemblyStation.STATE_OUTPUT_FULL:
				return 4;
			default:
				break;
		}
		if(!container.running)
			return 0;
		if(tile.inventory.getStackInSlot(TileAssemblyStation.SLOT_BLUEPRINT).isEmpty())
			return 5;
		if(container.selected < 0 || container.selected >= tile.recipes().size())
			return 6;
		if(tile.jig() < 0)
			return 7;
		if(!tile.jigMatches())
			return 8;
		for(int k = 0; k < TileAssemblyStation.MODULES; k++)
			if(!tile.moduleReady(k))
				return 9;
		return 10;
	}

	// ---------- drawing ----------
	void sprite(int x, int y, int u, int v, int w, int h, int argb)
	{
		GlStateManager.color((argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, 1);
		Gui.drawModalRectWithCustomSizedTexture(guiLeft + x, guiTop + y, u, v, w, h, SHEET_W, SHEET_H);
	}

	void rect(int x, int y, int w, int h, int argb)
	{
		if(w <= 0 || h <= 0)
			return;
		drawRect(guiLeft + x, guiTop + y, guiLeft + x + w, guiTop + y + h, argb);
		GlStateManager.enableBlend();          // drawRect leaves it off
	}

	void text(String s, int x, int y, int argb)
	{
		PhosphorText.draw(s, guiLeft + x, guiTop + y, argb, 246, SHEET_W, SHEET_H);
	}

	/** An item in the screen's green, with a share of its light; in its own colours when it has no flat texture. */
	void icon(ItemStack stack, int x, int y, float light)
	{
		if(stack.isEmpty())
			return;
		if(icons.bind(stack))
		{
			GlStateManager.color(0x7d / 255F * light, 0xe8 / 255F * light, 0x88 / 255F * light, 1);
			Gui.drawModalRectWithCustomSizedTexture(guiLeft + x, guiTop + y, 0, 0, 16, 16, 16, 16);
			return;
		}
		RenderHelper.enableGUIStandardItemLighting();
		itemRender.renderItemAndEffectIntoGUI(stack, guiLeft + x, guiTop + y);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.enableBlend();
		if(light < 1)
		{
			GlStateManager.disableDepth();
			rect(x, y, 16, 16, 0x90091310);
			GlStateManager.enableDepth();
		}
	}

	/** A faint picture of what an empty slot takes. */
	void ghost(int slot, String texture)
	{
		Slot s = container.getSlot(slot);
		if(!s.isEnabled() || s.getHasStack())
			return;
		ClientUtils.bindTexture(ImmersiveAtomic.MODID + ":textures/items/" + texture + ".png");
		GlStateManager.color(0.6F, 0.6F, 0.6F, 0.28F);
		Gui.drawModalRectWithCustomSizedTexture(guiLeft + s.xPos, guiTop + s.yPos, 0, 0, 16, 16, 16, 16);
	}

	void ghosts(int jig)
	{
		GlStateManager.enableBlend();
		ghost(ContainerAssemblyStation.AT_BLUEPRINT, "blueprint_components");
		ghost(ContainerAssemblyStation.AT_JIG, "assembly_jig_electronics");
		for(int k = 0; k < TileAssemblyStation.TAPES; k++)
			ghost(ContainerAssemblyStation.AT_TAPES + k, "component_tape");
		for(int k = 0; k < TileAssemblyStation.BYPRODUCTS; k++)
			ghost(ContainerAssemblyStation.AT_BYPRODUCTS + k, "empty_reel");
		for(int k = 0; k < TileAssemblyStation.MODULES && jig >= 0; k++)
		{
			String module = "assembly_module_" + IAAssembly.MODULES[AssemblyStationRecipe.JIG_MODULES[jig][k]];
			ghost(ContainerAssemblyStation.AT_MODULES + k, module);
			for(int j = 0; j < 3; j++)
				ghost(ContainerAssemblyStation.AT_SPARES + 3 * k + j, module);
		}
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		int jig = tile.jig(), n = tile.recipes().size();
		if(container.cursorKnown && !cursorRead)
		{
			cursor = container.cursor;          // where it was left
			cursorRead = true;
		}
		cursor = Math.max(0, Math.min(cursor, n - 1));
		top = Math.max(0, Math.max(Math.min(top, cursor), cursor - ROWS + 1));
		GlStateManager.enableBlend();
		ClientUtils.bindTexture(SHEET);
		sprite(0, 0, 0, 0, xSize, ySize, -1);
		for(Slot s : container.inventorySlots)
			if(s.inventory != mc.player.inventory && s.isEnabled())
				sprite(s.xPos - 1, s.yPos - 1, 260, 76, 18, 18, -1);
		boolean fluid = production() && TileAssemblyStation.fluidFor(jig) > 0;
		ClientUtils.bindTexture(GuiStandard.IE);          // IE's cells, as on every interface
		GuiGraphite.ieTint();
		for(Slot s : container.inventorySlots)
			if(s.isEnabled())
				drawTexturedModalRect(guiLeft + s.xPos, guiTop + s.yPos, 37, 15, 16, 16);
		drawTexturedModalRect(guiLeft + LAMP_X + 1, guiTop + LAMP_Y + 1, 37, 15, 16, 16);          // the lamp sits in a cell too
		if(fluid)
			drawTexturedModalRect(guiLeft + TANK_X, guiTop + TANK_Y, GuiStandard.IE_TANK[0], GuiStandard.IE_TANK[1], GuiStandard.IE_TANK[2], GuiStandard.IE_TANK[3]);
		GuiGraphite.endTint();
		if(fluid)
		{
			ClientUtils.handleGuiTank(container.tank, guiLeft + TANK_X + 2, guiTop + TANK_Y + 2, 16, 47, 177, 31, 20, 51, mx, my, GuiStandard.IE, null);
			GuiGraphite.tankRing(guiLeft + TANK_X, guiTop + TANK_Y);
		}
		int eh = (int)((ENERGY_H - 4) * Math.min(1, container.energy / (float)TileAssemblyStation.ENERGY_CAPACITY));
		if(eh > 0)
			ClientUtils.drawGradientRect(guiLeft + ENERGY_X + 2, guiTop + ENERGY_Y + ENERGY_H - 2 - eh, guiLeft + ENERGY_X + ENERGY_W - 2, guiTop + ENERGY_Y + ENERGY_H - 2, 0xffb51500, 0xff600b00);
		for(int k = 0; k < TileAssemblyStation.MODULES && jig >= 0; k++)
		{
			rect(ContainerAssemblyStation.moduleX(k), ContainerAssemblyStation.moduleY(k) - 3, 16, 2, PLACE[k]);
			if(!production())
				rect(ContainerAssemblyStation.SPARE_X + ContainerAssemblyStation.SPARE_STEP * k, ContainerAssemblyStation.SPARE_Y - 3, 16, 2, PLACE[k]);
		}
		ghosts(jig);

		ClientUtils.bindTexture(SHEET);
		for(int k = 0; k < KEYS.length; k++)
		{
			int down = pressed == k ? 1 : 0, l = k == RUN && container.running ? PAUSE : k;
			if(down == 1)
				sprite(KEYS[k][0], KEYS[k][1], 321, 77, KEY_W, KEY_H, -1);
			int lx = KEYS[k][0] + (KEY_W - LEGENDS[l][0]) / 2 + down, ly = KEYS[k][1] + (KEY_H - LEGENDS[l][1]) / 2 + down;
			sprite(lx, ly + 1, 260 + 10 * l, 100, LEGENDS[l][0], LEGENDS[l][1], 0xff28292b);
			sprite(lx, ly, 260 + 10 * l, 100, LEGENDS[l][0], LEGENDS[l][1], l == PAUSE ? GREEN : LEGEND);
		}
		int status = status();
		sprite(LAMP_X + 3, LAMP_Y + 3, 260 + 12 * (lit() ? LAMPS[status] : 0), 110, 12, 12, -1);
		sprite(TAB_X + TAB_STEP * container.page, TAB_Y, 280, 76, TAB_W, TAB_H, -1);
		tabs();
		if(lit())
			screen(status, jig);
		GlStateManager.color(1, 1, 1, 1);
	}

	/** The pages' pictures: the one open sunk and lit. */
	void tabs()
	{
		for(int t = 0; t < 2; t++)
		{
			boolean open = container.page == t;
			ClientUtils.bindTexture(ImmersiveAtomic.MODID + ":textures/items/" + (t == 0 ? "electronic_module" : "assembly_module_arm") + ".png");
			float c = open ? 1 : 0.65F;
			GlStateManager.color(c, c, c, 1);
			Gui.drawModalRectWithCustomSizedTexture(guiLeft + TAB_X + TAB_STEP * t + 10, guiTop + TAB_Y + (open ? 2 : 3), 0, 0, 16, 16, 16, 16);
		}
		rect(TAB_X + TAB_STEP * container.page + 4, TAB_Y + 18, 27, 1, LIGHT);
	}

	void screen(int status, int jig)
	{
		List<AssemblyStationRecipe> r = tile.recipes();
		boolean blink = mc.world.getTotalWorldTime() % 20 < 13;
		AssemblyStationRecipe now = container.selected >= 0 && container.selected < r.size() ? r.get(container.selected) : null;
		IngredientStack[] in = marked(r);
		// the plain shapes
		rect(SX + 4, SY + 13, 224, 1, DARK);
		rect(SX + 102, SY + 17, 1, 51, DARK);
		rect(SX + 188, SY + 17, 1, 51, DARK);
		for(int k = 0; k < ROWS; k++)
		{
			int y = SY + ROW_Y + ROW_H * k;
			if(top + k >= r.size())
			{
				for(int x = 0; x < 90; x += 3)
					rect(SX + 6 + x, y + 8, 1, 1, DARK);
				continue;
			}
			if(top + k == cursor)
				rect(SX + 3, y, LIST_W, ROW_H, ROW);
			if(top + k == container.selected)
				rect(SX + 3, y, 2, ROW_H, LIGHT);
		}
		rect(SX + NOW_X, SY + 37, NOW_W, 6, DARK);
		rect(SX + NOW_X, SY + 37, Math.round(NOW_W * Math.min(1, container.progress / (float)AssemblyStationRecipe.CYCLE_TICKS)), 6, LIGHT);
		for(int k = 0; k < TileAssemblyStation.MODULES; k++)
		{
			int x = SX + NOW_X + 7 * k, y = SY + 59;
			boolean ready = tile.moduleReady(k);
			rect(x, y, 6, 8, ready || blink ? MID : DARK);
			rect(x + 1, y + 1, 4, 6, GLASS);
			int h = ready ? Math.max(1, Math.round(6 * ItemStationModule.left(tile.inventory.getStackInSlot(TileAssemblyStation.SLOT_MODULES + k)))) : 0;
			rect(x + 1, y + 7 - h, 4, h, LIGHT);
		}
		// the items
		int[] have = new int[in.length];
		for(int k = 0; k < ROWS && top + k < r.size(); k++)
			icon(r.get(top + k).output, SX + 7, SY + ROW_Y + ROW_H * k, r.get(top + k).defined ? 1 : DIM);
		for(int k = 0; k < in.length; k++)
		{
			have[k] = AssemblyStationRecipe.have(in[k], tile.inventory, TileAssemblyStation.MATERIALS);
			icon(example(in[k]), SX + IN_X + IN_STEP * (k % 2), SY + ROW_Y + ROW_H * (k / 2), have[k] >= in[k].inputSize ? 1 : DIM);
		}
		if(now != null)
			icon(now.output, SX + NOW_X + 9, SY + 17, container.state == TileAssemblyStation.STATE_RUNNING ? 1 : DIM);
		// the letters
		for(int k = 0; k < ROWS && top + k < r.size(); k++)
		{
			AssemblyStationRecipe rec = r.get(top + k);
			int y = SY + ROW_Y + ROW_H * k;
			name(rec.output.getDisplayName(), SX + 26, y, !rec.defined ? DARK : rec == now ? LIGHT : MID);
			ClientUtils.bindTexture(SHEET);
			if(rec == now)
				sprite(SX + 90, y + 6, 260 + 10 * OK, 100, LEGENDS[OK][0], LEGENDS[OK][1], LIGHT);
		}
		ClientUtils.bindTexture(SHEET);
		for(int k = 0; k < in.length; k++)
		{
			int x = SX + IN_X + IN_STEP * (k % 2) + 18, y = SY + ROW_Y + ROW_H * (k / 2);
			if(have[k] >= in[k].inputSize || blink)
				text(String.valueOf(Math.min(999, have[k])), x, y + 2, LIGHT);
			text("/" + in[k].inputSize, x, y + 9, MID);
		}
		if(LAMPS[status] == 1 || status == 0 || blink)
			text(I18n.format(K + "short." + STATUS[status]), SX + 4, SY + 5, LIGHT);
		if(jig >= 0)
		{
			String s = I18n.format(K + "jig." + jig);
			text(s, SX + 228 - PhosphorText.width(s), SY + 5, MID);
		}
		String s = I18n.format(K + "modules");
		text(s, SX + NOW_X + (NOW_W - PhosphorText.width(s)) / 2, SY + 49, MID);
		for(int x = 0; x < SW; x += 68)          // the scan lines
			sprite(SX + x, SY, 260, 0, Math.min(68, SW - x), SH, -1);
	}

	/** What the item under the cursor takes (six at most, as on the bench). */
	IngredientStack[] marked(List<AssemblyStationRecipe> r)
	{
		return cursor < r.size() ? r.get(cursor).inputs : new IngredientStack[0];
	}

	/** An item's name on its row: the console's letters in one or two lines; the game's font for other alphabets. */
	void name(String name, int x, int y, int argb)
	{
		String s = PhosphorText.of(name);
		if(s == null)
		{
			fontRenderer.drawString(fontRenderer.trimStringToWidth(name, NAME_W), guiLeft + x, guiTop + y + 5, argb);
			GlStateManager.enableBlend();
			return;
		}
		int colon = s.indexOf(": ");          // "Module: Robotic Arm": the blueprint already says which family
		String[] l = PhosphorText.lines(colon < 0 ? s : s.substring(colon + 2), NAME_W);
		ClientUtils.bindTexture(SHEET);
		for(int i = 0; i < l.length; i++)
			text(l[i], x, y + (l.length == 1 ? 6 : 2 + 7 * i), argb);
	}

	static ItemStack example(IngredientStack in)
	{
		ItemStack ex = in.getExampleStack();
		if(!ex.isEmpty())
			return ex;
		List<ItemStack> l = in.getStackList();
		return l == null || l.isEmpty() ? ItemStack.EMPTY : l.get(0);
	}

	static String itemName(IngredientStack in)
	{
		ItemStack ex = example(in);
		return ex.isEmpty() ? in.oreName != null ? in.oreName : "?" : ex.getDisplayName();
	}

	// ---------- tooltips ----------
	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		if(!mc.player.inventory.getItemStack().isEmpty())
			return;
		List<String> tip = new ArrayList<>();
		if(lit())
			screenTips(mx, my, tip);
		if(production() && TileAssemblyStation.fluidFor(tile.jig()) > 0)
		{
			ArrayList<String> tank = new ArrayList<>();
			ClientUtils.handleGuiTank(container.tank, guiLeft + TANK_X + 2, guiTop + TANK_Y + 2, 16, 47, 177, 31, 20, 51, mx, my, GuiStandard.IE, tank);
			if(!tank.isEmpty())
				tank.add("§7" + I18n.format(K + "tank"));
			tip.addAll(tank);
		}
		for(int k = 0; k < KEYS.length; k++)
			if(over(mx, my, KEYS[k][0], KEYS[k][1], KEY_W, KEY_H))
				tip.add(I18n.format(K + "key." + (k == RUN && container.running ? PAUSE : k)));
		for(int t = 0; t < 2; t++)
			if(over(mx, my, TAB_X + TAB_STEP * t, TAB_Y, TAB_W, TAB_H))
				tip.add(I18n.format(K + "page." + t));
		if(over(mx, my, LAMP_X, LAMP_Y, 18, 18))
		{
			tip.add(I18n.format(K + "status." + (lit() ? STATUS[status()] : "no_power")));
			tip.add("§7" + I18n.format(K + (container.redstoneInverted ? "redstone_inverted" : "redstone")));
		}
		if(over(mx, my, ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H))
		{
			tip.add(container.energy + "/" + TileAssemblyStation.ENERGY_CAPACITY + " IF");
			tip.add("§7" + I18n.format(K + "energy", AssemblyStationRecipe.ENERGY_PER_TICK));
		}
		Slot s = getSlotUnderMouse();
		if(s != null && !s.getHasStack() && s.inventory != mc.player.inventory)
			slotTip(s.slotNumber, tip);
		if(!tip.isEmpty())
		{
			GuiUtils.drawHoveringText(tip, mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}

	void screenTips(int mx, int my, List<String> tip)
	{
		List<AssemblyStationRecipe> r = tile.recipes();
		for(int k = 0; k < ROWS && top + k < r.size(); k++)
			if(over(mx, my, SX + 3, SY + ROW_Y + ROW_H * k, LIST_W, ROW_H))
			{
				AssemblyStationRecipe rec = r.get(top + k);
				tip.add(rec.output.getRarity().color + rec.output.getDisplayName() + (rec.output.getCount() > 1 ? " x" + rec.output.getCount() : ""));
				if(!rec.defined || top + k == container.selected)
					tip.add("§7" + I18n.format(K + (rec.defined ? "chosen" : "undefined")));
			}
		IngredientStack[] in = marked(r);
		for(int k = 0; k < in.length; k++)
			if(over(mx, my, SX + IN_X + IN_STEP * (k % 2), SY + ROW_Y + ROW_H * (k / 2), 38, ROW_H))
			{
				tip.add(itemName(in[k]));
				tip.add("§7" + AssemblyStationRecipe.have(in[k], tile.inventory, TileAssemblyStation.MATERIALS) + "/" + in[k].inputSize);
				if(AssemblyStationRecipe.componentOf(example(in[k]).getItem()) >= 0)
					tip.add("§7" + I18n.format(K + "from_tape"));
			}
		if(container.selected >= 0 && container.selected < r.size() && over(mx, my, SX + NOW_X, SY + 17, NOW_W, 26))
		{
			tip.add(I18n.format(K + "in_assembly", r.get(container.selected).output.getDisplayName()));
			tip.add("§7" + 100 * container.progress / AssemblyStationRecipe.CYCLE_TICKS + "%");
		}
		if(over(mx, my, SX + NOW_X, SY + 47, NOW_W, 21))
			tip.add(I18n.format(K + "modules_info"));
	}

	/** What an empty slot is for. */
	void slotTip(int slot, List<String> tip)
	{
		boolean inUse = slot >= ContainerAssemblyStation.AT_MODULES && slot < ContainerAssemblyStation.AT_TAPES;
		if(inUse || slot >= ContainerAssemblyStation.AT_SPARES && slot < ContainerAssemblyStation.AT_WORN)
		{
			int jig = tile.jig(), place = inUse ? slot - ContainerAssemblyStation.AT_MODULES : (slot - ContainerAssemblyStation.AT_SPARES) / 3;
			tip.add(jig < 0 ? I18n.format(K + "no_jig") : I18n.format(K + "place", place + 1, new ItemStack(IAAssembly.itemModules[AssemblyStationRecipe.JIG_MODULES[jig][place]]).getDisplayName()));
			if(inUse && jig >= 0)
				tip.add("§7" + I18n.format(K + "module_missing"));
			return;
		}
		tip.add(I18n.format(K + "slot." + (slot == ContainerAssemblyStation.AT_BLUEPRINT ? "blueprint" : slot == ContainerAssemblyStation.AT_JIG ? "jig"
				: slot < ContainerAssemblyStation.AT_FLUID ? "supplies" : slot == ContainerAssemblyStation.AT_FLUID ? "fluid_in" : slot < ContainerAssemblyStation.AT_PRODUCTS ? "fluid_out"
				: slot < ContainerAssemblyStation.AT_BYPRODUCTS ? "products" : slot < ContainerAssemblyStation.AT_MODULES ? "reels" : slot < ContainerAssemblyStation.AT_SPARES ? "tapes" : "worn")));
	}
}
