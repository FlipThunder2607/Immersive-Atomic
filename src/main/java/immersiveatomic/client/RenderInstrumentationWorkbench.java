package immersiveatomic.client;

import immersiveatomic.common.block.BlockInstrumentationWorkbench;
import immersiveatomic.common.block.TileInstrumentationWorkbench;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

/**
 * What lies on the Instrumentation Workbench (13/12/2026, the user): the chosen item's outline drawn on the blueprint, the materials on the stone
 * plate, the tape hanging on its holder on the back panel. Places in pixels of the bench's model (bancada-definitivo, converted with
 * x0 0, z0 -8, front north), the same frame the block model is drawn in.
 */
public class RenderInstrumentationWorkbench extends TileEntitySpecialRenderer<TileInstrumentationWorkbench>
{
	/** The blueprint sheet: the board's hinge (its rotation origin), tilted 22.5 degrees up to the back; the sheet's centre on it. */
	static final float HINGE_X = 8.8F, HINGE_Y = 16F, HINGE_Z = 2.8F, SHEET_TOP = 16.58F, SHEET_CX = 8.8F, SHEET_CZ = 6.8F, DRAWING = 5F;
	/** Dark sepia ink on the sepia paper (bancada_folha_molde averages 185,135,77). */
	static final int INK_R = 70, INK_G = 44, INK_B = 22, INK_A = 220;
	/** The stone plate (placa-de-trabalho): top and the 3 x 2 places of the materials. */
	static final float PLATE_TOP = 16.4F, MATERIAL = 3F;
	static final float[] PLATE_X = {-7.73F, -4F, -.27F}, PLATE_Z = {3.3F, 7.5F};
	/** The tape's holder (the dark plate on the back panel): its front face and centre. */
	static final float TAPE_X = -2.48F, TAPE_Y = 20F, TAPE_Z = 14.72F - .4F, TAPE = 3F;

	/** The outline of each icon: the opaque pixels next to a clear one (or the edge), as x,y pairs; and the icon's size. */
	static final Map<TextureAtlasSprite, int[]> OUTLINES = new WeakHashMap<>();

	@Override
	public void render(TileInstrumentationWorkbench te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		IBlockState state = te.getWorld().getBlockState(te.getPos());
		if(!(state.getBlock() instanceof BlockInstrumentationWorkbench))
			return;
		boolean drawing = te.clientBlueprint && !te.clientDrawing.isEmpty(), tape = !te.clientTape.isEmpty();
		boolean materials = false;
		for(ItemStack m : te.clientMaterials)
			materials |= !m.isEmpty();
		if(!drawing && !tape && !materials)
			return;
		int light = te.getWorld().getCombinedLight(te.getPos(), 0);
		GlStateManager.pushMatrix();
		GlStateManager.translate(x + .5, y, z + .5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(state.getValue(BlockInstrumentationWorkbench.FACING)), 0, 1, 0);
		GlStateManager.translate(-.5, 0, -.5);
		GlStateManager.scale(1 / 16F, 1 / 16F, 1 / 16F);                   // from here on, the model's pixels
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16 & 0xFFFF);
		if(drawing)
			drawOutline(te.clientDrawing);
		RenderHelper.enableStandardItemLighting();
		for(int i = 0; i < te.clientMaterials.length && i < PLATE_X.length * PLATE_Z.length; i++)
			if(!te.clientMaterials[i].isEmpty())
			{
				GlStateManager.pushMatrix();
				GlStateManager.translate(PLATE_X[i % 3], PLATE_TOP, PLATE_Z[i / 3]);
				lying(te.clientMaterials[i], MATERIAL);
				GlStateManager.popMatrix();
			}
		if(tape)
		{
			GlStateManager.pushMatrix();
			GlStateManager.translate(TAPE_X, TAPE_Y, TAPE_Z);
			item(te.clientTape, TAPE);
			GlStateManager.popMatrix();
		}
		RenderHelper.disableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	/** An item facing the front (north), size pixels wide: the FIXED view of a flat item is a whole block (16 px) wide. */
	static void item(ItemStack stack, float size)
	{
		float s = size;
		GlStateManager.scale(s, s, s);
		Minecraft.getMinecraft().getRenderItem().renderItem(stack, TransformType.FIXED);
	}

