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
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TilePrecipitationUnit;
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

/**
 * The living parts of the Precipitation Unit (drawn by the master only):
 * - the agitator (group "agitator") turns in the agitated tank while the batch precipitates;
 * - the thickener's rake (group "thickener-rake") turns slowly while the machine runs;
 * - the drum filter's drum (group "drum") turns about its horizontal axis while it dewaters;
 * - the batch in the tank, seen through its window: the purified solution rising while it fills, clouding yellow as the
 *   uranium precipitates, going down while it is dewatered.
 * Each part spins up and down smoothly. They come from models/block/obj/precipitation_unit_anim (written by bb2obj.py
 * through precipitacao_exportar_jogo.py, modelled at rest); the rest is the static blockstate model. Positions are in
 * the master's model space (reference orientation, before the blockstate turn): x = (Z + 5) / 16, y = (Y - 48) / 16,
 * z = (57 - X) / 16 from the model's Blockbench units.
 */
public class RenderPrecipitationUnit extends TileEntitySpecialRenderer<TilePrecipitationUnit>
{
	static final String ANIM = "block/obj/precipitation_unit_anim";
	/** The control panel (copied from the Chemical Processing Unit, same atlas texels): red powered but idle, green working, the gauges while powered. */
	static final GlowLayer GLOW = new GlowLayer("precipitation_unit", new String[]{"led_red", "led_green", "gauges"}, ImmutableMap.of(
			"#precipitation_unit_processamento_atlas", "immersiveatomic:blocks/chemical_processor_led_emissive")).offsetPanelFaces();
	static final String[] PARTS = {"agitator", "rake", "drum", "pulp", "bed1", "bed2", "bed3", "bed4", "bed5"};
	/** The first bed part and the thickener's floor, which its crystals grow from. */
	static final int BED = 4;
	static final float BED_FLOOR = -0.5F;
	static final IBakedModel[][] parts = new IBakedModel[2][PARTS.length];   // [mirrored][part]
	/** The agitator's and the rake's shafts (x, z), the drum's axle (y, z, along x); mirrored, z becomes 1 - z. */
	static final float AGITATOR_X = 0.5F, AGITATOR_Z = 0.8125F, RAKE_X = 0.5F, RAKE_Z = 4.125F, DRUM_Y = -0.875F, DRUM_Z = 6.8125F;
	/**
	 * The tank is octagonal inside (its liner's faces 24.2 model units from the shaft): the liquid is an octagon
	 * round the agitator's shaft, apothem TANK_APOTHEM, faces along x and z like the wall's; floor and full level.
	 */
	static final float TANK_APOTHEM = 23.9F / 16, TANK_FLOOR = -1.41F, TANK_FULL = 1.34F;
	/** The octagon's corners (x, z offsets from the shaft), 22.5 degrees off the axes so its faces are axis-aligned. */
	static final float[][] OCTAGON = new float[8][2];
	static
	{
		double r = TANK_APOTHEM / Math.cos(Math.PI / 8);
		for(int k = 0; k < 8; k++)
		{
			double t = Math.PI / 8 + k * Math.PI / 4;
			OCTAGON[k][0] = (float)(r * Math.cos(t));
			OCTAGON[k][1] = (float)(r * Math.sin(t));
		}
	}
	/**
	 * Tint of the grey pulp (thickener bed, trough, cake) per material (MAT_*), after its item: uranium golden yellow,
	 * zirconium ivory, hafnium blue grey, boric acid pale blue, silica white. Keep every value at 1 or below.
	 */
	static final float[][] PULP_TINT = {{1.00F, 0.80F, 0.24F}, {1.00F, 0.95F, 0.80F}, {0.68F, 0.73F, 0.85F}, {0.76F, 0.94F, 1.00F}, {1.00F, 1.00F, 1.00F}};
	/** Tint that takes each solution's own texture to its pulp's hue once all has precipitated (pulp colour / texture's mean). */
	static final float[][] SETTLED_TINT = {{0.90F, 0.79F, 0.58F}, {1.00F, 0.81F, 0.66F}, {0.93F, 1.00F, 0.99F}, {0.79F, 0.87F, 0.86F}, {0.88F, 0.86F, 1.00F}};

	static float[] tint(float[][] table, int material)
	{
		return table[material < 0 || material >= table.length ? 0 : material];
	}
	/** How see-through the liquid is, before and after it precipitates. */
	static final float ALPHA_CLEAR = 0.72F, ALPHA_CLOUDY = 0.9F;

