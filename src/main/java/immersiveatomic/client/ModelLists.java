package immersiveatomic.client;

import java.util.IdentityHashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;

/**
 * The machines' moving and glowing parts, each compiled once into a display list and then only called, turned by the
 * renderer. Building them again every frame (vertex by vertex, with smooth lighting read from the world for every face)
 * cost most of the frame near a turning drum. Lit by the lightmap set before the call: the world's light at the machine,
 * or full bright.
 */
public final class ModelLists
{
	private static final Map<IBakedModel, Integer> LISTS = new IdentityHashMap<>();

	private ModelLists()
	{
	}

	/** Draws the model, compiling it on its first use. */
	public static void draw(IBlockState state, IBakedModel model)
	{
		if(model == null)
			return;
		Integer id = LISTS.get(model);
		if(id == null)
		{
			id = GLAllocation.generateDisplayLists(1);
			GlStateManager.glNewList(id, GL11.GL_COMPILE);
			Minecraft.getMinecraft().getBlockRendererDispatcher().getBlockModelRenderer().renderModelBrightnessColor(state, model, 1, 1, 1, 1);
			GlStateManager.glEndList();
			LISTS.put(model, id);
		}
		GlStateManager.callList(id);
	}

	/** Draws the model in the world's light at the given packed light (World.getCombinedLight). */
	public static void drawLit(IBlockState state, IBakedModel model, int packedLight)
	{
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, packedLight & 0xFFFF, packedLight >> 16 & 0xFFFF);
		draw(state, model);
	}

	/** Tinted parts (a cloth by its wear, a plate by its load): one list per model and colour, the colour cut to 32 steps a channel. */
	private static final Map<IBakedModel, Map<Integer, Integer>> TINTED = new IdentityHashMap<>();

	/** drawLit with the model's colour multiplied by tint (r, g, b, 0 to 1); null draws it as textured. */
	public static void drawLit(IBlockState state, IBakedModel model, int packedLight, float[] tint)
	{
		if(tint == null || model == null)
		{
			drawLit(state, model, packedLight);
			return;
		}
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, packedLight & 0xFFFF, packedLight >> 16 & 0xFFFF);
		int r = step(tint[0]), g = step(tint[1]), b = step(tint[2]);
		Map<Integer, Integer> lists = TINTED.computeIfAbsent(model, k -> new java.util.HashMap<>());
		Integer id = lists.get(r << 10 | g << 5 | b);
		if(id == null)
		{
			id = GLAllocation.generateDisplayLists(1);
			GlStateManager.glNewList(id, GL11.GL_COMPILE);
			Minecraft.getMinecraft().getBlockRendererDispatcher().getBlockModelRenderer().renderModelBrightnessColor(state, model, 1, r / 31F, g / 31F, b / 31F);
			GlStateManager.glEndList();
			lists.put(r << 10 | g << 5 | b, id);
		}
		GlStateManager.callList(id);
	}

	/** Shaded parts: like a chunk, each face darker by its direction (top 1, sides 0.8 / 0.6, bottom 0.5). One list per model and colour. */
	private static final Map<IBakedModel, Map<Integer, Integer>> SHADED = new IdentityHashMap<>();

	/** drawLit with the block shading by face direction and an optional tint (null = as textured). */
	public static void drawShaded(IBlockState state, IBakedModel model, int packedLight, float[] tint)
	{
		if(model == null)
			return;
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, packedLight & 0xFFFF, packedLight >> 16 & 0xFFFF);
		int r = tint == null ? 31 : step(tint[0]), g = tint == null ? 31 : step(tint[1]), b = tint == null ? 31 : step(tint[2]);
		Map<Integer, Integer> lists = SHADED.computeIfAbsent(model, k -> new java.util.HashMap<>());
		Integer id = lists.get(r << 10 | g << 5 | b);
		if(id == null)
		{
			id = GLAllocation.generateDisplayLists(1);
			GlStateManager.glNewList(id, GL11.GL_COMPILE);
			net.minecraft.client.renderer.Tessellator tess = net.minecraft.client.renderer.Tessellator.getInstance();
			net.minecraft.client.renderer.BufferBuilder buf = tess.getBuffer();
			buf.begin(GL11.GL_QUADS, net.minecraft.client.renderer.vertex.DefaultVertexFormats.ITEM);
			java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> quads = new java.util.ArrayList<>(model.getQuads(state, null, 0));
			for(net.minecraft.util.EnumFacing f : net.minecraft.util.EnumFacing.values())
				quads.addAll(model.getQuads(state, f, 0));
			for(net.minecraft.client.renderer.block.model.BakedQuad q : quads)
			{
				float d = net.minecraftforge.client.model.pipeline.LightUtil.diffuseLight(q.getFace());
				int c = 0xFF000000 | Math.round(r / 31F * d * 255) << 16 | Math.round(g / 31F * d * 255) << 8 | Math.round(b / 31F * d * 255);
				net.minecraftforge.client.model.pipeline.LightUtil.renderQuadColor(buf, q, c);
			}
			tess.draw();
			GlStateManager.glEndList();
			lists.put(r << 10 | g << 5 | b, id);
		}
		GlStateManager.callList(id);
	}

	private static final Map<IBakedModel, Integer> TURNING = new IdentityHashMap<>();
	/** What moves is a little darker than the machine round it, so that it does not stand out (the user, 24/12/2026). */
	private static final int TURNING_COLOUR = 0xFFD9D9D9;

	/**
	 * Parts that turn: the shade follows the face as it goes round (drawShaded's is fixed to the part, and without any they look washed out).
	 * The game's own two lights, which the dispatcher has placed for the world before each tile entity, on each face's true normal.
	 */
	public static void drawTurning(IBakedModel model, IBlockState state, int packedLight)
	{
		if(model == null)
			return;
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, packedLight & 0xFFFF, packedLight >> 16 & 0xFFFF);
		GlStateManager.enableLighting();
		GlStateManager.enableLight(0);
		GlStateManager.enableLight(1);
		GlStateManager.enableColorMaterial();
		Integer id = TURNING.get(model);
		if(id == null)
		{
			id = GLAllocation.generateDisplayLists(1);
			GlStateManager.glNewList(id, GL11.GL_COMPILE);
			net.minecraft.client.renderer.Tessellator tess = net.minecraft.client.renderer.Tessellator.getInstance();
			net.minecraft.client.renderer.BufferBuilder buf = tess.getBuffer();
			buf.begin(GL11.GL_QUADS, net.minecraft.client.renderer.vertex.DefaultVertexFormats.ITEM);
			java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> quads = new java.util.ArrayList<>(model.getQuads(state, null, 0));
			for(net.minecraft.util.EnumFacing f : net.minecraft.util.EnumFacing.values())
				quads.addAll(model.getQuads(state, f, 0));
			for(net.minecraft.client.renderer.block.model.BakedQuad q : quads)
			{
				net.minecraftforge.client.model.pipeline.LightUtil.renderQuadColor(buf, q, TURNING_COLOUR);
				float[] n = normal(q.getVertexData(), q.getFormat().getIntegerSize());
				buf.putNormal(n[0], n[1], n[2]);
			}
			tess.draw();
			GlStateManager.glEndList();
			TURNING.put(model, id);
		}
		GlStateManager.callList(id);
		GlStateManager.disableColorMaterial();
		GlStateManager.disableLight(0);
		GlStateManager.disableLight(1);
		GlStateManager.disableLighting();
		GlStateManager.color(1, 1, 1, 1);
	}

	/** A quad's normal, from its diagonals (a triangle repeats a corner). */
	static float[] normal(int[] data, int stride)
	{
		float[] a = new float[3], b = new float[3];
		for(int i = 0; i < 3; i++)
		{
			a[i] = Float.intBitsToFloat(data[2 * stride + i]) - Float.intBitsToFloat(data[i]);
			b[i] = Float.intBitsToFloat(data[3 * stride + i]) - Float.intBitsToFloat(data[stride + i]);
		}
		float x = a[1] * b[2] - a[2] * b[1], y = a[2] * b[0] - a[0] * b[2], z = a[0] * b[1] - a[1] * b[0];
		float length = (float)Math.sqrt(x * x + y * y + z * z);
		return length == 0 ? new float[]{0, 1, 0} : new float[]{x / length, y / length, z / length};
	}

	static int step(float c)
	{
		return Math.round(Math.max(0, Math.min(1, c)) * 31);
	}

	/** Called from ModelBakeEvent: the models are baked anew, the old lists go. */
	public static void clear()
	{
		for(int id : LISTS.values())
			GLAllocation.deleteDisplayLists(id);
		LISTS.clear();
		for(Map<Integer, Integer> lists : TINTED.values())
			for(int id : lists.values())
				GLAllocation.deleteDisplayLists(id);
		TINTED.clear();
		for(int id : TURNING.values())
			GLAllocation.deleteDisplayLists(id);
		TURNING.clear();
		for(Map<Integer, Integer> lists : SHADED.values())
			for(int id : lists.values())
				GLAllocation.deleteDisplayLists(id);
		SHADED.clear();
	}
}
