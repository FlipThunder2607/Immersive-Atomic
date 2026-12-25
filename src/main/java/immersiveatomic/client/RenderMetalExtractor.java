package immersiveatomic.client;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.LinkedHashMap;
import java.nio.FloatBuffer;
import org.lwjgl.BufferUtils;
import com.google.gson.JsonArray;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileMetalExtractor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.fluids.Fluid;

/** The extractor's moving parts, following the authored cycle; the body is in the block model. */
public class RenderMetalExtractor extends TileEntitySpecialRenderer<TileMetalExtractor>
{
	static final String ANIM = "block/obj/metal_extractor_anim";
	static final GlowLayer GLOW = new GlowLayer("metal_extractor", new String[]{"gauges", "led_red", "led_green"},
			ImmutableMap.of("#atlas", "immersiveatomic:blocks/metal_extractor_led_emissive")).offsetPanelFaces();
	static final String CARRIAGE = "electrode_carriage";
	private static final float[] DEPOSIT_TINT = {.74F, .60F, .48F};
	static final Map<String, Motion> MOTIONS = new LinkedHashMap<>();
	static MetalExtractorScrapEffects scrapEffects;
	static final Motion[] plates = new Motion[TileMetalExtractor.PLATES];
	final FloatBuffer frameMatrix = BufferUtils.createFloatBuffer(16);

	static final class Motion
	{
		final IBakedModel normal, mirrored;
		final float[][] frames;

		Motion(IModel normal, IModel mirrored, String group, JsonArray samples)
		{
			this.normal = RenderFilterPress.bakeGroup(normal, group);
			this.mirrored = RenderFilterPress.bakeGroup(mirrored, group);
			frames = new float[samples.size()][16];
			for(int f = 0; f < frames.length; f++)
				for(int i = 0; i < 16; i++)
					frames[f][i] = samples.get(f).getAsJsonArray().get(i).getAsFloat();
		}

		float translation(int axis, float tick)
		{
			int from = Math.min(frames.length - 1, (int)Math.max(0, tick));
			int to = Math.min(frames.length - 1, from + 1);
			float part = Math.max(0, Math.min(1, tick - from));
			return frames[from][12 + axis] + part * (frames[to][12 + axis] - frames[from][12 + axis]);
		}
	}

	/** The material colour of a plate tier (ItemElectrode.colour), or null for an empty slot. */
	static float[] tierColour(int tier)
	{
		switch(tier)
		{
			case 1: return IAContent.itemElectrodeSteel.colour;
			case 2: return IAContent.itemElectrodeLeadSilver.colour;
			case 3: return IAContent.itemElectrodeElectrum.colour;
			default: return null;
		}
	}

	static final float VAT_X0 = -1.56F, VAT_X1 = .86F, VAT_Z0 = -3.35F, VAT_Z1 = .43F, VAT_FLOOR = .15F, VAT_FULL = 1.26F;
	// The window aperture is on the front wall. Keep the fluid between the glass and the inner liner.
	static final float WINDOW_Z0 = -.53F, WINDOW_Z1 = .08F;

