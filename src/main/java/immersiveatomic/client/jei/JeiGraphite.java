package immersiveatomic.client.jei;

import blusunrize.immersiveengineering.client.ClientUtils;
import immersiveatomic.ImmersiveAtomic;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IDrawableStatic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

/**
 * What the JEI pages share with the interfaces: the graphite plate, IE's pieces, pipes, wells and plain lines, so each
 * page is a compact copy of its machine's interface in the mod's finish.
 */
final class JeiGraphite
{
	static final ResourceLocation IE = new ResourceLocation("immersiveengineering", "textures/gui/refinery.png");
	static final ResourceLocation GRAPHITE = new ResourceLocation(ImmersiveAtomic.MODID, "textures/gui/graphite.png");
	/** The atomic theme (05/12/2026): same layout as graphite.png, plus the brass plaque and its engraved icons. */
	static final ResourceLocation ATOMIC = new ResourceLocation(ImmersiveAtomic.MODID, "textures/gui/atomic.png");
	static final int WELL = 0xff1c1c1e, PIPE_RIM = 0xff55585e, PIPE_CORE = 0xff2a2c30, TEXT = 0xd0d0d0;

	final IDrawableStatic plate;
	final IDrawable slot, tank, gauge, blue, orange;

	JeiGraphite(IGuiHelper helper)
	{
		plate = helper.createDrawable(GRAPHITE, 0, 0, 128, 128);
		slot = helper.createDrawable(IE, 35, 13, 20, 20);
		tank = helper.createDrawable(IE, 11, 18, 20, 51);
		// IE's tank gauge, 2 px around the 16x47 inside
		gauge = helper.createDrawable(IE, 177, 31, 20, 51, -2, 0, -2, 0);
		blue = helper.createDrawable(IE, 42, 10, 6, 3);
		orange = helper.createDrawable(IE, 42, 49, 6, 3);
	}

	/** A sprite of one of our 512 x 512 interface sheets. */
	static IDrawableStatic sprite(IGuiHelper helper, ResourceLocation sheet, int u, int v, int w, int h)
	{
		return helper.drawableBuilder(sheet, u, v, w, h).setTextureSize(512, 512).build();
	}

	/** The graphite plate over the whole page. */
	void plate(Minecraft mc, int w, int h)
	{
		GlStateManager.color(1, 1, 1, 1);
		for(int y = 0; y < h; y += 128)
			for(int x = 0; x < w; x += 128)
				plate.draw(mc, x, y, 0, Math.max(0, y + 128 - h), 0, Math.max(0, x + 128 - w));
	}

	/** An IE tank frame with its port marker (input blue, output orange); JEI draws the fluid and the gauge. */
	void tank(Minecraft mc, int x, int y, boolean input)
	{
		GlStateManager.color(1, 1, 1, 1);
		tank.draw(mc, x, y);
		(input ? blue : orange).draw(mc, x + 7, y - 1);
	}

	/** An IE slot frame around the 16 x 16 item at x, y, with a marker when given. */
	void slot(Minecraft mc, int x, int y, Boolean input)
	{
		GlStateManager.color(1, 1, 1, 1);
		slot.draw(mc, x - 2, y - 2);
		if(input != null)
			(input ? blue : orange).draw(mc, x + 5, y - 5);
	}

