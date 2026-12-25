package immersiveatomic.client;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileHFKiln;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.model.IModel;

/**
 * The turning parts of the Hydrofluoric Acid Kiln (drawn by the master only), while it runs, spinning up and down
 * smoothly: the drum (its shell, riding rings and girth gear) round its axis; the pinion on the gearbox, meshed with the
 * girth gear (three times the drum's speed, the other way: 24 teeth on the gear, 8 on the pinion); the four support
 * rollers under the riding rings (turned by the rings, the other way round). They come from
 * models/block/obj/hf_kiln_anim (written by bb2obj.py, modelled at rest); the rest is the static blockstate model. Axes
 * are in the master's model space (reference orientation, before the blockstate turn): Blockbench (X, Y, Z) -> blocks
 * ((Z - 5) / 2, (Y - 4) / 2, (9 - X) / 2) (the octagonal model, 14/11/2026: master x201 y6 z473 of the build x200..204,
 * y4..8, z469..477). Every axis runs along the kiln (north-south), level.
 */
public class RenderHFKiln extends TileEntitySpecialRenderer<TileHFKiln>
{
	static final String ANIM = "block/obj/hf_kiln_anim";
	static final String[] PARTS = {"drum", "pinion", "roller0", "roller1", "roller2", "roller3"};
	/** Per part: axis point x, y (blocks; z of the point is on the kiln's middle), direction's y per block along -z, speed (x the drum's). */
	static final float[][] AXES = {
			{0.9625F, 0.7F, 0, 1F},                         // drum: Y 5.4, Z 6.925
			{2.235F, -0.14F, 0, -3F},                       // pinion: Y 3.72, Z 9.47; 8 teeth on the girth gear's 24
			{0.16F, -0.4475F, 0, -2.37F / 0.675F},          // rollers: Y 3.105, Z 5.32 / 8.53; the ring's radius over the roller's
			{1.765F, -0.4475F, 0, -2.37F / 0.675F},
			{0.16F, -0.4475F, 0, -2.37F / 0.675F},
			{1.765F, -0.4475F, 0, -2.37F / 0.675F},
	};
	/** The axes' common point along the kiln (z of the drum's middle, Blockbench X 8). */
	static final float AXIS_Z = 0.5F;
	static IBakedModel[] parts = new IBakedModel[PARTS.length], partsMirrored = new IBakedModel[PARTS.length];
	/** The heating jacket and the heaters (group "heater"): out, lit, and the emissive layer (only the glowing pixels). */
	static IBakedModel glowOff, glowOffMirrored, glowOn, glowOnMirrored, glowEmissive, glowEmissiveMirrored;
	static final ImmutableMap<String, String> EMISSIVE = ImmutableMap.of("#furnace_heater", "immersiveatomic:blocks/furnace_heater_active_emissive",
			"#metal_decoration0_coil_lv_side", "immersiveatomic:blocks/kiln_coil_glow_emissive");
	static final String TRANSPARENT = "immersiveatomic:blocks/transparent";
	static final ImmutableMap<String, String> LIT = ImmutableMap.of("#furnace_heater", "immersiveatomic:blocks/furnace_heater_active",
			"#metal_decoration0_coil_lv_side", "immersiveatomic:blocks/kiln_coil_glow");

