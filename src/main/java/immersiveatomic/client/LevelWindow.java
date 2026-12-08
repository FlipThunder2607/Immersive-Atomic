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
 * The liquid behind a tank's level window on a machine's front: one plane behind the slot in the tank's wall, before the
 * model's dark back, as high as the tank is full. Coordinates in blocks in the master's model space (reference
 * orientation): the window looks west, on the plane x, from z0 to z1 and y0 (empty) to y1 (full).
 */
final class LevelWindow
{
	final float x, z0, z1, y0, y1;

	LevelWindow(float x, float z0, float z1, float y0, float y1)
	{
		this.x = x;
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
		GlStateManager.disableBlend();
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16 & 0xFFFF);
		TextureAtlasSprite s = RenderChemicalProcessor.sprite(fluid.getStill().toString());
		int c = fluid.getColor(), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
		float a = mirrored ? 1 - z0 : z0, e = mirrored ? 1 - z1 : z1, top = y0 + (y1 - y0) * Math.min(1, level);
		float u0 = s.getMinU(), u1 = s.getInterpolatedU((z1 - z0) * 16);
		Tessellator t = Tessellator.getInstance();
		BufferBuilder buf = t.getBuffer();
		buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		for(float y = y0; y < top; y++)                      // one sprite a block
		{
			float h = Math.min(1, top - y), v0 = s.getMaxV(), v1 = s.getInterpolatedV(16 - h * 16);
			buf.pos(x, y, a).tex(u0, v0).color(r, g, b, 255).endVertex();
			buf.pos(x, y, e).tex(u1, v0).color(r, g, b, 255).endVertex();
			buf.pos(x, y + h, e).tex(u1, v1).color(r, g, b, 255).endVertex();
			buf.pos(x, y + h, a).tex(u0, v1).color(r, g, b, 255).endVertex();
		}
		t.draw();
		GlStateManager.enableCull();
		GlStateManager.enableLighting();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}
}
