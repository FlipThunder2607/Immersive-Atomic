package immersiveatomic.client;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.Fluid;

/**
 * The liquid in a hollow tank, seen through the level window on a machine's front: its front, a little see-through so the
 * tank's back wall shows, and its surface, as high as the tank is full. The static model has the tank's inside. Coordinates
 * in blocks in the master's model space (reference orientation): the window looks west; the liquid goes from x0 (behind the
 * glass) to x1, from z0 to z1 and from y0 (empty) to y1 (full).
 */
final class LevelWindow
{
	static final int FRONT_ALPHA = 184, FRONT_SHADE = 217;
	final float x0, x1, z0, z1, y0, y1;

	LevelWindow(float x0, float x1, float z0, float z1, float y0, float y1)
	{
		this.x0 = x0;
		this.x1 = x1;
		this.z0 = z0;
		this.z1 = z1;
		this.y0 = y0;
		this.y1 = y1;
	}

	void render(Fluid fluid, float level, int light, EnumFacing facing, boolean mirrored, double px, double py, double pz)
	{
		if(level < 0.005F)
			return;
		GlStateManager.pushMatrix();
		GlStateManager.translate(px + 0.5, py, pz + 0.5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(facing), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16 & 0xFFFF);
		TextureAtlasSprite s = RenderChemicalProcessor.sprite(fluid.getStill().toString());
		int c = fluid.getColor(), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
		float top = y0 + (y1 - y0) * Math.min(1, level);
		Tessellator t = Tessellator.getInstance();
		BufferBuilder buf = t.getBuffer();
		buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		// one sprite a block; the surface first, so it shows through the front
		for(float z = z0; z < z1; z++)
		{
			float w = Math.min(1, z1 - z), a = mirrored ? 1 - z : z, e = mirrored ? 1 - z - w : z + w;
			float u0 = s.getMinU(), u1 = s.getInterpolatedU(w * 16);
			for(float x = x0; x < x1; x++)
			{
				float d = Math.min(1, x1 - x), v0 = s.getMinV(), v1 = s.getInterpolatedV(d * 16);
				buf.pos(x, top, a).tex(u0, v0).color(r, g, b, 255).endVertex();
				buf.pos(x, top, e).tex(u1, v0).color(r, g, b, 255).endVertex();
				buf.pos(x + d, top, e).tex(u1, v1).color(r, g, b, 255).endVertex();
				buf.pos(x + d, top, a).tex(u0, v1).color(r, g, b, 255).endVertex();
			}
		}
		r = r * FRONT_SHADE / 255;
		g = g * FRONT_SHADE / 255;
		b = b * FRONT_SHADE / 255;
		for(float z = z0; z < z1; z++)
		{
			float w = Math.min(1, z1 - z), a = mirrored ? 1 - z : z, e = mirrored ? 1 - z - w : z + w;
			float u0 = s.getMinU(), u1 = s.getInterpolatedU(w * 16);
			for(float y = y0; y < top; y++)
			{
				float h = Math.min(1, top - y), v0 = s.getMaxV(), v1 = s.getInterpolatedV(16 - h * 16);
				buf.pos(x0, y, a).tex(u0, v0).color(r, g, b, FRONT_ALPHA).endVertex();
				buf.pos(x0, y, e).tex(u1, v0).color(r, g, b, FRONT_ALPHA).endVertex();
				buf.pos(x0, y + h, e).tex(u1, v1).color(r, g, b, FRONT_ALPHA).endVertex();
				buf.pos(x0, y + h, a).tex(u0, v1).color(r, g, b, FRONT_ALPHA).endVertex();
			}
		}
		t.draw();
		GlStateManager.disableBlend();
		GlStateManager.enableCull();
		GlStateManager.enableLighting();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}
}