	/** A piece of one of our 256 x 256 sheets; binds it. */
	static void blit(Minecraft mc, ResourceLocation sheet, int x, int y, int u, int v, int w, int h)
	{
		mc.getTextureManager().bindTexture(sheet);
		net.minecraft.client.gui.Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, w, h, 256, 256);
	}

	/** The interfaces' panel (05/12/2026): the graphite fill inside the riveted frame. */
	static void panel(Minecraft mc, int w, int h)
	{
		GlStateManager.color(1, 1, 1, 1);
		for(int y = 6; y < h - 6; y += 128)
			for(int x = 6; x < w - 6; x += 128)
				blit(mc, GRAPHITE, x, y, 0, 0, Math.min(128, w - 6 - x), Math.min(128, h - 6 - y));
		for(int x = 6; x < w - 6; x += 8)
		{
			blit(mc, GRAPHITE, x, 0, 128, 0, Math.min(8, w - 6 - x), 6);
			blit(mc, GRAPHITE, x, h - 6, 128, 8, Math.min(8, w - 6 - x), 6);
		}
		for(int y = 6; y < h - 6; y += 8)
		{
			blit(mc, GRAPHITE, 0, y, 136, 0, 6, Math.min(8, h - 6 - y));
			blit(mc, GRAPHITE, w - 6, y, 142, 0, 6, Math.min(8, h - 6 - y));
		}
		blit(mc, GRAPHITE, 0, 0, 148, 0, 6, 6);
		blit(mc, GRAPHITE, w - 6, 0, 154, 0, 6, 6);
		blit(mc, GRAPHITE, 0, h - 6, 148, 6, 6, 6);
		blit(mc, GRAPHITE, w - 6, h - 6, 154, 6, 6, 6);
	}

	/** The info plaque (15 high): our riveted graphite plate, its middle tiled. */
	static void plaque(Minecraft mc, int x, int y, int w)
	{
		GlStateManager.color(1, 1, 1, 1);
		blit(mc, GRAPHITE, x, y, 0, 128, 8, 15);
		for(int i = x + 8; i < x + w - 8; i += 32)
			blit(mc, GRAPHITE, i, y, 8, 128, Math.min(32, x + w - 8 - i), 15);
		blit(mc, GRAPHITE, x + w - 8, y, 40, 128, 8, 15);
	}

	static void clock(Minecraft mc, int x, int y)
	{
		blit(mc, GRAPHITE, x, y, 48, 128, 8, 9);
	}

	static void bolt(Minecraft mc, int x, int y)
	{
		blit(mc, GRAPHITE, x, y, 56, 128, 6, 9);
	}

	/** The plaque's text: light grey with Minecraft's shadow. */
	static void engraved(Minecraft mc, String t, int x, int y)
	{
		mc.fontRenderer.drawStringWithShadow(t, x, y + 1, 0xe0e0e0);
		GlStateManager.color(1, 1, 1, 1);
	}

	/** THE standard's plaque line (05/12/2026): the plaque at (8, 58) across the page, the clock and the cycle time on the
	 * left, the bolt and the IF per tick on the right, clear of the rivets. Call from the recipe's drawInfo. */
	static void info(Minecraft mc, int w, int ticks, int perTick)
	{
		plaque(mc, 8, 58, w - 16);
		String time = (ticks % 20 == 0 ? String.valueOf(ticks / 20) : String.format("%.1f", ticks / 20f)) + " s";
		String energy = perTick + " IF/t";
		clock(mc, 15, 61);
		engraved(mc, time, 25, 61);
		int tx = w - 17 - mc.fontRenderer.getStringWidth(energy);
		bolt(mc, tx - 9, 61);
		engraved(mc, energy, tx, 61);
	}

	/** The machine's 3D item model, drawn live and scaled to fit the box (THE standard's JEI page, 05/12/2026). */
	static void model(Minecraft mc, net.minecraft.item.ItemStack stack, int x, int y, int w, int h)
	{
		float s = Math.min(w, h) / 16f;
		GlStateManager.pushMatrix();
		GlStateManager.translate(x + (w - 16 * s) / 2f, y + (h - 16 * s) / 2f, 0);
		GlStateManager.scale(s, s, s);
		GlStateManager.enableDepth();          // JEI leaves it off after the hovered ingredient's highlight: the next recipe's machine came out inside out
		GlStateManager.depthMask(true);
		net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
		mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
		net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
		GlStateManager.popMatrix();
		GlStateManager.enableBlend();
		GlStateManager.color(1, 1, 1, 1);
	}

	/** IE's tank frame and slot frame, a little darker, with our mid-grey frame over (as the interfaces). */
	void tankFramed(Minecraft mc, int x, int y)
	{
		GlStateManager.color(0.8f, 0.8f, 0.8f, 1);
		tank.draw(mc, x, y);
		GlStateManager.color(1, 1, 1, 1);
	}

	void slotFramed(Minecraft mc, int x, int y)
	{
		GlStateManager.color(0.8f, 0.8f, 0.8f, 1);
		slot.draw(mc, x - 2, y - 2);
		GlStateManager.color(1, 1, 1, 1);
		blit(mc, GRAPHITE, x - 2, y - 2, 232, 0, 20, 20);
	}

	/** JEI's overlay for a framed tank: IE's gauge, then our frame over it (the gauge has its own light frame). */
	final IDrawable gaugeFramed = new IDrawable()
	{
		@Override
		public int getWidth()
		{
			return 16;
		}

		@Override
		public int getHeight()
		{
			return 47;
		}

		@Override
		public void draw(Minecraft mc, int x, int y)
		{
			GlStateManager.color(1, 1, 1, 1);
			gauge.draw(mc, x, y);
			blit(mc, GRAPHITE, x - 2, y - 2, 208, 0, 20, 51);
		}
	};

	/** A narrow well for a small supply (solvent make-up, wash solution): 11 x 51, a 7 px fluid column inside. */
	static final int WELL_W = 11;

	static void well(int x, int y)
	{
		rect(x, y, WELL_W, 51, 0xFF161616);
		rect(x + 1, y + 1, WELL_W - 2, 49, 0xFF5C5C5C);
		rect(x + 2, y + 2, WELL_W - 4, 47, 0xFF1E1E1E);
	}

	static void rect(int x, int y, int w, int h, int argb)
	{
		if(w > 0 && h > 0)
			ClientUtils.drawGradientRect(x, y, x + w, y + h, argb, argb);
	}

	/** A pipe like the interfaces' (a light rim round the dark core the moving fluid fills), horizontal or vertical,
	 * centred on its line. */
	static void pipe(int x0, int y0, int x1, int y1)
	{
		if(y0 == y1)
		{
			rect(Math.min(x0, x1) - 2, y0 - 2, Math.abs(x1 - x0) + 5, 5, PIPE_RIM);
			rect(Math.min(x0, x1) - 1, y0 - 1, Math.abs(x1 - x0) + 3, 3, PIPE_CORE);
		}
		else
		{
			rect(x0 - 2, Math.min(y0, y1) - 2, 5, Math.abs(y1 - y0) + 5, PIPE_RIM);
			rect(x0 - 1, Math.min(y0, y1) - 1, 3, Math.abs(y1 - y0) + 3, PIPE_CORE);
		}
	}

	/** A one pixel line, point by point (a dial's needle, a connecting rod). */
	static void line(float x0, float y0, float x1, float y1, int argb)
	{
		int n = (int)Math.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
		for(int k = 0; k <= n; k++)
		{
			float t = n == 0 ? 0 : k / (float)n;
			rect(Math.round(x0 + (x1 - x0) * t), Math.round(y0 + (y1 - y0) * t), 1, 1, argb);
		}
	}

	static void text(Minecraft mc, String text, int x, int y, int w)
	{
		mc.fontRenderer.drawString(text, x + (w - mc.fontRenderer.getStringWidth(text)) / 2, y, TEXT);
	}
}
