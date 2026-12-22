package immersiveatomic.client;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.AssemblyStationRecipe;
import immersiveatomic.common.block.TileAssemblyStation;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.model.IModel;
import org.lwjgl.opengl.GL11;

/**
 * What the Modular Assembly Station holds, on the structure (22/11/2026, the user: the modules show on it when put in): the jig on the
 * table and its input and output deposits, and each module the jig wants, in its place, while it is installed. Places and shapes
 * come from the four equipped models (conceitos/estacao_preparo_jogo.py, groups j&lt;jig&gt;_m&lt;module&gt;, j&lt;jig&gt;_jig,
 * j&lt;jig&gt;_dep of models/block/obj/modular_assembly_station_anim, written by bb2obj.py in the master's model space).
 */
public class RenderAssemblyStation extends TileEntitySpecialRenderer<TileAssemblyStation>
{
	static final String ANIM = "block/obj/modular_assembly_station_anim";
	static final Map<String, IBakedModel> PARTS = new HashMap<>(), PARTS_MIRRORED = new HashMap<>();

	/** Called from ModelBakeEvent. */
	static void bake()
	{
		PARTS.clear();
		PARTS_MIRRORED.clear();
		try
		{
			ResourceLocation json = new ResourceLocation(ImmersiveAtomic.MODID, "models/" + ANIM + ".json");
			JsonObject side;
			try(Reader r = new InputStreamReader(Minecraft.getMinecraft().getResourceManager().getResource(json).getInputStream(), StandardCharsets.UTF_8))
			{
				side = new JsonParser().parse(r).getAsJsonObject();
			}
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : side.getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			IModel normal = RenderFilterPress.load(ANIM + ".obj", textures.build()), mirrored = RenderFilterPress.load(ANIM + "_mirrored.obj", textures.build());
			for(Map.Entry<String, JsonElement> p : side.getAsJsonObject("parts").entrySet())
			{
				String part = p.getKey();
				PARTS.put(part, RenderFilterPress.bakeGroup(normal, part));
				PARTS_MIRRORED.put(part, RenderFilterPress.bakeGroup(mirrored, part));
			}
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the assembly station's modules", e);
			PARTS.clear();
			PARTS_MIRRORED.clear();
		}
	}

	@Override
	public void render(TileAssemblyStation te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster() || PARTS.isEmpty() || !ViewDistance.moving(x, y, z))
			return;
		int jig = te.shownJig;
		if(jig < 0 || jig >= AssemblyStationRecipe.JIG_MODULES.length)
			return;
		boolean mirrored = te.isMirrored();
		Map<String, IBakedModel> parts = mirrored ? PARTS_MIRRORED : PARTS;
		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
		int light = te.getWorld().getCombinedLight(pos.up(), 0);
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		GlStateManager.translate(0.5, 0, 0.5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(te.getFacing()), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.shadeModel(Minecraft.isAmbientOcclusionEnabled() ? GL11.GL_SMOOTH : GL11.GL_FLAT);
		GlStateManager.enableCull();
		GlStateManager.disableLighting();
		draw(parts.get("j" + jig + "_jig"), state, light);
		draw(parts.get("j" + jig + "_dep"), state, light);
		for(int k = 0; k < TileAssemblyStation.MODULES; k++)
			if((te.shownModules & 1 << k) != 0)
				draw(parts.get("j" + jig + "_m" + AssemblyStationRecipe.JIG_MODULES[jig][k]), state, light);
		for(int k = 0; k < TileAssemblyStation.TAPES; k++)
			if((te.shownTapes & 1 << k) != 0)
				draw(parts.get("j" + jig + "_t" + k), state, light);      // the tapes' reels on the reel tower
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	static void draw(IBakedModel model, IBlockState state, int light)
	{
		if(model != null)
			ModelLists.drawLit(state, model, light);
	}
}
