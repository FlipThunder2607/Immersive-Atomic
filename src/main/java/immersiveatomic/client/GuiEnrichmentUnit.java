package immersiveatomic.client;

import java.io.IOException;
import java.util.Collections;

import blusunrize.immersiveengineering.client.ClientUtils;
import immersiveatomic.common.block.TileEnrichmentUnit;
import immersiveatomic.common.gui.ContainerEnrichmentUnit;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.client.config.GuiUtils;

/**
 * Interface of the Enrichment Unit in THE standard: natural hexafluoride | arrow | enriched, depleted | energy, with the
 * cooling water's well at the left (the cooling is still to come: it stays empty). From two modules on, a key under the
 * arrow (line 3's) picks the grade. Over the row, which stands 4 pixels lower for it, the rotation: the energy's well lying down.
 */
public class GuiEnrichmentUnit extends GuiStandard
{
	/** How much lower than the standard the machine row stands; the rotation's well (all in the sheet: gui_padrao.py, rpm). */
	public static final int ROW_DOWN = 4;
	static final int RPM_X = 56, RPM_Y = 8, RPM_W = 40, RPM_H = 11, FULL_RPM = 10000;
	static final int[] TANK_X = {39, 92, 116};
	/** The arrow; also JEI's click area. */
	public static final int ARROW_X = 66;
	/** The key in its recess: the Reconversion console's (21 wide on its sheet, 13, 122), four pixels wider. */
	static final int KEY_X = 63, KEY_Y = 55, KEY_W = 25, KEY_H = 18;
	static final String CONSOLE = immersiveatomic.ImmersiveAtomic.MODID + ":textures/gui/reconversion_unit_gui.png";
	static final String[] GRADES = {"3%", "5%", "20%", "90%"};
	private static final FluidTank[] WATER = {new FluidTank(4000)};

	final ContainerEnrichmentUnit container;
	private boolean pressed;

	public GuiEnrichmentUnit(ContainerEnrichmentUnit container)
	{
		super(container, "enrichment_unit", ARROW_X, TANK_X, new int[0], new String[0]);
		this.container = container;
	}

	@Override
	protected FluidTank[] tanks()
	{
		return new FluidTank[]{container.feed, container.product, container.tails};
	}

	@Override
	protected FluidTank[] wells()
	{
		return WATER;
	}

	@Override
	protected int energy()
	{
		return container.energy;
	}

	@Override
	protected int energyCapacity()
	{
		return TileEnrichmentUnit.ENERGY_CAPACITY;
	}

	@Override
	protected int tankY() { return TANK_Y + ROW_DOWN; }

	@Override
	protected int energyY() { return ENERGY_Y + ROW_DOWN; }

	@Override
	protected int wellY() { return WELL_Y + ROW_DOWN; }

	private boolean overKey(int mx, int my)
	{
		return container.modules > 1 && over(mx, my, KEY_X, KEY_Y, KEY_W, KEY_H);
	}

	@Override
	protected void mouseClicked(int mx, int my, int button) throws IOException
	{
		if(button == 0 && overKey(mx, my))
		{
			pressed = true;
			mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1F));
			mc.playerController.sendEnchantPacket(container.windowId, 0);
			return;
		}
		super.mouseClicked(mx, my, button);
	}

	@Override
	protected void mouseReleased(int mx, int my, int button)
	{
		pressed = false;
		super.mouseReleased(mx, my, button);
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		super.drawGuiContainerBackgroundLayer(partialTicks, mx, my);
		int turning = Math.round((RPM_W - 4) * container.spin / 1000F);      // the energy's gradient, dark to bright, column by column
		for(int i = 0; i < turning; i++)
		{
			float k = i / (float)(RPM_W - 5);
			int c = 0xff000000 | (int)(0x60 + (0xb5 - 0x60) * k) << 16 | (int)(0x0b + (0x15 - 0x0b) * k) << 8;
			drawRect(guiLeft + RPM_X + 2 + i, guiTop + RPM_Y + 2, guiLeft + RPM_X + 3 + i, guiTop + RPM_Y + RPM_H - 2, c);
		}
		GlStateManager.color(1, 1, 1, 1);
		if(container.modules < 2)
			return;
		GlStateManager.enableBlend();
		ClientUtils.bindTexture(CONSOLE);
		int x = guiLeft + KEY_X, y = guiTop + KEY_Y;
		drawTexturedModalRect(x, y, 13, 122, 11, 18);
		drawTexturedModalRect(x + 11, y, 20, 122, 4, 18);
		drawTexturedModalRect(x + 15, y, 24, 122, 10, 18);
		if(pressed)
		{
			drawTexturedModalRect(x + 2, y + 2, 199, 124, 9, 14);
			drawTexturedModalRect(x + 11, y + 2, 204, 124, 4, 14);
			drawTexturedModalRect(x + 15, y + 2, 208, 124, 8, 14);
		}
		String grade = GRADES[container.grade];
		int down = pressed ? 1 : 0, tx = x + (KEY_W - PhosphorText.width(grade)) / 2 + down, ty = y + 6 + down;
		PhosphorText.draw(grade, tx, ty + 1, 0xff28292b, 246, 256, 256);
		PhosphorText.draw(grade, tx, ty, 0xffd8d9db, 246, 256, 256);
		GlStateManager.color(1, 1, 1, 1);
	}

	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		boolean rpm = over(mx, my, RPM_X, RPM_Y, RPM_W, RPM_H);
		if(rpm || overKey(mx, my))
		{
			GuiUtils.drawHoveringText(Collections.singletonList(rpm ? container.spin * (FULL_RPM / 1000) + "/" + FULL_RPM + " RPM" : I18n.format(key + "grade")), mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
			RenderHelper.enableGUIStandardItemLighting();
		}
	}
}
