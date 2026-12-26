package immersiveatomic.client;

import java.io.IOException;

import org.lwjgl.input.Mouse;

import immersiveatomic.common.block.TileTestSource;
import immersiveatomic.common.gui.ContainerTestSource;
import immersiveatomic.common.radiation.Dose;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.math.MathHelper;

/** The test source's strength on a slider: drag it, click on it or turn the wheel. */
public class GuiTestSource extends GuiContainer
{
	private static final int TRACK_X = 16, TRACK_Y = 48, TRACK_W = 144;

	private final ContainerTestSource container;
	private boolean dragging;

	public GuiTestSource(ContainerTestSource container)
	{
		super(container);
		this.container = container;
		xSize = 176;
		ySize = 84;
	}

	private void choose(int index)
	{
		index = MathHelper.clamp(index, 0, TileTestSource.STRENGTHS.length - 1);
		if(index != container.tile.getChosen())
		{
			container.tile.choose(index);           // at once here; the server's own comes back the same
			mc.playerController.sendEnchantPacket(container.windowId, index);
		}
	}

	private void chooseAt(int mouseX)
	{
		choose(Math.round((mouseX - guiLeft - TRACK_X) * (TileTestSource.STRENGTHS.length - 1) / (float)TRACK_W));
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)
	{
		GuiGraphite.panel(guiLeft, guiTop, xSize, ySize);
		GuiGraphite.well(guiLeft + TRACK_X - 6, guiTop + TRACK_Y - 5, TRACK_W + 12, 14);
		int x = guiLeft + TRACK_X, y = guiTop + TRACK_Y, at = x + container.tile.getChosen() * TRACK_W / (TileTestSource.STRENGTHS.length - 1);
		drawRect(x, y + 1, x + TRACK_W, y + 3, 0xff3a3c40);
		drawRect(x, y + 1, at, y + 3, 0xffb8812f);
		drawRect(at - 3, y - 3, at + 3, y + 7, 0xff9a9da2);
		drawRect(at - 3, y - 3, at + 2, y - 2, 0xffd0d2d5);
		drawRect(at - 3, y + 6, at + 3, y + 7, 0xff55585d);
	}

	@Override
	protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
	{
		double strength = TileTestSource.STRENGTHS[container.tile.getChosen()];
		line(I18n.format("gui.immersiveatomic.test_radiation_source.strength", number(strength)), 14, 0xffe8e8e8);
		line(I18n.format("gui.immersiveatomic.test_radiation_source.clicks", number(Math.round(Dose.clicks(strength) * 10) / 10D)), 27, 0xffb0b2b5);
		line(I18n.format("gui.immersiveatomic.test_radiation_source.range", strength == 0 ? "0" : number(Math.round(container.tile.radiationRange() * 10) / 10D)), 64, 0xffb0b2b5);
	}

	private void line(String text, int y, int colour)
	{
		fontRenderer.drawStringWithShadow(text, (xSize - fontRenderer.getStringWidth(text)) / 2F, y, colour);
	}

	private static String number(double v)
	{
		return v == Math.rint(v) ? Integer.toString((int)v) : Double.toString(v);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException
	{
		super.mouseClicked(mouseX, mouseY, button);
		dragging = button == 0 && mouseX >= guiLeft + TRACK_X - 6 && mouseX < guiLeft + TRACK_X + TRACK_W + 6 && mouseY >= guiTop + TRACK_Y - 5 && mouseY < guiTop + TRACK_Y + 9;
		if(dragging)
			chooseAt(mouseX);
	}

	@Override
	protected void mouseClickMove(int mouseX, int mouseY, int button, long time)
	{
		if(dragging)
			chooseAt(mouseX);
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int state)
	{
		super.mouseReleased(mouseX, mouseY, state);
		dragging = false;
	}

	@Override
	public void handleMouseInput() throws IOException
	{
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if(wheel != 0)
			choose(container.tile.getChosen() + (wheel > 0 ? 1 : -1));
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks)
	{
		drawDefaultBackground();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
