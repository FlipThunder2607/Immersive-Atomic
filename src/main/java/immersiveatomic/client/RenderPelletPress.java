package immersiveatomic.client;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TilePelletPress;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.model.IModel;
import org.lwjgl.opengl.GL11;

/**
 * The Pellet Press at work (09/12/2026): every part its Blockbench clip moves, played from the lot ({@link PressClip}). At rest they
 * stand in the clip's last frame; what only shows while it works (powder, pellets, boats) is shrunk to nothing then and not drawn.
 * One display list a part; mirrored machines draw the same parts mirrored.
 */
public class RenderPelletPress extends TileEntitySpecialRenderer<TilePelletPress>
{
	static final String ANIM = "block/obj/pellet_press_anim";
	static PressClip clip;
	static final Map<String, IBakedModel> PARTS = new HashMap<>();
	private static final FloatBuffer MATRIX = GLAllocation.createDirectFloatBuffer(16);

	static JsonObject json(String path) throws Exception
	{
		try(Reader r = new InputStreamReader(Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(ImmersiveAtomic.MODID, path))
				.getInputStream(), StandardCharsets.UTF_8))
		{
			return new JsonParser().parse(r).getAsJsonObject();
		}
	}

	public static void bake()
	{
		PARTS.clear();
		clip = null;
		try
		{
			JsonObject side = json("models/" + ANIM + ".json");
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : side.getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			IModel model = RenderFilterPress.load(ANIM + ".obj", textures.build());
			for(Map.Entry<String, JsonElement> p : side.getAsJsonObject("parts").entrySet())
				PARTS.put(p.getKey(), RenderFilterPress.bakeGroup(model, p.getKey()));
			clip = new PressClip(json("models/block/obj/pellet_press_clip.json"));
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the pellet press' moving parts", e);
			PARTS.clear();
			clip = null;
		}
	}

	@Override
	public void render(TilePelletPress te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster() || clip == null || !ViewDistance.moving(x, y, z))
			return;
		float work = te.shownWork(partialTicks);
		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
		int light = te.getWorld().getCombinedLight(pos.up(), 0);

		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		GlStateManager.translate(0.5, 0, 0.5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(te.getFacing()), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		boolean mirrored = te.isMirrored();
		if(mirrored)
		{
			// the mirrored OBJs swap z for 1 - z
			GlStateManager.translate(0, 0, 1);
			GlStateManager.scale(1, 1, -1);
			GlStateManager.cullFace(GlStateManager.CullFace.FRONT);
		}
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.shadeModel(Minecraft.isAmbientOcclusionEnabled() ? GL11.GL_SMOOTH : GL11.GL_FLAT);
		GlStateManager.enableCull();
		GlStateManager.disableLighting();
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16 & 0xFFFF);
		for(PressClip.Part part : clip.parts)
		{
			IBakedModel model = PARTS.get(part.key);
			if(model == null)
				continue;
			float t = clip.time(part, work, te.shownNeed, te.shownDrum);
			if(!part.shown(t))
				continue;
			GlStateManager.pushMatrix();
			MATRIX.clear();
			MATRIX.put(part.gl(t));
			MATRIX.flip();
			GlStateManager.multMatrix(MATRIX);
			ModelLists.draw(state, model);
			GlStateManager.popMatrix();
		}
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.BACK);
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	@Override
	public boolean isGlobalRenderer(TilePelletPress te)
	{
		return false;
	}
}
