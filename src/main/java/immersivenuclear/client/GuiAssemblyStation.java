package immersivenuclear.client;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.client.ClientUtils;
import blusunrize.immersiveengineering.client.gui.GuiIEContainerBase;
import immersivenuclear.ImmersiveNuclear;
import immersivenuclear.common.AssemblyStationRecipe;
import immersivenuclear.common.INAssembly;
import immersivenuclear.common.INFuel;
import immersivenuclear.common.block.TileAssemblyStation;
import immersivenuclear.common.gui.ContainerAssemblyStation;
import immersivenuclear.common.item.ItemStationModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

/**
 * The Modular Assembly Station's interface (22/11/2026, approved as sketch v23; the sheets by ferramentas/gui_estacao_jogo.py --jogo,
 * the same numbers as ContainerAssemblyStation). Two tabs, Production and Reserves; the front is the machine's own: the energy
 * cabinet, the blueprint reader (red: empty, green: read), the green phosphor screen and its four keys, the jig drive. The screen
 * shows on top whether each of the jig's five modules is ready, on the left the blueprint's list (up / down move the cursor, OK
 * chooses), on the right what the item under the cursor takes (needed, held); run starts and stops. No text on the machine; tooltips
 * explain.
 */
public class GuiAssemblyStation extends GuiIEContainerBase
{
	static final String IE = "immersiveengineering:textures/gui/refinery.png";
	static final String[] SHEETS = {ImmersiveNuclear.MODID + ":textures/gui/assembly_station_production.png",
			ImmersiveNuclear.MODID + ":textures/gui/assembly_station_reserves.png"};
	static final String K = "gui.immersivenuclear.assembly_station.";
	static final int SHEET = 512;
	/** Tabs: x on each page (the top housing fits its page), y, w, h. */
	static final int[] TAB_X = {12, 86};
	static final int TAB_Y = 6, TAB_W = 24, TAB_H = 18;
	static final int ENERGY_X = 15, ENERGY_Y = 130, ENERGY_H = 52;
	static final int TANK_X = 14, TANK_Y = 38;
	/** The screen and its keys. */
	static final int SX0 = 114, SY0 = 118, SX1 = 258, SY1 = 182, KEY_X = 116, KEY_Y = 191, KEY_STEP = 20, KEY_W = 16, KEY_H = 11;
	static final int LED_X = 252, LED_Y = 196, ACT_X = 283, ACT_Y = 153;
	static final int[][] READER_LAMPS = {{47, 125}, {58, 125}}, DRIVE_LAMPS = {{286, 131}, {297, 131}};
	static final int JIG_MOUNTED_X = 192, JIG_MOUNTED_Y = 38, BELT_X = 141, BELT_Y = 60, BELT_W = 116, WEAR_Y = 91;
	static final int ROWS = 3;
	static final int GR = 0xff5ce070, GR_D = 0xff246a30, GR_L = 0xffb0ffb8, RED = 0xffff7050;
	/** The five places in the machine, each its own colour (the user, 22/11/2026: not the modules' families, which repeat under one
	 * jig): the jig decides which module goes in each place; its reserve column has the same colour. */
	static final int[] PLACE = {0xffe84434, 0xfff09a30, 0xffe8c030, 0xff5cc860, 0xff4a8ae0};
	static final String[] DIG = {"111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001",
			"111100111001111", "111100111101111", "111001010010010", "111101111101111", "111101111001111"};
	static final String DIG_X = "000101010101000";

	final ContainerAssemblyStation container;
	final TileAssemblyStation tile;
	/** The cursor on the list and the first row shown. */
	int cursor, top;
	boolean cursorRead;

	public GuiAssemblyStation(ContainerAssemblyStation container)
	{
		super(container);
		this.container = container;
		this.tile = container.tile;
		xSize = ContainerAssemblyStation.WIDTH;
		ySize = ContainerAssemblyStation.HEIGHT;
	}

	List<AssemblyStationRecipe> recipes()
	{
		return tile.recipes();
	}

	boolean over(int mx, int my, int x, int y, int w, int h)
	{
		return mx >= guiLeft + x && mx < guiLeft + x + w && my >= guiTop + y && my < guiTop + y + h;
	}

