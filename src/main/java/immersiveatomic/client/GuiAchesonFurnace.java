package immersiveatomic.client;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;

import blusunrize.immersiveengineering.client.ClientUtils;
import immersiveatomic.common.block.TileAchesonFurnace;
import immersiveatomic.common.gui.ContainerAchesonFurnace;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fluids.FluidTank;

/**
 * The Acheson Furnace's interface (07/12/2026, the user's choice): laid out as IE's Arc Furnace, in the mod's graphite finish.
 * The sheet (ferramentas/gui_acheson_arco.py --jogo, same numbers) is our art only; IE's cell insides and tank are drawn here.
 * The transformer's insulating oil has its well under the energy's, level with the outputs.
 * Beside each material slot with something to run, its heat bar: dark red as the bed warms, then its item's progress.
 */
public class GuiAchesonFurnace extends GuiStandard
{
	public static final int ARROW_X = 80, ARROW_Y = 38, ARROW_W = 24, ARROW_H = 35;
	static final int TANK_X = 133, TOP = 17;
	/** The two keys level with the electrodes, centred over the material grid (ContainerAchesonFurnace.SPREAD, AUTO); in the sheet at KEY_U: spread, auto off, auto on; lit under them. */
	static final int[] KEY_X = {18, 40};
	static final int KEY_Y = 9, KEY_W = 22, KEY_H = 18, KEY_U = 176;
	private final ContainerAchesonFurnace container;

	public GuiAchesonFurnace(ContainerAchesonFurnace container)
	{
		super(container, "acheson_furnace", -1, new int[]{TANK_X}, frameX(), slotTips());
		this.container = container;
		ySize = ContainerAchesonFurnace.HEIGHT;
	}

	/** GuiStandard counts from the slots' frames, 2 px out of the item. */
	private static int[] frameX()
	{
		return Arrays.stream(ContainerAchesonFurnace.X).map(x -> x - 2).toArray();
	}

	private static String[] slotTips()
	{
		String[] tips = new String[TileAchesonFurnace.SLOTS];
		Arrays.fill(tips, 0, TileAchesonFurnace.COKE, "material");
		Arrays.fill(tips, TileAchesonFurnace.COKE, TileAchesonFurnace.LEFT, "coke");
		Arrays.fill(tips, TileAchesonFurnace.LEFT, TileAchesonFurnace.OUTPUT, "electrode");
		Arrays.fill(tips, TileAchesonFurnace.OUTPUT, TileAchesonFurnace.BYPRODUCT, "output");
		tips[TileAchesonFurnace.BYPRODUCT] = "byproduct";
		return tips;
	}

	@Override
	protected void drawFrames()
	{
		ClientUtils.bindTexture(IE);
		GuiGraphite.ieTint();
		for(int i = 0; i < inventorySlots.inventorySlots.size(); i++)
			drawTexturedModalRect(guiLeft + inventorySlots.getSlot(i).xPos, guiTop + inventorySlots.getSlot(i).yPos, 37, 15, 16, 16);
		drawTexturedModalRect(guiLeft + TANK_X, guiTop + TOP, IE_TANK[0], IE_TANK[1], IE_TANK[2], IE_TANK[3]);
		GuiGraphite.endTint();
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		super.drawGuiContainerBackgroundLayer(partialTicks, mx, my);
		ClientUtils.bindTexture(sheet);
		for(int k = 0; k < KEY_X.length; k++)
			drawTexturedModalRect(guiLeft + KEY_X[k], guiTop + KEY_Y, KEY_U + KEY_W * (k == ContainerAchesonFurnace.AUTO && container.autoSpread ? 2 : k), over(mx, my, KEY_X[k], KEY_Y, KEY_W, KEY_H) ? KEY_H : 0, KEY_W, KEY_H);
		for(int i = 0; i < container.progress.length; i++)
			if(container.progress[i] >= 0)
			{
				int x = guiLeft + ContainerAchesonFurnace.X[i] + 17, y = guiTop + ContainerAchesonFurnace.Y[i] + TileAchesonFurnace.BAR;
				if(container.heat > 0)
					ClientUtils.drawGradientRect(x, y - container.heat, x + 3, y, 0xff6a1a0a, 0xff3a0c06);
				if(container.progress[i] > 0)
					ClientUtils.drawGradientRect(x, y - container.progress[i], x + 3, y, 0xffffd84a, 0xffd8480c);
			}
		GlStateManager.color(1, 1, 1, 1);
	}

	@Override
	protected void mouseClicked(int mx, int my, int button) throws IOException
	{
		for(int k = 0; button == 0 && k < KEY_X.length; k++)
			if(over(mx, my, KEY_X[k], KEY_Y, KEY_W, KEY_H))
			{
				mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1F));
				mc.playerController.sendEnchantPacket(container.windowId, k);
				return;
			}
		super.mouseClicked(mx, my, button);
	}

	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		for(int k = 0; k < KEY_X.length; k++)
			if(over(mx, my, KEY_X[k], KEY_Y, KEY_W, KEY_H))
			{
				GuiUtils.drawHoveringText(Collections.singletonList(I18n.format(key + (k == ContainerAchesonFurnace.SPREAD ? "spread" : container.autoSpread ? "auto_on" : "auto_off"))),
						mx, my, width, height, GuiGraphite.TOOLTIP_WIDTH, fontRenderer);
				RenderHelper.enableGUIStandardItemLighting();
			}
	}

	@Override protected int slotY(int slot) { return ContainerAchesonFurnace.Y[slot] - 2; }
	@Override protected int tankY() { return TOP; }
	@Override protected FluidTank[] wells() { return new FluidTank[]{container.oil}; }
	@Override protected int wellX(int well) { return 157; }
	@Override protected int wellY() { return 78; }
	@Override protected int wellHeight() { return 37; }
	@Override protected int energyX() { return 157; }
	@Override protected int energyY() { return TOP; }
	@Override protected FluidTank[] tanks() { return new FluidTank[]{container.acid}; }
	@Override protected int energy() { return container.energy; }
	@Override protected int energyCapacity() { return TileAchesonFurnace.ENERGY_CAPACITY; }
}