	/** Called from ModelBakeEvent: bakes each turning part on its own. */
	static void bake()
	{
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
			for(int i = 0; i < PARTS.length; i++)
			{
				parts[i] = RenderFilterPress.bakeGroup(normal, PARTS[i]);
				partsMirrored[i] = RenderFilterPress.bakeGroup(mirrored, PARTS[i]);
			}
			glowOff = RenderFilterPress.bakeGroup(normal, "glow");
			glowOffMirrored = RenderFilterPress.bakeGroup(mirrored, "glow");
			java.util.Map<String, String> lit = new java.util.HashMap<>(textures.build());
			lit.putAll(LIT);
			glowOn = RenderFilterPress.bakeGroup(RenderFilterPress.load(ANIM + ".obj", ImmutableMap.copyOf(lit)), "glow");
			glowOnMirrored = RenderFilterPress.bakeGroup(RenderFilterPress.load(ANIM + "_mirrored.obj", ImmutableMap.copyOf(lit)), "glow");
			// the emissive layer: every other texture transparent, so only the glowing pixels are drawn
			java.util.Map<String, String> emissive = new java.util.HashMap<>();
			for(String key : textures.build().keySet())
				emissive.put(key, key.startsWith("#") ? TRANSPARENT : textures.build().get(key));
			emissive.putAll(EMISSIVE);
			glowEmissive = RenderFilterPress.bakeGroup(RenderFilterPress.load(ANIM + ".obj", ImmutableMap.copyOf(emissive)), "glow");
			glowEmissiveMirrored = RenderFilterPress.bakeGroup(RenderFilterPress.load(ANIM + "_mirrored.obj", ImmutableMap.copyOf(emissive)), "glow");
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the hydrofluoric acid kiln's turning parts", e);
			parts = new IBakedModel[PARTS.length];
			partsMirrored = new IBakedModel[PARTS.length];
		}
	}


	/**
	 * The instruments on the hoods' panels (the user's model, 14/11/2026), as on the Deconversion Unit: a red LED for power
	 * without production, a green one while it runs, the manometers' faint backlight (only their glass) while it has power.
	 */
	static final GlowLayer GLOW = new GlowLayer("hf_kiln", new String[]{"led_red", "led_green", "gauges"}, ImmutableMap.of(
			"#red_led", "immersiveatomic:blocks/red_led_emissive",
			"#metal_multiblock_refinery", "immersiveatomic:blocks/enrichment_led_green_emissive",
			"#metal_multiblock_mixer", "immersiveatomic:blocks/mixer_gauge_glass_emissive"));

	@Override
	public void render(TileHFKiln te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		boolean mirrored = te.isMirrored();
		boolean lit = te.heaterLit(), powered = te.powered();
		GLOW.render(te.getWorld().getBlockState(te.getPos()), te.getFacing(), mirrored, x, y, z, powered && !lit, lit, powered || lit);
		if(!ViewDistance.moving(x, y, z))
			return;
		float drum = te.drumAngle + te.drumSpeed * TileHFKiln.DRUM_DEGREES_PER_TICK * partialTicks;
		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);

		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		// Same turn as the blockstate (y 0 / 90 / 180 / 270 for north / east / south / west); the mirrored OBJ is already mirrored
		GlStateManager.translate(0.5, 0, 0.5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(te.getFacing()), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.shadeModel(Minecraft.isAmbientOcclusionEnabled() ? GL11.GL_SMOOTH : GL11.GL_FLAT);
		GlStateManager.enableCull();
		GlStateManager.disableLighting();
		int light = te.getWorld().getCombinedLight(pos.up(), 0);
		for(int i = 0; i < PARTS.length; i++)
		{
			IBakedModel m = mirrored ? partsMirrored[i] : parts[i];
			if(m == null)
				continue;
			float[] a = AXES[i];
			// mirrored, z becomes 1 - z like the mirrored OBJ: the axis runs the other way, so the turn is reversed
			float az = mirrored ? 1 - AXIS_Z : AXIS_Z, dz = mirrored ? 1 : -1;
			GlStateManager.pushMatrix();
			GlStateManager.translate(a[0], a[1], az);
			GlStateManager.rotate(drum * a[3], 0, a[2], dz);
			GlStateManager.translate(-a[0], -a[1], -az);
			ModelLists.drawTurning(m, state, light);
			GlStateManager.popMatrix();
		}
		// The heating jacket and the heaters in the world's light (their lit textures while it runs); then, while it runs,
		// only their glowing pixels again, full bright, so they shine in the dark and the rest of the part does not
		IBakedModel glow = lit ? (mirrored ? glowOnMirrored : glowOn) : (mirrored ? glowOffMirrored : glowOff);
		GlStateManager.disableLighting();
		if(glow != null)
		{
			net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16);
			ModelLists.draw(state, glow);
		}
		IBakedModel shine = mirrored ? glowEmissiveMirrored : glowEmissive;
		if(lit && shine != null && ViewDistance.lights(x, y, z))
		{
			net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, 240, 240);
			GlStateManager.enableBlend();
			GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
			GlStateManager.enableAlpha();
			GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
			ModelLists.draw(state, shine);
			GlStateManager.disableBlend();
		}
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	@Override
	public boolean isGlobalRenderer(TileHFKiln te)
	{
		return te.isMaster();
	}
}
