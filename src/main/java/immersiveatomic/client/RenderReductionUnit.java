package immersiveatomic.client;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileReductionUnit;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

import static immersiveatomic.common.block.TileReductionUnit.*;

/**
 * The Reduction Unit (23/12/2026), drawn by the master only.
 *   The drums and their hoist: the Blockbench clip (reduction_unit_clip.json, {@link PressClip}) at the tile's own ticks.
 *   The hopper's heap: as high as the hopper is full. The reactor's window: dark, lit from below as the bed rises, with the powder moving.
 *   The desk's lamps: red stopped, yellow lifting the powder, yellow and green ready with nothing to do, green working;
 *   the gauges while it has power; the coil and the preheater's bands glow while it works.
 */
public class RenderReductionUnit extends TileEntitySpecialRenderer<TileReductionUnit>
{
	static final String ANIM = "block/obj/reduction_unit_anim", DRUM = "drum_cycle", MOUTH = "drum_mouth", LEAVING = "drum_leaving", HEAP = "ore_heap";
	static final GlowLayer GLOW = new GlowLayer("reduction_unit", new String[]{"led_red", "led_yellow", "led_green", "gauges"}, ImmutableMap.of(
			"#enrichment_unit_red_led", "immersiveatomic:blocks/red_led_emissive", "#enrichment_unit_yellow_led", "immersiveatomic:blocks/yellow_led_emissive",
			"#metal_multiblock_refinery", "immersiveatomic:blocks/enrichment_led_green_emissive", "#metal_multiblock_mixer", "immersiveatomic:blocks/mixer_gauge_glass_emissive")).offsetPanelFaces();
	static final GlowLayer COPPER = new GlowLayer("reduction_unit", new String[]{"coil", "heater"}, ImmutableMap.of("#reduction_unit_additions_2", "immersiveatomic:blocks/conversion_coil_heat"));
	static final float COPPER_GLOW = 0.17F, HEATER_TICKS = 100;

	/** The window's frames, one under the other, turned by the world's clock: OptiFine does not animate atlas sprites that only a renderer like this one uses. */
	private static final ResourceLocation BED = new ResourceLocation(ImmersiveAtomic.MODID, "textures/models/reduction_unit_bed.png");
	private static final int BED_FRAMES = 24, BED_FRAME_TICKS = 2;

	static PressClip clip;
	static final Map<String, IBakedModel> PARTS = new HashMap<>();
	private static final FloatBuffer MATRIX = GLAllocation.createDirectFloatBuffer(16);

	/** The model's own numbers, in blocks from the master: the window's pane; the full heap's middle and foot, how far it sinks, its width, and the hopper's: 20/16 down to 58/16, then a funnel to 8/16 at 44/16. */
	private static final float WINDOW_X = -1.25F, WINDOW_Z = 0.25F, WINDOW_W = 0.5F, WINDOW_Y = 5.8125F, WINDOW_H = 0.75F;
	private static final float HEAP_X = 0.5F, HEAP_Y = 2, HEAP_Z = -3.0625F, HEAP_SINK = 1.21875F, HEAP_W = 1.125F;

	static void bake()
	{
		GLOW.bake();
		COPPER.bake();
		PARTS.clear();
		clip = null;
		try
		{
			JsonObject side = RenderPelletPress.json("models/" + ANIM + ".json");
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : side.getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			net.minecraftforge.client.model.IModel model = RenderFilterPress.load(ANIM + ".obj", textures.build());
			PressClip played = new PressClip(RenderPelletPress.json("models/block/obj/reduction_unit_clip.json"));
			for(PressClip.Part p : played.parts)
				PARTS.put(p.key, RenderFilterPress.bakeGroup(model, p.key));
			PARTS.put(HEAP, RenderFilterPress.bakeGroup(model, HEAP));
			clip = played;
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the reduction unit's moving parts", e);
			PARTS.clear();
		}
	}

	/** The clip's second a part shows, below 0 when it is not there. */
	static float time(TileReductionUnit te, String part, float partialTicks)
	{
		float step = te.clientMoving ? partialTicks : 0;
		float hoist = te.clientHoist > 0 ? Math.min(te.clientHoist + step, HOIST_END) : 0;
		if(part.equals(DRUM) || part.equals(MOUTH))
			return hoist > 0 ? Math.max(hoist, 12 + ARRIVAL_TICKS) / 20 : te.clientArrival > 0 ? (12 + Math.min(te.clientArrival + step, ARRIVAL_TICKS)) / 20 : -1;
		if(part.equals(LEAVING))
		{
			if(!te.clientEmpties)
				return te.leaving > 0 ? (LEAVING_TICKS - te.leaving + partialTicks) / 20 : -1;
			// the ones already there make room for the one coming down
			float out = hoist - (HOIST_RELEASE - 10);
			return out < 0 ? 0 : out < LEAVING_TICKS ? out / 20 : -1;
		}
		return hoist > 0 ? hoist / 20 : HOIST_END / 20F;
	}