	void click()
	{
		mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1F));
	}

	int tabX(int tab)
	{
		return TAB_X[container.page] + 26 * tab;
	}

	@Override
	protected void mouseClicked(int mx, int my, int button) throws java.io.IOException
	{
		if(button == 0)
		{
			for(int t = 0; t < 2; t++)
				if(over(mx, my, tabX(t), TAB_Y, TAB_W, TAB_H + 2) && container.page != t)
				{
					container.page = t;
					click();
					return;
				}
			List<AssemblyStationRecipe> r = recipes();
			for(int k = 0; k < 4; k++)
				if(over(mx, my, KEY_X + KEY_STEP * k, KEY_Y, KEY_W, KEY_H))
				{
					click();
					if(k == 0 && cursor > 0)
						cursor--;
					else if(k == 1 && cursor < r.size() - 1)
						cursor++;
					else if(k == 2 && cursor < r.size() && r.get(cursor).defined)
						mc.playerController.sendEnchantPacket(container.windowId, cursor);
					else if(k == 3)
						mc.playerController.sendEnchantPacket(container.windowId, ContainerAssemblyStation.KEY_RUN);
					if(k < 2)
						mc.playerController.sendEnchantPacket(container.windowId, ContainerAssemblyStation.CURSOR + cursor);
					keepCursorShown();
					return;
				}
		}
		super.mouseClicked(mx, my, button);
	}

	int rowAt(int mx, int my)
	{
		for(int k = 0; k < ROWS; k++)
			if(over(mx, my, SX0 + 3, SY0 + 19 + 14 * k, 60, 13) && top + k < recipes().size())
				return top + k;
		return -1;
	}

	void keepCursorShown()
	{
		if(cursor < top)
			top = cursor;
		if(cursor >= top + ROWS)
			top = cursor - ROWS + 1;
	}

	void frame(int x, int y)
	{
		drawTexturedModalRect(guiLeft + x, guiTop + y, 35, 13, 20, 20);
	}

	void sprite(int x, int y, int u, int v, int w, int h)
	{
		Gui.drawModalRectWithCustomSizedTexture(guiLeft + x, guiTop + y, u, v, w, h, SHEET, SHEET);
	}

	/** Multiplies what is drawn there by a colour (the phosphor's green over an item). */
	static void multiply(int x, int y, int w, int h, int rgb)
	{
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.blendFunc(GL11.GL_DST_COLOR, GL11.GL_ZERO);
		GlStateManager.color((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, 1F);
		Tessellator t = Tessellator.getInstance();
		BufferBuilder b = t.getBuffer();
		b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
		b.pos(x, y + h, 0).endVertex();
		b.pos(x + w, y + h, 0).endVertex();
		b.pos(x + w, y, 0).endVertex();
		b.pos(x, y, 0).endVertex();
		t.draw();
		GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GlStateManager.color(1, 1, 1, 1);
		GlStateManager.enableTexture2D();
	}

	/** An item at 12 px in the screen's greens. */
	void greenItem(ItemStack s, int x, int y)
	{
		GlStateManager.pushMatrix();
		GlStateManager.translate(guiLeft + x, guiTop + y, 0);
		GlStateManager.scale(0.75F, 0.75F, 1F);
		RenderHelper.enableGUIStandardItemLighting();
		itemRender.renderItemAndEffectIntoGUI(s, 0, 0);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.popMatrix();
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		multiply(guiLeft + x, guiTop + y, 12, 12, 0x70ff80);
		GlStateManager.enableDepth();
	}

	void pixels(String bits, int x, int y, int colour)
	{
		for(int j = 0; j < 5; j++)
			for(int i = 0; i < 3; i++)
				if(bits.charAt(j * 3 + i) == '1')
					drawRect(guiLeft + x + i, guiTop + y + j, guiLeft + x + i + 1, guiTop + y + j + 1, colour);
	}

	void digits(String text, int x, int y, int colour)
	{
		for(int k = 0; k < text.length(); k++)
		{
			char c = text.charAt(k);
			pixels(c == 'x' ? DIG_X : DIG[c - '0'], x + 4 * k, y, colour);
		}
	}

	/** A real check mark (the user: the old one did not look like one): a short stroke down, a long one up, 2 px thick. */
	static final int[][] TICK = {{0, 3}, {1, 4}, {2, 5}, {3, 4}, {4, 3}, {5, 2}, {6, 1}, {7, 0}};

	void tick(int x, int y, int colour)
	{
		for(int[] p : TICK)
			drawRect(guiLeft + x + p[0], guiTop + y + p[1], guiLeft + x + p[0] + 1, guiTop + y + p[1] + 2, colour);
	}

	/** The same build as the check (the user): 7 x 6, 2 px thick, in the screen's green (a phosphor screen has one colour). */
	void cross(int x, int y, int colour)
	{
		for(int k = 0; k < 6; k++)
		{
			drawRect(guiLeft + x + k, guiTop + y + k, guiLeft + x + k + 2, guiTop + y + k + 1, colour);
			drawRect(guiLeft + x + 5 - k, guiTop + y + k, guiLeft + x + 7 - k, guiTop + y + k + 1, colour);
		}
	}

	void small(String text, int x, int y, int colour)
	{
		GlStateManager.pushMatrix();
		GlStateManager.translate(guiLeft + x, guiTop + y, 0);
		GlStateManager.scale(0.5F, 0.5F, 1F);
		fontRenderer.drawString(text, 0, 0, colour & 0xffffff);
		GlStateManager.popMatrix();
	}

	int wearColour(float left)
	{
		return left > 0.5F ? 0xff5cc860 : left > 0.25F ? 0xfff09a30 : 0xffe84434;
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		int page = container.page;
		List<AssemblyStationRecipe> r = recipes();
		if(container.cursorKnown && !cursorRead)
		{
			cursor = container.cursor;          // where it was left
			cursorRead = true;
		}
		if(cursor >= r.size())
			cursor = Math.max(0, r.size() - 1);
		keepCursorShown();
		GlStateManager.color(1, 1, 1, 1);
		GlStateManager.enableBlend();
		ClientUtils.bindTexture(SHEETS[page]);
		sprite(0, 0, 0, 0, xSize, ySize);
		// the tapes' holders, only with the jig that takes tapes (drawn before IE's slot frames)
		if(page == ContainerAssemblyStation.PAGE_PRODUCTION && TileAssemblyStation.usesTapes(tile.jig()))
			for(int x0 : new int[]{137, 217})
				sunk(x0, 33, 46, 24);
		// IE's pieces: the inventory, the slots, the tank with its marks
		ClientUtils.bindTexture(IE);
		drawTexturedModalRect(guiLeft + ContainerAssemblyStation.INV_X - 8, guiTop + ContainerAssemblyStation.INV_Y - 8, 0, 77, 176, 89);
		GuiGraphite.ieTint();
		for(Slot slot : container.inventorySlots)
			if(slot.inventory != mc.player.inventory && slot.isEnabled())
				frame(slot.xPos - 2, slot.yPos - 2);
		boolean fluid = TileAssemblyStation.fluidFor(tile.jig()) > 0;
		if(page == ContainerAssemblyStation.PAGE_PRODUCTION && fluid)
		{
			drawTexturedModalRect(guiLeft + TANK_X, guiTop + TANK_Y, 11, 18, 20, 51);
			drawTexturedModalRect(guiLeft + TANK_X + 7, guiTop + TANK_Y - 3, 42, 10, 6, 3);
			drawTexturedModalRect(guiLeft + ContainerAssemblyStation.FLUID_IN_X + 5, guiTop + ContainerAssemblyStation.FLUID_IN_Y - 5, 42, 10, 6, 3);
			drawTexturedModalRect(guiLeft + ContainerAssemblyStation.FLUID_IN_X + 5, guiTop + ContainerAssemblyStation.FLUID_OUT_Y - 5, 42, 49, 6, 3);
		}
		GuiGraphite.endTint();
		GlStateManager.color(1, 1, 1, 1);
		if(page == ContainerAssemblyStation.PAGE_PRODUCTION && fluid)
			ClientUtils.handleGuiTank(container.tank, guiLeft + TANK_X + 2, guiTop + TANK_Y + 2, 16, 47, 177, 31, 20, 51, mx, my, IE, null);
		// energy, IE's red
		int eh = (int)((ENERGY_H - 4) * Math.min(1, container.energy / (float)TileAssemblyStation.ENERGY_CAPACITY));
		if(eh > 0)
			ClientUtils.drawGradientRect(guiLeft + ENERGY_X + 2, guiTop + ENERGY_Y + ENERGY_H - 2 - eh, guiLeft + ENERGY_X + 9, guiTop + ENERGY_Y + ENERGY_H - 2, 0xffb51500, 0xff600b00);
		// the lamps: the readers (red empty, green read), the status, the drive's activity
		ClientUtils.bindTexture(SHEETS[0]);
		GlStateManager.color(1, 1, 1, 1);
		boolean blueprint = !tile.inventory.getStackInSlot(TileAssemblyStation.SLOT_BLUEPRINT).isEmpty();
		boolean jig = tile.jig() >= 0;
		lamp(READER_LAMPS, blueprint);
		lamp(DRIVE_LAMPS, jig);
		int led = ledSprite();
		if(led >= 0)
			sprite(LED_X - 4, LED_Y - 4, led, 330, 8, 8);
		// the production page: the jig mounted, the progress, the modules' family bands and wear
		int jigIndex = tile.jig();
		if(page == ContainerAssemblyStation.PAGE_PRODUCTION)
		{
			int n = (int)(BELT_W * Math.min(1F, container.progress / (float)AssemblyStationRecipe.CYCLE_TICKS));
			for(int i = 0; i < n; i++)
			{
				float f = i / (float)Math.max(1, n - 1);
				int c = 0xff000000 | (int)(0xa0 + 0x58 * f) << 16 | (int)(0x50 + 0x50 * f) << 8 | 0x20;
				drawRect(guiLeft + BELT_X + i, guiTop + BELT_Y, guiLeft + BELT_X + i + 1, guiTop + BELT_Y + 2, c);
			}
			for(int k = 0; k < TileAssemblyStation.MODULES; k++)
			{
				int x = ContainerAssemblyStation.MODULE_X[k] - 2;
				if(jigIndex >= 0)
					drawRect(guiLeft + x + 7, guiTop + ContainerAssemblyStation.MODULE_Y - 4, guiLeft + x + 13, guiTop + ContainerAssemblyStation.MODULE_Y - 2, PLACE[k]);
				ItemStack m = tile.inventory.getStackInSlot(TileAssemblyStation.SLOT_MODULES + k);
				if(!m.isEmpty())
				{
					float left = ItemStationModule.left(m);
					drawRect(guiLeft + x + 2, guiTop + WEAR_Y, guiLeft + x + 2 + Math.round(16 * left), guiTop + WEAR_Y + 1, wearColour(left));
				}
			}
			// the piece in assembly on its fixture (the user: not a second jig): the chosen item, dimmed while it does not run
			List<AssemblyStationRecipe> all = recipes();
			AssemblyStationRecipe chosen = container.selected >= 0 && container.selected < all.size() ? all.get(container.selected) : null;
			if(chosen != null)
			{
				RenderHelper.enableGUIStandardItemLighting();
				itemRender.renderItemAndEffectIntoGUI(chosen.output, guiLeft + JIG_MOUNTED_X, guiTop + JIG_MOUNTED_Y);
				RenderHelper.disableStandardItemLighting();
				if(container.state != TileAssemblyStation.STATE_RUNNING)
				{
					GlStateManager.disableDepth();
					drawRect(guiLeft + JIG_MOUNTED_X, guiTop + JIG_MOUNTED_Y, guiLeft + JIG_MOUNTED_X + 16, guiTop + JIG_MOUNTED_Y + 16, 0x90303236);
					GlStateManager.enableDepth();
				}
			}
		}
		// the reserves: each column under its place's family band
		if(page == ContainerAssemblyStation.PAGE_RESERVES && jigIndex >= 0)
			for(int k = 0; k < TileAssemblyStation.MODULES; k++)
			{
				int x = ContainerAssemblyStation.SPARE_X - 4 + ContainerAssemblyStation.SPARE_STEP * k;
				drawRect(guiLeft + x, guiTop + 31, guiLeft + x + 24, guiTop + 33, PLACE[k]);
			}
		// the tabs' items (the other tab's dimmed)
		ItemStack[] tabs = {new ItemStack(INFuel.itemFuelRod), new ItemStack(INAssembly.itemModules[0])};
		for(int t = 0; t < 2; t++)
		{
			int x = tabX(t) + 4, y = TAB_Y + (t == page ? 2 : 3);
			RenderHelper.enableGUIStandardItemLighting();
			itemRender.renderItemAndEffectIntoGUI(tabs[t], guiLeft + x, guiTop + y);
			RenderHelper.disableStandardItemLighting();
			if(t != page)
			{
				GlStateManager.disableDepth();
				drawRect(guiLeft + x, guiTop + y, guiLeft + x + 16, guiTop + y + 16, 0x8c34363a);
				GlStateManager.enableDepth();
			}
		}
		screen(r, jigIndex);
	}

	/** A recess like the sheet's (gui_estacao_jogo.py sunk()). */
	void sunk(int x, int y, int w, int h)
	{
		for(int j = 0; j < h; j++)
		{
			int v = 0x2c + 8 * j / Math.max(1, h - 1);
			drawRect(guiLeft + x, guiTop + y + j, guiLeft + x + w, guiTop + y + j + 1, 0xff000000 | v << 16 | (v + 2) << 8 | (v + 6));
		}
		drawRect(guiLeft + x, guiTop + y, guiLeft + x + w, guiTop + y + 1, 0xff1c1e21);
		drawRect(guiLeft + x, guiTop + y, guiLeft + x + 1, guiTop + y + h, 0xff1c1e21);
		drawRect(guiLeft + x, guiTop + y + h - 1, guiLeft + x + w, guiTop + y + h, 0xff64686e);
		drawRect(guiLeft + x + w - 1, guiTop + y, guiLeft + x + w, guiTop + y + h, 0xff64686e);
	}

	void lamp(int[][] at, boolean read)
	{
		int[] p = at[read ? 1 : 0];
		sprite(p[0] - 4, p[1] - 4, read ? 10 : 0, 330, 8, 8);
	}

	/** The status LED: green running, amber waiting (no input, redstone), red stopped (no power, output full), dark idle. */
	int ledSprite()
	{
		switch(container.state)
		{
			case TileAssemblyStation.STATE_RUNNING:
				return 20;
			case TileAssemblyStation.STATE_DISABLED:
			case TileAssemblyStation.STATE_NO_INPUT:
				return 30;
			case TileAssemblyStation.STATE_NO_POWER:
			case TileAssemblyStation.STATE_OUTPUT_FULL:
				return 40;
			default:
				return -1;
		}
	}

	/** The phosphor screen: the modules on top, the list on the left, the materials on the right, the progress at the bottom. */
	void screen(List<AssemblyStationRecipe> r, int jigIndex)
	{
		int cw = (SX1 - SX0 - 6) / 5;
		for(int k = 0; k < TileAssemblyStation.MODULES; k++)
		{
			int x = SX0 + 3 + cw * k;
			if(jigIndex < 0)
			{
				for(int i = 0; i < 18; i += 3)
					drawRect(guiLeft + x + 2 + i, guiTop + SY0 + 8, guiLeft + x + 3 + i, guiTop + SY0 + 9, GR_D);
				continue;
			}
			greenItem(new ItemStack(INAssembly.itemModules[AssemblyStationRecipe.JIG_MODULES[jigIndex][k]]), x + 2, SY0 + 2);
			if(tile.moduleReady(k))
				tick(x + 16, SY0 + 6, GR_L);
			else
				cross(x + 16, SY0 + 5, GR);
		}
		drawRect(guiLeft + SX0 + 3, guiTop + SY0 + 16, guiLeft + SX1 - 3, guiTop + SY0 + 17, GR_D);
		drawRect(guiLeft + SX0 + 66, guiTop + SY0 + 19, guiLeft + SX0 + 67, guiTop + SY0 + 57, GR_D);
		int lx = SX0 + 5;
		for(int k = 0; k < ROWS; k++)
		{
			int i = top + k, ly = SY0 + 20 + 14 * k;
			if(i >= r.size())
			{
				for(int x = 0; x < 50; x += 3)
					drawRect(guiLeft + lx + x, guiTop + ly + 5, guiLeft + lx + x + 1, guiTop + ly + 6, GR_D);
				continue;
			}
			AssemblyStationRecipe rec = r.get(i);
			greenItem(rec.output, lx, ly);
			String name = rec.output.getDisplayName();
			if(fontRenderer.getStringWidth(name) > 56)
				name = fontRenderer.trimStringToWidth(name, 52) + ".";
			small(name, lx + 15, ly + 4, !rec.defined ? GR_D : i == container.selected ? GR_L : GR);
			if(i == container.selected)
				tick(lx + 44, ly + 2, GR_L);          // inside the brackets
			if(i == cursor)
			{
				int[][] br = {{-2, -1, 3, 1}, {-2, -1, 1, 14}, {-2, 12, 3, 1}, {54, -1, 3, 1}, {56, -1, 1, 14}, {54, 12, 3, 1}};
				for(int[] b : br)
					drawRect(guiLeft + lx + b[0], guiTop + ly + b[1], guiLeft + lx + b[0] + b[2], guiTop + ly + b[1] + b[3], GR_L);
			}
		}
		// what the item under the cursor takes: three at a time, turning every two seconds when it takes more
		int ix = SX0 + 71;
		AssemblyStationRecipe cur = cursor < r.size() ? r.get(cursor) : null;
		IngredientStack[] in = cur == null ? new IngredientStack[0] : cur.inputs;
		int pages = Math.max(1, (in.length + ROWS - 1) / ROWS), first = (int)(mc.world.getTotalWorldTime() / 40 % pages) * ROWS;
		for(int k = 0; k < ROWS; k++)
		{
			int iy = SY0 + 20 + 14 * k;
			if(first + k >= in.length)
			{
				for(int x = 0; x < 70; x += 3)
					drawRect(guiLeft + ix + x, guiTop + iy + 5, guiLeft + ix + x + 1, guiTop + iy + 6, GR_D);
				continue;
			}
			IngredientStack ing = in[first + k];
			int have = AssemblyStationRecipe.have(ing, tile.inventory, TileAssemblyStation.MATERIALS);
			greenItem(example(ing), ix, iy);
			digits("x" + ing.inputSize, ix + 15, iy + 4, GR);
			digits(String.format("%02d", Math.min(999, have)), ix + 33, iy + 4, GR_D);     // up to 999 (it stuck at 99)
			if(have >= ing.inputSize)
				tick(ix + 46, iy + 3, GR_L);
			else
				cross(ix + 46, iy + 3, GR);
		}
		if(cur != null && !cur.defined)
			small(I18n.format(K + "undefined_short"), ix, SY0 + 34, GR_D);
	}

	static ItemStack example(IngredientStack in)
	{
		ItemStack ex = in.getExampleStack();
		if(!ex.isEmpty())
			return ex;
		List<ItemStack> l = in.getStackList();
		return l == null || l.isEmpty() ? ItemStack.EMPTY : l.get(0);
	}

	static String name(IngredientStack in)
	{
		ItemStack ex = example(in);
		return ex.isEmpty() ? in.oreName != null ? in.oreName : "?" : ex.getDisplayName();
	}

	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		ArrayList<String> tip = new ArrayList<>();
		List<AssemblyStationRecipe> r = recipes();
		int row = rowAt(mx, my);
		if(container.page == ContainerAssemblyStation.PAGE_PRODUCTION && TileAssemblyStation.fluidFor(tile.jig()) > 0)
			ClientUtils.handleGuiTank(container.tank, guiLeft + TANK_X + 2, guiTop + TANK_Y + 2, 16, 47, 177, 31, 20, 51, mx, my, IE, tip);
		if(!tip.isEmpty())
			tip.add("§7" + I18n.format(K + "tank"));
		else if(over(mx, my, ENERGY_X, ENERGY_Y, 11, ENERGY_H))
		{
			tip.add(container.energy + "/" + TileAssemblyStation.ENERGY_CAPACITY + " IF");
			tip.add("§7" + I18n.format(K + "energy", AssemblyStationRecipe.ENERGY_PER_TICK));
		}
		else if(over(mx, my, LED_X - 5, LED_Y - 5, 11, 11))
		{
			tip.add(I18n.format(K + "state." + container.state));
			tip.add("§7" + I18n.format(container.redstoneInverted ? K + "redstone_inverted" : K + "redstone"));
		}
		else if(row >= 0)
		{
			AssemblyStationRecipe rec = r.get(row);
			tip.add(rec.output.getRarity().color + rec.output.getDisplayName() + (rec.output.getCount() > 1 ? " x" + rec.output.getCount() : ""));
			if(!rec.defined)
				tip.add("§e" + I18n.format(K + "undefined"));
			else
			{
				tip.add("§7" + I18n.format(K + "takes"));
				for(IngredientStack in : rec.inputs)
				{
					int got = AssemblyStationRecipe.have(in, tile.inventory, TileAssemblyStation.MATERIALS);
					tip.add((got >= in.inputSize ? "§a " : "§c ") + Math.min(got, in.inputSize) + "/" + in.inputSize + " " + name(in));
				}
				tip.add("§8" + I18n.format(row == container.selected ? K + "chosen" : K + "choose"));
			}
		}
		else if(container.page == ContainerAssemblyStation.PAGE_PRODUCTION && over(mx, my, JIG_MOUNTED_X, JIG_MOUNTED_Y, 16, 16) && container.selected >= 0 && container.selected < r.size())
		{
			tip.add(I18n.format(K + "in_assembly", r.get(container.selected).output.getDisplayName()));
			tip.add("§7" + I18n.format(container.running ? K + "running" : K + "stopped"));
		}
		else if(over(mx, my, SX0, SY0, SX1 - SX0, 16))
		{
			int jig = tile.jig();
			int k = Math.min(4, (mx - guiLeft - SX0 - 3) / ((SX1 - SX0 - 6) / 5));
			if(jig < 0)
				tip.add(I18n.format(K + "no_jig"));
			else
			{
				tip.add(new ItemStack(INAssembly.itemModules[AssemblyStationRecipe.JIG_MODULES[jig][k]]).getDisplayName());
				ItemStack m = tile.inventory.getStackInSlot(TileAssemblyStation.SLOT_MODULES + k);
				tip.add(tile.moduleReady(k) ? "§a" + I18n.format(K + "module_ready", Math.round(100 * ItemStationModule.left(m)))
						: "§c" + I18n.format(m.isEmpty() ? K + "module_missing" : K + "module_worn"));
			}
		}
		else
			for(int k = 0; k < 4; k++)
				if(over(mx, my, KEY_X + KEY_STEP * k, KEY_Y, KEY_W, KEY_H))
				{
					tip.add(I18n.format(K + "key." + k));
					if(k == 3)
						tip.add("§7" + I18n.format(container.running ? K + "running" : K + "stopped"));
				}
		// the place's colour band: which module goes there
		if(tip.isEmpty() && tile.jig() >= 0)
			for(int k = 0; k < TileAssemblyStation.MODULES; k++)
			{
				boolean overBand = container.page == ContainerAssemblyStation.PAGE_RESERVES
						? over(mx, my, ContainerAssemblyStation.SPARE_X - 4 + ContainerAssemblyStation.SPARE_STEP * k, 30, 24, 4)
						: over(mx, my, ContainerAssemblyStation.MODULE_X[k] + 5, ContainerAssemblyStation.MODULE_Y - 5, 6, 4);
				if(overBand)
					tip.add(I18n.format(K + "place", k + 1, new ItemStack(INAssembly.itemModules[AssemblyStationRecipe.JIG_MODULES[tile.jig()][k]]).getDisplayName()));
			}
		if(tip.isEmpty())
		{
			for(int t = 0; t < 2; t++)
				if(over(mx, my, tabX(t), TAB_Y, TAB_W, TAB_H + 2))
					tip.add(I18n.format(K + "page." + t));
			if(over(mx, my, READER_LAMPS[0][0] - 5, READER_LAMPS[0][1] - 5, 22, 10))
				tip.add(I18n.format(K + "reader"));
			if(over(mx, my, DRIVE_LAMPS[0][0] - 5, DRIVE_LAMPS[0][1] - 5, 22, 10))
				tip.add(I18n.format(tile.jig() >= 0 && !tile.jigMatches() && !tile.inventory.getStackInSlot(TileAssemblyStation.SLOT_BLUEPRINT).isEmpty()
						? K + "wrong_jig" : K + "drive"));
		}
		if(!tip.isEmpty())
			drawHoveringText(tip, mx, my, fontRenderer);
	}
}