	/** Called from ModelBakeEvent: bakes each moving part on its own. */
	static void bake()
	{
		scrapEffects = null;
		MOTIONS.clear();
		GLOW.bake();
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
			JsonObject frames = side.getAsJsonObject("frames");
			for(Map.Entry<String, JsonElement> part : frames.entrySet())
				MOTIONS.put(part.getKey(), new Motion(normal, mirrored, part.getKey(), part.getValue().getAsJsonArray()));
			for(int k = 0; k < plates.length; k++)
				plates[k] = new Motion(normal, mirrored, "plate" + k, frames.getAsJsonArray(CARRIAGE));
			if(side.has("scrapEffects"))
				scrapEffects = new MetalExtractorScrapEffects(side.getAsJsonObject("scrapEffects"),
						MOTIONS.get(CARRIAGE), MOTIONS.get("moving_scraper_comb"), MOTIONS.get("scrap_tray"));
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the metal extractor moving parts", e);
			MOTIONS.clear();
		}
	}

	@Override
	public void render(TileMetalExtractor te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster() || MOTIONS.isEmpty())
			return;
		if(!ViewDistance.moving(x, y, z))
		{
			panel(te, te.getWorld().getBlockState(te.getPos()), x, y, z);
			return;
		}
		float t = te.clientPhaseTicks + (te.clientRunning ? partialTicks : 0);
		float c = te.clientCollect < 0 ? -1 : te.clientCollect + (te.clientCollecting ? partialTicks : 0);
		float frame = Math.max(0, c);
		float coat = TileMetalExtractor.coat(te.clientPhase, t, c);
		float plateCoat = coat * (1 - Math.max(0, TileMetalExtractor.scraper(c)));
		boolean mirrored = te.isMirrored();

		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		// Same turn as the blockstate (y 0 / 90 / 180 / 270 for north / east / south / west); the mirrored OBJ is already mirrored
		GlStateManager.translate(0.5, 0, 0.5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(te.getFacing()), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);

		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
		int light = te.getWorld().getCombinedLight(pos.up(2), 0);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.shadeModel(Minecraft.isAmbientOcclusionEnabled() ? GL11.GL_SMOOTH : GL11.GL_FLAT);
		GlStateManager.disableCull();
		for(Motion part : MOTIONS.values())
			draw(part, state, light, mirrored, frame, null);
		for(int k = 0; k < plates.length; k++)
		{
			float[] colour = tierColour(te.clientPlates[k]);
			if(colour == null)
				continue;
			if(plateCoat > 0)
			{
				float[] tint = new float[3];
				for(int channel = 0; channel < tint.length; channel++)
					tint[channel] = colour[channel] * (1 + (DEPOSIT_TINT[channel] - 1) * plateCoat);
				colour = tint;
			}
			draw(plates[k], state, light, mirrored, frame, colour);
		}
		if(mirrored)
			mirror();
		GlStateManager.disableLighting();
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16);
		if(te.clientVat > 0)
			renderVatFluid(te.clientDepleted ? IAContent.fluidDepletedEffluent : IAContent.fluidEffluent,
					VAT_FLOOR + (VAT_FULL - VAT_FLOOR) * Math.min(1, te.clientVat / (float)TileMetalExtractor.BATCH));
		if(scrapEffects != null)
		{
			if(coat > 0)
				scrapEffects.renderCrust(te.clientPlates, coat, c, light);
			scrapEffects.renderFlecks(te.clientPlates, c);
		}
		GlStateManager.enableLighting();
		RenderHelper.enableStandardItemLighting();
		if(scrapEffects != null && c >= TileMetalExtractor.TRAY_IN && c < TileMetalExtractor.TRAY_HOME)
			scrapEffects.renderFragments(te.clientPlates, c, mirrored);
		GlStateManager.enableCull();
		GlStateManager.popMatrix();
		panel(te, state, x, y, z);
	}

	private static void panel(TileMetalExtractor te, IBlockState state, double x, double y, double z)
	{
		if(te.clientPowered)
			GLOW.render(state, te.getFacing(), te.isMirrored(), x, y, z, true, !te.clientRunning, te.clientRunning);
	}

	private void mirror()
	{
		GlStateManager.translate(0, 0, 1);
		GlStateManager.scale(1, 1, -1);
	}

	private void draw(Motion motion, IBlockState state, int light, boolean mirrored, float tick, float[] tint)
	{
		GlStateManager.pushMatrix();
		if(mirrored) mirror();
		int from = Math.min(motion.frames.length - 1, (int)tick);
		int to = Math.min(motion.frames.length - 1, from + 1);
		float blend = Math.min(1, tick - from);
		frameMatrix.clear();
		for(int i = 0; i < 16; i++)
			frameMatrix.put(motion.frames[from][i] + blend * (motion.frames[to][i] - motion.frames[from][i]));
		frameMatrix.flip();
		GlStateManager.multMatrix(frameMatrix);
		if(mirrored) mirror();
		if(tint == null)
			ModelLists.drawTurning(mirrored ? motion.mirrored : motion.normal, state, light);
		else
			ModelLists.drawShaded(state, mirrored ? motion.mirrored : motion.normal, light, tint);
		GlStateManager.popMatrix();
	}

	/** Draw the surface and the vertical liquid visible through the vat window at the same level. */
	static void renderVatFluid(Fluid f, float y)
	{
		TextureAtlasSprite s = RenderChemicalProcessor.sprite(f.getStill().toString());
		BufferBuilder buf = Tessellator.getInstance().getBuffer();
		buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		for(float xa = VAT_X0; xa < VAT_X1 - 1e-4F; xa = Math.min(VAT_X1, xa + 1))
		{
			float xb = Math.min(VAT_X1, xa + 1);
			for(float za = VAT_Z0; za < VAT_Z1 - 1e-4F; za = Math.min(VAT_Z1, za + 1))
			{
				float zb = Math.min(VAT_Z1, za + 1);
				float u0 = s.getInterpolatedU(0), u1 = s.getInterpolatedU((xb - xa) * 16), v0 = s.getInterpolatedV(0), v1 = s.getInterpolatedV((zb - za) * 16);
				buf.pos(xa, y, za).tex(u0, v0).color(1F, 1F, 1F, 1F).endVertex();
				buf.pos(xa, y, zb).tex(u0, v1).color(1F, 1F, 1F, 1F).endVertex();
				buf.pos(xb, y, zb).tex(u1, v1).color(1F, 1F, 1F, 1F).endVertex();
				buf.pos(xb, y, za).tex(u1, v0).color(1F, 1F, 1F, 1F).endVertex();
			}
		}
		float u0 = s.getMinU(), u1 = s.getInterpolatedU((WINDOW_Z1 - WINDOW_Z0) * 16);
		for(float bottom = VAT_FLOOR; bottom < y - 1e-4F; bottom += 1)
		{
			float top = Math.min(bottom + 1, y);
			float v0 = s.getMaxV(), v1 = s.getInterpolatedV(16 * (1 - (top - bottom)));
			buf.pos(VAT_X0, bottom, WINDOW_Z0).tex(u0, v0).color(1F, 1F, 1F, 1F).endVertex();
			buf.pos(VAT_X0, bottom, WINDOW_Z1).tex(u1, v0).color(1F, 1F, 1F, 1F).endVertex();
			buf.pos(VAT_X0, top, WINDOW_Z1).tex(u1, v1).color(1F, 1F, 1F, 1F).endVertex();
			buf.pos(VAT_X0, top, WINDOW_Z0).tex(u0, v1).color(1F, 1F, 1F, 1F).endVertex();
		}
		Tessellator.getInstance().draw();
	}

	/** Drawn whenever the machine's render box is on screen, not only while the master's chunk section is. */
	@Override
	public boolean isGlobalRenderer(TileMetalExtractor te)
	{
		return te.isMaster();
	}
}
