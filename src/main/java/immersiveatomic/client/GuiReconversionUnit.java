package immersiveatomic.client;

import blusunrize.immersiveengineering.client.ClientUtils;
import blusunrize.immersiveengineering.client.gui.GuiIEContainerBase;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.INContent;
import immersiveatomic.common.INFuel;
import immersiveatomic.common.INPlantFluids;
import immersiveatomic.common.block.TileReconversionUnit;
import immersiveatomic.common.gui.ContainerReconversionUnit;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * The Reconversion Unit's console (06/12/2026, the user's approved sketch): a wide green phosphor screen that reads like the machine, from
 * left to right: the reactors (stage, grade, levels, progress), the silo, the cabin (loose powder or drum, the drum's filling, the oil).
 * Under it each half has its own run key and lamp: the reactors beside the energy; the cabin with its modules, the keys that swap loose
 * powder and drum and let a drum go, the drums' slot and the product's. The sheet and these numbers: ferramentas/gui_reconversao_console.py.
 * The white sprites are tinted here.
 */
public class GuiReconversionUnit extends GuiIEContainerBase
{
	static final String SHEET = ImmersiveAtomic.MODID + ":textures/gui/reconversion_unit_gui.png", K = "gui.immersiveatomic.reconversion_unit.";
	static final int LIGHT = 0xff7de888, MID = 0xff469654, DARK = 0xff1f482a, GLASS = 0xff09130d, SHADE = 0xff347440, LEGEND = 0xffd8d9db, GREEN = 0xff6fd06a;
	/** The screen and, on it, the reactors' bar, the gauges, the silo, the cabin's column. */
	public static final int SX = 12, SY = 13, BAR_Y = 62, BAR_W = 80;
	static final int SW = 152, SH = 72, GAUGE_Y = 17, GAUGE_W = 13, GAUGE_H = 34, LABEL_Y = 53, SILO_X = 92, SILO_W = 15, CABIN_X = 113, CABIN_W = 35, OIL_Y = 61;
	static final int[] GAUGE_X = {4, 21, 38, 71};
	/** Loose powder and drum on the cabin's column: x, width. */
	static final int[][] WAYS = {{113, 17}, {133, 14}};
	/** The keys: the reactors' run, the cabin's run, swap, eject. Their messages are ContainerReconversionUnit's, in the same order. */
	static final int[] KEY_X = {15, 89, 108, 127};
	static final int KEY_Y = 124, KEY_W = 17, KEY_H = 14, EJECT = 3;
	/** Legends (run, pause, swap, eject): width, height. */
	static final int[][] LEGENDS = {{6, 6}, {5, 6}, {8, 6}, {8, 6}};
	/** The cells of the two lamps. */
	static final int[] LAMP_X = {14, 107};
	static final int LAMP_Y = 98;
	static final int ENERGY_X = 41, ENERGY_Y = 94, ENERGY_W = GuiStandard.ENERGY_W, ENERGY_H = GuiStandard.ENERGY_H;
	static final String[] LABELS = {"UF6", "H2O", "H2", "HF"};

	final ContainerReconversionUnit container;
	int pressed = -1;

	public GuiReconversionUnit(ContainerReconversionUnit container)
	{
		super(container);
		this.container = container;
		xSize = ContainerReconversionUnit.WIDTH;
		ySize = ContainerReconversionUnit.HEIGHT;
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

	void rect(int x, int y, int w, int h, int argb)
	{
		if(w <= 0 || h <= 0)
			return;
		drawRect(guiLeft + x, guiTop + y, guiLeft + x + w, guiTop + y + h, argb);
		GlStateManager.enableBlend();          // drawRect leaves it off
	}

	/** The sheet must be bound. */
	void text(String s, int x, int y, int argb)
	{
		PhosphorText.draw(s, guiLeft + x, guiTop + y, argb, 246, 256, 256);
	}

	/** Centred on a column of the screen. */
	void centred(String s, int x, int w, int y, int argb)
	{
		text(s, SX + x + (w + 1 - PhosphorText.width(s)) / 2, SY + y, argb);
	}

	/** The gauge to light up: the fluid that is missing, or the full acid tank. */
	static int warned(int state)
	{
		return state >= TileReconversionUnit.STATE_NO_UF6 && state <= TileReconversionUnit.STATE_NO_H2 ? state - TileReconversionUnit.STATE_NO_UF6
				: state == TileReconversionUnit.STATE_HF_FULL ? 3 : -1;
	}

	/** The way out has nothing in its way but waits for powder: loose powder with the silo empty, or a drum. */
	boolean waiting()
	{
		return container.cabinState() == TileReconversionUnit.STATE_RUNNING
				&& (container.selected() == TileReconversionUnit.RECIPE_DRUM || container.silo() < TileReconversionUnit.POWDER_PER_CYCLE);
	}

	/** Steady at work or paused; a half that waits or stopped blinks its text. */
	boolean shown(int half)
	{
		return container.lamp(half) == 1 || (half == 0 ? container.state() : container.cabinState()) == TileReconversionUnit.STATE_PAUSED || mc.world.getTotalWorldTime() % 20 < 13;
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		GlStateManager.enableBlend();
		ClientUtils.bindTexture(SHEET);
		sprite(0, 0, 0, 0, xSize, ySize, -1);
		ClientUtils.bindTexture(GuiStandard.IE);          // IE's cells, as on every interface
		GuiGraphite.ieTint();
		for(net.minecraft.inventory.Slot cell : container.inventorySlots)
			drawTexturedModalRect(guiLeft + cell.xPos, guiTop + cell.yPos, 37, 15, 16, 16);
		for(int x : LAMP_X)          // the lamps sit in cells too
			drawTexturedModalRect(guiLeft + x + 1, guiTop + LAMP_Y + 1, 37, 15, 16, 16);
		int[] framed = {ContainerReconversionUnit.DRUM_X, ContainerReconversionUnit.PRODUCT_X};          // in and out: the standard's frame
		for(int x : framed)
			drawTexturedModalRect(guiLeft + x - 2, guiTop + ContainerReconversionUnit.SLOT_Y - 2, GuiStandard.IE_SLOT[0], GuiStandard.IE_SLOT[1], GuiStandard.IE_SLOT[2], GuiStandard.IE_SLOT[3]);
		GuiGraphite.endTint();
		for(int x : framed)
			GuiGraphite.slotRing(guiLeft + x - 2, guiTop + ContainerReconversionUnit.SLOT_Y - 2);
		int eh = (int)((ENERGY_H - 4) * Math.min(1, container.energy() / (float)TileReconversionUnit.ENERGY_CAPACITY));
		if(eh > 0)
			ClientUtils.drawGradientRect(guiLeft + ENERGY_X + 2, guiTop + ENERGY_Y + ENERGY_H - 2 - eh, guiLeft + ENERGY_X + ENERGY_W - 2, guiTop + ENERGY_Y + ENERGY_H - 2, 0xffb51500, 0xff600b00);
		GlStateManager.enableBlend();

		ClientUtils.bindTexture(SHEET);
		for(int k = 0; k < KEY_X.length; k++)
		{
			int down = pressed == k ? 1 : 0, l = k > 1 ? k : container.running(k) ? 1 : 0;
			boolean live = k != EJECT || container.canEject();
			if(down == 1)
				sprite(KEY_X[k], KEY_Y, 199, 124, KEY_W, KEY_H, -1);
			int lx = KEY_X[k] + (KEY_W - LEGENDS[l][0]) / 2 + down, ly = KEY_Y + (KEY_H - LEGENDS[l][1]) / 2 + down;
			if(live)
				sprite(lx, ly + 1, 180 + 10 * l, 114, LEGENDS[l][0], LEGENDS[l][1], 0xff28292b);
			sprite(lx, ly, 180 + 10 * l, 114, LEGENDS[l][0], LEGENDS[l][1], !live ? 0xff404143 : l == 1 ? GREEN : LEGEND);
		}
		for(int half = 0; half < 2; half++)
			sprite(LAMP_X[half] + 3, LAMP_Y + 3, 179 + 12 * container.lamp(half), 141, 12, 12, -1);
		ghost(TileReconversionUnit.SLOT_ARM, ContainerReconversionUnit.ARM_X);
		ghost(TileReconversionUnit.SLOT_FEEDER, ContainerReconversionUnit.FEEDER_X);
		ClientUtils.bindTexture(SHEET);
		screen();
		GlStateManager.color(1, 1, 1, 1);
	}

	/** The module an empty slot waits for, faint. */
	void ghost(int slot, int x)
	{
		if(container.getSlot(slot).getHasStack())
			return;
		ClientUtils.bindTexture(ImmersiveAtomic.MODID + ":textures/items/assembly_module_" + (slot == TileReconversionUnit.SLOT_ARM ? "arm" : "feeder") + ".png");
		GlStateManager.enableBlend();
		GlStateManager.color(0.6F, 0.6F, 0.6F, 0.28F);
		Gui.drawModalRectWithCustomSizedTexture(guiLeft + x, guiTop + ContainerReconversionUnit.MODULE_Y, 0, 0, 16, 16, 16, 16);
	}

	/** What a gauge holds, with its ticks; its outline is on the sheet. */
	void gauge(int x, int w, float level, int argb)
	{
		int y = SY + GAUGE_Y, h = Math.min(30, (int)Math.ceil(30 * level));
		x += SX + 2;
		rect(x, y + 32 - h, w - 4, h, argb);
		if(h > 0)
		{
			rect(x, y + 32 - h, w - 4, 1, LIGHT);
			rect(x + w - 5, y + 33 - h, 1, h - 1, SHADE);
		}
		for(int k = 9; k < 32; k += 8)
			rect(x - 1, y + k, 3, 1, h >= 32 - k ? GLASS : MID);
	}

	void screen()
	{
		int state = container.state(), warn = warned(state), fill = container.drumFill(), way = container.selected();
		float p = container.progress();
		// the plain shapes first, then the sprites: one texture bind
		for(int i = 0; i < 4; i++)
			gauge(GAUGE_X[i], GAUGE_W, container.tank(i) / (float)TileReconversionUnit.TANK_CAPACITY, warn == i ? LIGHT : MID);
		gauge(SILO_X, SILO_W, container.silo() / (float)TileReconversionUnit.SILO_CAPACITY, LIGHT);
		// hydrolysis, reduction
		int half = BAR_W / 2, done = (int)(BAR_W * p), c = state == TileReconversionUnit.STATE_PAUSED || state == TileReconversionUnit.STATE_DISABLED || state == TileReconversionUnit.STATE_NO_POWER ? MID : LIGHT;
		rect(SX + 4, SY + BAR_Y, half - 1, 6, DARK);
		rect(SX + 5 + half, SY + BAR_Y, half - 1, 6, DARK);
		rect(SX + 4, SY + BAR_Y, Math.min(half - 1, done), 6, c);
		rect(SX + 5 + half, SY + BAR_Y, done - half - 1, 6, c);
		// the drum's filling, the way out chosen, the oil
		int fh = Math.round(fill * 11F / TileReconversionUnit.DRUM_POWDER);
		rect(SX + WAYS[1][0] + 3, SY + 31 - fh, 8, fh, MID);
		rect(SX + WAYS[way][0] + 1, SY + 36, WAYS[way][1] - 2, 1, LIGHT);
		int oil = container.oil();
		if(oil > 0)
			rect(SX + CABIN_X + 2, SY + OIL_Y + 2, Math.max(1, Math.round((CABIN_W - 4) * Math.min(1, oil / (float)TileReconversionUnit.TANK_CAPACITY))), 3, MID);

		ClientUtils.bindTexture(SHEET);
		boolean modules = container.modulesReady();
		sprite(SX + WAYS[0][0], SY + 18, 180, 96, 16, 16, way == TileReconversionUnit.RECIPE_LOOSE ? LIGHT : MID);          // the powder's own icon
		sprite(SX + WAYS[1][0] + 1, SY + 19, 198, 96, 12, 14, way == TileReconversionUnit.RECIPE_DRUM && modules ? LIGHT : way == TileReconversionUnit.RECIPE_DRUM || fill > 0 ? MID : DARK);
		centred(way == TileReconversionUnit.RECIPE_DRUM || fill > 0 ? fill + "/" + TileReconversionUnit.DRUM_POWDER : "X" + TileReconversionUnit.POWDER_PER_CYCLE, CABIN_X, CABIN_W, 42, LIGHT);
		centred(I18n.format(K + "silo"), SILO_X, SILO_W, LABEL_Y, MID);
		centred(String.valueOf(container.silo()), SILO_X, SILO_W, BAR_Y, MID);
		centred(I18n.format(K + "oil"), CABIN_X, CABIN_W, LABEL_Y, MID);
		if(warn >= 0 && shown(0))
			centred(LABELS[warn], GAUGE_X[warn], GAUGE_W, LABEL_Y, LIGHT);
		if(shown(0))
			text(I18n.format(K + (state == TileReconversionUnit.STATE_RUNNING ? "stage." + (p < 0.5F ? 0 : 1) : state == TileReconversionUnit.STATE_PAUSED ? "reactors_paused" : "short." + state)), SX + 4, SY + 5, LIGHT);
		String grade = container.grade() < 0 ? "" : INFuel.GRADES[container.grade()];
		text(grade, SX + 84 - PhosphorText.width(grade), SY + 5, MID);
		if(shown(1))
		{
			int cabin = container.cabinState();
			String s = I18n.format(K + (waiting() ? "no_powder" : cabin == TileReconversionUnit.STATE_RUNNING ? "loose" : "short." + cabin));
			text(s, SX + 148 - PhosphorText.width(s), SY + 5, LIGHT);
		}
		for(int x = 0; x < SW; x += 68)          // the scan lines
			sprite(SX + x, SY, 180, 0, Math.min(68, SW - x), SH, -1);
	}

	// ---------- tooltips ----------
	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		List<String> tip = new ArrayList<>();
		for(int i = 0; i < 4; i++)
			if(over(mx, my, SX + GAUGE_X[i], SY + GAUGE_Y, GAUGE_W, GAUGE_H + 9))
			{
				Fluid f = i == 1 ? INContent.fluidSteam : i == 2 ? INContent.fluidHydrogen : i == 3 ? INContent.fluidHydrofluoricAcid
						: container.tankGrade() < 0 ? null : TileReconversionUnit.hexafluoride(container.tankGrade());
				tip.add(f == null ? I18n.format(K + "uf6") : new FluidStack(f, 1).getLocalizedName());
				tip.add("\u00a77" + container.tank(i) + "/" + TileReconversionUnit.TANK_CAPACITY + " mB");
			}
		for(int i = 0; i < KEY_X.length; i++)
			if(over(mx, my, KEY_X[i], KEY_Y, KEY_W, KEY_H))
			{
				tip.add(I18n.format(K + "key." + (i < 2 && container.running(i) ? i + 4 : i)));
				if(i > 0)
					tip.add("\u00a77" + I18n.format(K + "key_info." + i));
			}
		if(over(mx, my, SX + SILO_X, SY + GAUGE_Y, SILO_W, 51))
		{
			tip.add(I18n.format(K + "silo_info"));
			tip.add("\u00a77" + container.silo() + "/" + TileReconversionUnit.SILO_CAPACITY);
		}
		if(over(mx, my, SX + CABIN_X, SY + LABEL_Y, CABIN_W, 15))
		{
			tip.add(new FluidStack(INPlantFluids.lubricatingOil, 1).getLocalizedName());
			tip.add("\u00a77" + container.oil() + "/" + TileReconversionUnit.TANK_CAPACITY + " mB");
			tip.add("\u00a77" + I18n.format(K + "oil_info"));
		}
		for(int i = TileReconversionUnit.SLOT_ARM; i <= TileReconversionUnit.SLOT_FEEDER; i++)
			if(over(mx, my, i == TileReconversionUnit.SLOT_ARM ? ContainerReconversionUnit.ARM_X : ContainerReconversionUnit.FEEDER_X, ContainerReconversionUnit.MODULE_Y, 16, 16)
					&& !container.getSlot(i).getHasStack() && mc.player.inventory.getItemStack().isEmpty())
				tip.add(I18n.format(K + "slot." + i));
		for(int i = 0; i < 2; i++)
		{
			if(over(mx, my, SX + WAYS[i][0], SY + GAUGE_Y, WAYS[i][1], 20))
			{
				tip.add(I18n.format(K + "recipe." + i));
				tip.add("\u00a77" + I18n.format(K + "recipe_info." + i));
			}
			if(over(mx, my, i == 0 ? ContainerReconversionUnit.DRUM_X : ContainerReconversionUnit.PRODUCT_X, ContainerReconversionUnit.SLOT_Y, 16, 16) && !container.getSlot(i).getHasStack())
				tip.add(I18n.format(K + "slot." + i));
			if(over(mx, my, LAMP_X[i] + 1, LAMP_Y + 1, 16, 16))
				tip.add(I18n.format(K + (i == 0 ? "state." + container.state() : waiting() ? "no_powder_info" : container.cabinState() == TileReconversionUnit.STATE_RUNNING ? "recipe." + TileReconversionUnit.RECIPE_LOOSE : "state." + container.cabinState())));
		}
		if(over(mx, my, ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H))
		{
			tip.add(container.energy() + "/" + TileReconversionUnit.ENERGY_CAPACITY + " IF");
			tip.add("\u00a77" + I18n.format(K + "energy", TileReconversionUnit.ENERGY_PER_TICK, TileReconversionUnit.CABIN_ENERGY_PER_TICK));
		}
		if(!tip.isEmpty())
		{
			GuiUtils.drawHoveringText(tip, mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}
}
