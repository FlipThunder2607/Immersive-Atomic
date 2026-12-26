package immersiveatomic.client;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.gui.ContainerDosimeter;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

/** The view through the pocket dosimeter: its scale in hundreds of R, and the fibre at the dose in the body. */
public class GuiDosimeter extends GuiContainer
{
	private static final ResourceLocation LENS = new ResourceLocation(ImmersiveAtomic.MODID, "textures/gui/dosimeter_lens.png");
	/** The lens in its own pixels, each drawn as SCALE of the screen's; the scale runs from ZERO for LENGTH, up to FULL R. */
	private static final int SIZE = 72, SCALE = 3, ZERO = 14, LENGTH = 44, FULL = 400;

	private final int fibre;

	public GuiDosimeter(ContainerDosimeter container)
	{
		super(container);
		xSize = ySize = SIZE * SCALE;
		fibre = ZERO + (int)Math.round(Math.min(FULL, container.dose) / FULL * LENGTH);
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks)
	{
		drawDefaultBackground();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)
	{
		GlStateManager.color(1, 1, 1, 1);
		mc.getTextureManager().bindTexture(LENS);
		drawScaledCustomSizeModalRect(guiLeft, guiTop, 0, 0, SIZE, SIZE, xSize, ySize, SIZE, SIZE);
		drawRect(guiLeft + fibre * SCALE, guiTop + 24 * SCALE, guiLeft + (fibre + 1) * SCALE, guiTop + 44 * SCALE, 0xffb3261e);
	}
}