	/** An item lying face up, its top to the back; a block stands on the plate instead of sinking half into it. */
	static void lying(ItemStack stack, float size)
	{
		IBakedModel model = Minecraft.getMinecraft().getRenderItem().getItemModelWithOverrides(stack, null, null);
		GlStateManager.translate(0, model.isGui3d() ? size / 4 : .1F, 0);
		GlStateManager.rotate(90, 1, 0, 0);
		item(stack, size);
	}

	/** The outline of the chosen item's icon in ink on the tilted sheet, DRAWING pixels wide. */
	static void drawOutline(ItemStack stack)
	{
		TextureAtlasSprite sprite = Minecraft.getMinecraft().getRenderItem().getItemModelWithOverrides(stack, null, null).getParticleTexture();
		int[] edge = OUTLINES.computeIfAbsent(sprite, RenderInstrumentationWorkbench::outline);
		if(edge.length < 2)
			return;
		int w = edge[0], h = edge[1];
		float p = DRAWING / Math.max(w, h);
		GlStateManager.pushMatrix();
		GlStateManager.translate(HINGE_X, HINGE_Y, HINGE_Z);
		GlStateManager.rotate(-22.5F, 1, 0, 0);
		GlStateManager.translate(SHEET_CX - HINGE_X, SHEET_TOP - HINGE_Y, SHEET_CZ - HINGE_Z);
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.enableBlend();
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		BufferBuilder b = Tessellator.getInstance().getBuffer();
		b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		for(int i = 2; i + 1 < edge.length; i += 2)
		{
			// seen from the front the icon's left is east (+x) and its top the back (+z)
			float x0 = (w / 2F - edge[i]) * p, z0 = (h / 2F - edge[i + 1]) * p, x1 = x0 - p, z1 = z0 - p;
			b.pos(x1, 0, z1).color(INK_R, INK_G, INK_B, INK_A).endVertex();
			b.pos(x1, 0, z0).color(INK_R, INK_G, INK_B, INK_A).endVertex();
			b.pos(x0, 0, z0).color(INK_R, INK_G, INK_B, INK_A).endVertex();
			b.pos(x0, 0, z1).color(INK_R, INK_G, INK_B, INK_A).endVertex();
		}
		Tessellator.getInstance().draw();
		GlStateManager.disableBlend();
		GlStateManager.enableTexture2D();
		GlStateManager.popMatrix();
	}

	/** w, h, then x,y of every opaque pixel that touches a clear one or the icon's edge. */
	static int[] outline(TextureAtlasSprite sprite)
	{
		if(sprite.getFrameCount() == 0)
			return new int[0];
		int w = sprite.getIconWidth(), h = sprite.getIconHeight();
		int[] px = sprite.getFrameTextureData(0)[0];
		java.util.List<Integer> out = new java.util.ArrayList<>();
		out.add(w);
		out.add(h);
		for(int y = 0; y < h; y++)
			for(int x = 0; x < w; x++)
				if(opaque(px, w, h, x, y) && (!opaque(px, w, h, x - 1, y) || !opaque(px, w, h, x + 1, y) || !opaque(px, w, h, x, y - 1) || !opaque(px, w, h, x, y + 1)))
				{
					out.add(x);
					out.add(y);
				}
		return out.stream().mapToInt(Integer::intValue).toArray();
	}

	static boolean opaque(int[] px, int w, int h, int x, int y)
	{
		return x >= 0 && y >= 0 && x < w && y < h && (px[y * w + x] >>> 24) > 32;
	}
}
