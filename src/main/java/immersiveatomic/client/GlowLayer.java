package immersiveatomic.client;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import immersiveatomic.ImmersiveAtomic;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.IModel;

/**
 * The glowing bits of a machine, drawn again over its model, full bright, while they are lit: a burner's flame, the
 * heaters' hot elements, a panel's signal lamp. Each glowing part is a group of the machine's _anim OBJ (bb2obj.py's
 * "glow" rules: the faces stay in the static model too); it is baked with every texture made transparent but the
 * glowing ones (their emissive layer: only the pixels that glow), so the rest of the part keeps the world's light.
 */
public class GlowLayer
{
	public static final String TRANSPARENT = ImmersiveAtomic.MODID + ":blocks/transparent";
	final String anim;
	final String[] parts;
	/** Texture key -> its emissive layer; a key mapped to null keeps its own texture (it glows whole, as a flame). */
	final Map<String, String> emissive;
	IBakedModel[] normal, mirrored;
	boolean pullForward = true;
	private boolean coplanar;
	private static final float PANEL_FACE_OFFSET = 1 / 1024F;
	private boolean offsetPanelFaces;
	float strength = 1;

	public GlowLayer(String machine, String[] parts, Map<String, String> emissive)
	{
		this.anim = "block/obj/" + machine + "_anim";
		this.parts = parts;
		this.emissive = emissive;
	}

	/** For parts that have their own plane: no pull towards the eye, which up close drew them over what stands in front of them. */
	public GlowLayer ownPlane()
	{
		pullForward = false;
		return this;
	}

	/** For parts exported exactly on the static faces (no lift): the pull also follows the face's slope. */
	public GlowLayer coplanar()
	{
		coplanar = true;
		return this;
	}

	/** Give a panel's lenses and glass a separate surface along the face normal. */
	public GlowLayer offsetPanelFaces()
	{
		offsetPanelFaces = true;
		return ownPlane();
	}