	@Override
	public void render(TileReductionUnit te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
		boolean working = te.clientState == STATE_RUNNING, lifting = te.clientState == STATE_LIFTING;
		boolean ready = te.clientBed >= 1 && (te.clientState == STATE_NO_INPUT || te.clientState == STATE_OUTPUT_FULL);
		float now = te.getWorld().getTotalWorldTime() + partialTicks, step = te.heatAt == 0 ? 1 : (now - te.heatAt) / HEATER_TICKS;   // just loaded: no warm-up
		te.heat = MathHelper.clamp(te.heat + (working ? step : -step), 0, 1);
		te.heatAt = now;
		if(te.heat > 0)
			COPPER.renderFaded(COPPER_GLOW * te.heat, state, te.getFacing(), te.isMirrored(), x, y, z, true, true);
		if(te.clientPowered || working)
			GLOW.render(state, te.getFacing(), te.isMirrored(), x, y, z, !working && !lifting && !ready, lifting || ready, working || ready, true);
		if(!ViewDistance.lights(x, y, z))
			return;
		float bed = te.bedLast + (te.bedShown - te.bedLast) * partialTicks;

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
		}
		RenderHelper.disableStandardItemLighting();
		GlStateManager.shadeModel(Minecraft.isAmbientOcclusionEnabled() ? GL11.GL_SMOOTH : GL11.GL_FLAT);
		GlStateManager.disableLighting();
		window(bed, (int)(te.getWorld().getTotalWorldTime() / BED_FRAME_TICKS % BED_FRAMES));         // from afar too: its paint alone looks lit
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16 & 0xFFFF);
		GlStateManager.enableCull();
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.FRONT);
		if(clip != null && ViewDistance.moving(x, y, z))
		{
			bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
			for(PressClip.Part part : clip.parts)
			{
				float t = time(te, part.key, partialTicks);
				if(t < 0 || !part.shown(t))
					continue;
				GlStateManager.pushMatrix();
				MATRIX.clear();
				MATRIX.put(part.gl(t));
				MATRIX.flip();
				GlStateManager.multMatrix(MATRIX);
				ModelLists.drawTurning(PARTS.get(part.key), state, light);
				GlStateManager.popMatrix();
			}
			float full = te.heapLast + (te.heapShown - te.heapLast) * partialTicks;
			if(full > 0)
			{
				// down the hopper as it empties, and narrower with it
				float sunk = HEAP_SINK * (1 - full), wide = (1.25F - Math.max(0, sunk - .375F) * 6 / 7) / HEAP_W;
				GlStateManager.pushMatrix();
				GlStateManager.translate(HEAP_X, HEAP_Y - sunk, HEAP_Z);
				GlStateManager.scale(wide, wide, wide);
				GlStateManager.translate(-HEAP_X, -HEAP_Y, -HEAP_Z);
				ModelLists.draw(state, PARTS.get(HEAP));
				GlStateManager.popMatrix();
			}
		}
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.BACK);
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	/** The powder moving behind the glass, full bright, up to the bed's level; the part it has not reached is dark. */
	private void window(float bed, int frame)
	{
		float x = WINDOW_X - 1 / 256F, low = WINDOW_Y + WINDOW_H * bed, top = WINDOW_Y + WINDOW_H;
		GlStateManager.disableCull();
		BufferBuilder b = Tessellator.getInstance().getBuffer();
		if(bed > 0)
		{
			double u0 = 0, u1 = 0.5, v0 = (frame + 0.75 * (1 - bed)) / BED_FRAMES, v1 = (frame + 0.75) / BED_FRAMES;   // the pane is a frame's first 8 x 12 px
			bindTexture(BED);
			GlStateManager.color(1, 1, 1, 1);
			OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
			b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
			b.pos(x, WINDOW_Y, WINDOW_Z).tex(u0, v1).endVertex();
			b.pos(x, WINDOW_Y, WINDOW_Z + WINDOW_W).tex(u1, v1).endVertex();
			b.pos(x, low, WINDOW_Z + WINDOW_W).tex(u1, v0).endVertex();
			b.pos(x, low, WINDOW_Z).tex(u0, v0).endVertex();
			Tessellator.getInstance().draw();
		}
		if(bed < 1)
		{
			GlStateManager.disableTexture2D();
			GlStateManager.enableBlend();
			GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
			b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
			b.pos(x, low, WINDOW_Z).color(18, 15, 13, 225).endVertex();
			b.pos(x, low, WINDOW_Z + WINDOW_W).color(18, 15, 13, 225).endVertex();
			b.pos(x, top, WINDOW_Z + WINDOW_W).color(18, 15, 13, 225).endVertex();
			b.pos(x, top, WINDOW_Z).color(18, 15, 13, 225).endVertex();
			Tessellator.getInstance().draw();
			GlStateManager.disableBlend();
			GlStateManager.enableTexture2D();
		}
	}

	/** Its parts may be in sight while the master's chunk section is not. */
	@Override
	public boolean isGlobalRenderer(TileReductionUnit te)
	{
		return te.isMaster();
	}
}