	/** Called from ModelBakeEvent: bakes the moving parts on their own. */
	static void bake()
	{
		for(IBakedModel[] p : parts)
			java.util.Arrays.fill(p, null);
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
				parts[0][i] = RenderFilterPress.bakeGroup(normal, PARTS[i]);
				parts[1][i] = RenderFilterPress.bakeGroup(mirrored, PARTS[i]);
			}
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the precipitation unit's moving parts", e);
			for(IBakedModel[] p : parts)
				java.util.Arrays.fill(p, null);
		}
	}

	@Override
	public void render(TilePrecipitationUnit te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		boolean mirrored = te.isMirrored(), running = te.clientRunning, powered = te.clientPowered || running;
		GLOW.render(te.getWorld().getBlockState(te.getPos()), te.getFacing(), mirrored, x, y, z, powered && !running, running, powered);
		if(!ViewDistance.moving(x, y, z))
			return;
		// Ease towards the synced level so it rises and falls smoothly
		float now = te.getWorld().getTotalWorldTime() + partialTicks;
		te.shownLevel = LevelEasing.step(te.shownLevel, te.clientMixer / (float)TilePrecipitationUnit.BATCH_SOLUTION, te.shownAt, now);
		// the next level's crystals grow while the batch settles in the thickener
		te.shownBed = LevelEasing.step(te.shownBed, te.clientPhase == TilePrecipitationUnit.PHASE_DEWATER ? Math.min(TilePrecipitationUnit.BED_FULL, te.clientBed + te.clientPhaseTicks / (float)TilePrecipitationUnit.DEWATER_TICKS) : te.clientBed, te.shownAt, now);
		te.shownAt = now;
		float level = Math.min(1, te.shownLevel);

		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		// Same turn as the blockstate (y 0 / 90 / 180 / 270 for north / east / south / west); the mirrored OBJ is already mirrored
		GlStateManager.translate(0.5, 0, 0.5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(te.getFacing()), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);

		IBakedModel[] m = parts[mirrored ? 1 : 0];
		if(m[0] != null)
		{
			BlockPos pos = te.getPos();
			IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
			int light = te.getWorld().getCombinedLight(pos.up(), 0);
			float sign = mirrored ? -1 : 1;
			RenderHelper.disableStandardItemLighting();
			GlStateManager.shadeModel(Minecraft.isAmbientOcclusionEnabled() ? GL11.GL_SMOOTH : GL11.GL_FLAT);
			GlStateManager.enableCull();
			GlStateManager.disableLighting();
			// Turn senses as in the model's animation (precipitation.running)
			spin(state, m[0], light, AGITATOR_X, 0, mirrored ? 1 - AGITATOR_Z : AGITATOR_Z, 0, 1, 0,
					sign * (te.rotorAngle + te.rotorSpeed * TilePrecipitationUnit.ROTOR_DEGREES_PER_TICK * partialTicks));
			spin(state, m[1], light, RAKE_X, 0, mirrored ? 1 - RAKE_Z : RAKE_Z, 0, 1, 0,
					-sign * (te.rakeAngle + te.rakeSpeed * TilePrecipitationUnit.RAKE_DEGREES_PER_TICK * partialTicks));
			spin(state, m[2], light, 0, DRUM_Y, mirrored ? 1 - DRUM_Z : DRUM_Z, 1, 0, 0,
					sign * (te.drumAngle + te.drumSpeed * TilePrecipitationUnit.DRUM_DEGREES_PER_TICK * partialTicks));
			float[] pulp = tint(PULP_TINT, te.clientMaterial);
			for(int i = 0; i < TilePrecipitationUnit.BED_FULL; i++)
			{
				float height = Math.min(1, te.shownBed - i);
				if(height < 0.02F || m[BED + i] == null)
					break;
				GlStateManager.pushMatrix();
				GlStateManager.translate(0, BED_FLOOR, 0);
				GlStateManager.scale(1, height, 1);
				GlStateManager.translate(0, -BED_FLOOR, 0);
				ModelLists.drawShaded(state, m[BED + i], light, pulp);
				GlStateManager.popMatrix();
			}
			// the pulp (trough, cake) only while it dewaters
			if(te.clientPhase == TilePrecipitationUnit.PHASE_DEWATER && m[3] != null)
				ModelLists.drawShaded(state, m[3], light, pulp);
			RenderHelper.enableStandardItemLighting();
		}

		if(level > 0.002F)
		{
			// The liquid is drawn in the reference orientation, then mirrored
			if(mirrored)
			{
				GlStateManager.translate(0, 0, 1);
				GlStateManager.scale(1, 1, -1);
			}
			float p = te.precipitated(te.clientPhaseTicks + (te.clientRunning ? partialTicks : 0));
			float[] c = tint(SETTLED_TINT, te.clientMaterial);
			int fc = TilePrecipitationUnit.solutionOf(te.clientMaterial).getColor();   // the solution's own tint (white for most)
			float fr = (fc >> 16 & 255) / 255F, fg = (fc >> 8 & 255) / 255F, fb = (fc & 255) / 255F;
			float r = fr + (c[0] - fr) * p, g = fg + (c[1] - fg) * p, b = fb + (c[2] - fb) * p;
			float a = ALPHA_CLEAR + (ALPHA_CLOUDY - ALPHA_CLEAR) * p;
			GlStateManager.disableCull();
			GlStateManager.disableLighting();
			GlStateManager.enableBlend();
			GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
			GlStateManager.depthMask(false);
			int light = te.getWorld().getCombinedLight(te.getPos().up(2), 0);
			OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16);
			TextureAtlasSprite s = RenderChemicalProcessor.sprite(TilePrecipitationUnit.solutionOf(te.clientMaterial).getStill().toString());
			float top = TANK_FLOOR + (TANK_FULL - TANK_FLOOR) * level;
			// The window's wall first (behind the glass), then the others and the surface
			octagon(s, top, r, g, b, a);
			GlStateManager.depthMask(true);
			GlStateManager.disableBlend();
			GlStateManager.enableLighting();
			GlStateManager.enableCull();
		}
		GlStateManager.popMatrix();
	}

	/** Draws one moving part turned by angle degrees about the axis (ax, ay, az) through (px, py, pz). */
	static void spin(IBlockState state, IBakedModel part, int light, float px, float py, float pz, float ax, float ay, float az, float angle)
	{
		if(part == null)
			return;
		GlStateManager.pushMatrix();
		GlStateManager.translate(px, py, pz);
		GlStateManager.rotate(angle, ax, ay, az);
		GlStateManager.translate(-px, -py, -pz);
		ModelLists.drawTurning(part, state, light);
		GlStateManager.popMatrix();
	}

	/**
	 * The batch: the octagon's eight sides from the floor up to y, then its surface. Each side (1.24 blocks) takes the
	 * sprite's whole width and is tiled once per block up; the surface takes the sprite once over the octagon (under the lid).
	 */
	static void octagon(TextureAtlasSprite s, float y, float r, float g, float b, float a)
	{
		float cx = AGITATOR_X, cz = AGITATOR_Z;
		BufferBuilder buf = Tessellator.getInstance().getBuffer();
		buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		for(int k = 0; k < 8; k++)
		{
			float[] p = OCTAGON[k], q = OCTAGON[(k + 1) % 8];
			for(float ha = TANK_FLOOR; ha < y - 1e-4F; ha = Math.min(y, ha + 1))
			{
				float hb = Math.min(y, ha + 1);
				float u0 = s.getInterpolatedU(0), u1 = s.getInterpolatedU(16), v0 = s.getInterpolatedV(16), v1 = s.getInterpolatedV(16 - (hb - ha) * 16);
				buf.pos(cx + p[0], ha, cz + p[1]).tex(u0, v0).color(r, g, b, a).endVertex();
				buf.pos(cx + q[0], ha, cz + q[1]).tex(u1, v0).color(r, g, b, a).endVertex();
				buf.pos(cx + q[0], hb, cz + q[1]).tex(u1, v1).color(r, g, b, a).endVertex();
				buf.pos(cx + p[0], hb, cz + p[1]).tex(u0, v1).color(r, g, b, a).endVertex();
			}
		}
		// the surface as four quads from the centre (two corners each)
		float span = 2 * OCTAGON[0][0];
		for(int k = 0; k < 8; k += 2)
		{
			float[] p = OCTAGON[k], q = OCTAGON[k + 1], w = OCTAGON[(k + 2) % 8];
			float[][] quad = {{0, 0}, p, q, w};
			for(float[] c : quad)
				buf.pos(cx + c[0], y, cz + c[1]).tex(s.getInterpolatedU(8 + c[0] / span * 16), s.getInterpolatedV(8 + c[1] / span * 16)).color(r, g, b, a).endVertex();
		}
		Tessellator.getInstance().draw();
	}

	/** Drawn whenever the machine's render box is on screen, not only while the master's chunk section is: the moving
	 * parts live only here, and the 5x9x7 machine may cross section lines. */
	@Override
	public boolean isGlobalRenderer(TilePrecipitationUnit te)
	{
		return te.isMaster();
	}
}