	private IBakedModel bakePart(IModel model, String group)
	{
		IBakedModel baked = RenderFilterPress.bakeGroup(model, group);
		if(!offsetPanelFaces)
			return baked;
		return new BakedModelWrapper<IBakedModel>(baked)
		{
			@Override
			public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand)
			{
				List<BakedQuad> original = baked.getQuads(state, side, rand);
				List<BakedQuad> shifted = new ArrayList<>(original.size());
				for(BakedQuad quad : original)
				{
					EnumFacing normal = quad.getFace();
					shifted.add(SlicedMachineModel.moved(quad, PANEL_FACE_OFFSET * normal.getXOffset(),
							PANEL_FACE_OFFSET * normal.getYOffset(), PANEL_FACE_OFFSET * normal.getZOffset()));
				}
				return shifted;
			}
		};
	}

	/** Called from ModelBakeEvent. */
	void bake()
	{
		normal = new IBakedModel[parts.length];
		mirrored = new IBakedModel[parts.length];
		try
		{
			JsonObject side;
			try(Reader r = new InputStreamReader(Minecraft.getMinecraft().getResourceManager()
					.getResource(new ResourceLocation(ImmersiveAtomic.MODID, "models/" + anim + ".json")).getInputStream(), StandardCharsets.UTF_8))
			{
				side = new JsonParser().parse(r).getAsJsonObject();
			}
			Map<String, String> textures = new HashMap<>();
			for(Map.Entry<String, JsonElement> e : side.getAsJsonObject("textures").entrySet())
			{
				String key = e.getKey();
				if(!key.startsWith("#"))
					textures.put(key, e.getValue().getAsString());
				else if(emissive.containsKey(key))
					textures.put(key, emissive.get(key) != null ? emissive.get(key) : e.getValue().getAsString());
				else
					textures.put(key, TRANSPARENT);
			}
			IModel n = RenderFilterPress.load(anim + ".obj", ImmutableMap.copyOf(textures)), m = RenderFilterPress.load(anim + "_mirrored.obj", ImmutableMap.copyOf(textures));
			for(int i = 0; i < parts.length; i++)
			{
				normal[i] = bakePart(n, parts[i]);
				mirrored[i] = bakePart(m, parts[i]);
			}
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the glowing parts of " + anim, e);
		}
	}

	/**
	 * Draws the lit parts over the machine, at the master's render position (x, y, z), turned like the blockstate.
	 * lit[i] for parts[i].
	 */
	public void render(IBlockState state, EnumFacing facing, boolean isMirrored, double x, double y, double z, boolean... lit)
	{
		if(ViewDistance.lights(x, y, z))
			draw(240 << 16 | 240, state, facing, isMirrored, x, y, z, lit);
	}

	/** Full bright at the given strength (0 to 1), for what heats up and cools down: the display lists keep their own colour, so the blending fades them. */
	public void renderFaded(float strength, IBlockState state, EnumFacing facing, boolean isMirrored, double x, double y, double z, boolean... lit)
	{
		this.strength = strength;
		render(state, facing, isMirrored, x, y, z, lit);
		this.strength = 1;
	}

	/** Heating up (0 to 1): first dull and see-through, then opaque and bright. */
	public void renderHeating(float heat, IBlockState state, EnumFacing facing, boolean isMirrored, double x, double y, double z, boolean... lit)
	{
		if(heat <= 0 || !ViewDistance.lights(x, y, z))
			return;
		int light = (int)(240 * (.2F + .8F * heat));
		strength = Math.min(1, heat * 3);
		draw(light << 16 | light, state, facing, isMirrored, x, y, z, lit);
		strength = 1;
	}

	/** The same, in the given packed light instead of full bright: for what only reflects the world's light, such as a window's glass. */
	public void renderLitBy(int packedLight, IBlockState state, EnumFacing facing, boolean isMirrored, double x, double y, double z, boolean... lit)
	{
		if(ViewDistance.moving(x, y, z))
			draw(packedLight, state, facing, isMirrored, x, y, z, lit);
	}

	private void draw(int packedLight, IBlockState state, EnumFacing facing, boolean isMirrored, double x, double y, double z, boolean... lit)
	{
		if(normal == null)
			return;
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		GlStateManager.translate(0.5, 0, 0.5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(facing), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableLighting();
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, packedLight & 0xFFFF, packedLight >> 16 & 0xFFFF);
		GlStateManager.enableBlend();
		if(strength < 1)
		{
			// the static model under it keeps the depth: the lifted parts stand a hair past its edges, and hid there what is drawn after (the kiln's drum)
			GlStateManager.depthMask(false);
			GL14.glBlendColor(0, 0, 0, strength);
			GlStateManager.blendFunc(GL11.GL_CONSTANT_ALPHA, GL11.GL_ONE_MINUS_CONSTANT_ALPHA);
		}
		else
			GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		GlStateManager.enableAlpha();
		GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
		// drawn on the static model's own faces: pulled a hair towards the eye so it wins the depth test. Only a hair: the
		// offset's units grow with the distance (depth precision), and with -10 the electrolyzer's cells showed through the
		// electrolyte tank over them when seen from afar (the user, 21/11/2026)
		if(pullForward)
		{
			GlStateManager.enablePolygonOffset();
			// no slope factor for the lifted parts: on a face seen almost edge-on from afar the slope is blocks per pixel, and
			// the electrolyzer's cells were pulled through the tank in front of them (21/12/2026)
			if(coplanar)
				GlStateManager.doPolygonOffset(-1, -2);
			else
				GlStateManager.doPolygonOffset(0, -4);
		}
		for(int i = 0; i < parts.length; i++)
		{
			IBakedModel model = isMirrored ? mirrored[i] : normal[i];
			if(model != null && i < lit.length && lit[i])
				ModelLists.draw(state, model);
		}
		GlStateManager.disablePolygonOffset();
		if(strength < 1)
		{
			GlStateManager.depthMask(true);
			GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		}
		GlStateManager.disableBlend();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}
}
