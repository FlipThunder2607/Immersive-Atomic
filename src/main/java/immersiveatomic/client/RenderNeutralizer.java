package immersiveatomic.client;

import java.util.HashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileNeutralizer;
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
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.fluids.Fluid;

import static immersiveatomic.common.block.TileNeutralizer.*;

/**
 * The Neutralizer (24/12/2026), drawn by the master only: the Blockbench clip "running", played at the tile's own clock.
 *   The two paddle shafts, against each other, the spiral on its slope and the hopper's pocket wheel, spinning up and down.
 *   The lime on the wheel and falling, and the solids that go up the spiral and drop in the bin, while it works; the effluents give no solids.
 *   The hopper's lime and the bin's heap, while there is any, the solids in their own colour.
 *   The residue in the vat, the trough (open to it: the same level, further up the slope as it rises) and the overflow box.
 *   The panel's lamps: red stopped, green working; the gauges while it has power.
 * The parts come from models/block/obj/neutralizer_anim (neutralizador_exportar_jogo.py). Positions are in the master's model space
 * (reference orientation, before the blockstate turn): x = (Z + 8) / 16, y = (Y - 16) / 16, z = (24 - X) / 16 from the Blockbench model's units.
 */
public class RenderNeutralizer extends TileEntitySpecialRenderer<TileNeutralizer>
{
	static final String ANIM = "block/obj/neutralizer_anim";
	/** The names of the parts turned by the machine, each with its axis: a point (x, y, z), a direction, and its turns in the clip's 56 seconds. */
	static final String[] TURNING = {"paddles_front", "paddles_rear", "spiral", "lime_wheel"};
	static final float[][] AXES = {{-.21875F, 1.25F, 0, 0, 0, -1, 13}, {1.21875F, 1.25F, 0, 0, 0, -1, -13}, {.5F, 1.25F, .75F, 0, .515038F, .857167F, -7}, {.5F, 2.5F, -.5F, 1, 0, 0, -8}};
	static final String[] MATERIAL = {"pocket_lime", "lime_drop", "carried", "falling", "lime_pile", "heap"};
	private static final int POCKET = 0, DROP = 1, CARRIED = 2, FALLING = 3, PILE = 4, HEAP = 5;
	/** One pocket of the wheel, one turn of the spiral, a lump's fall into the bin, in seconds of the clip. */
	private static final float POCKET_SECONDS = .875F, TURN_SECONDS = 8, FALL_SECONDS = .9F;
	/** The full heap's top over the bin's floor: it sinks through the floor as the bin empties. */
	private static final float HEAP_HEIGHT = (32 - 17.2F) / 16;
	/** The solids' own grey times this: fluorite, gypsum, calcium chloride. */
	private static final float[] FLUORITE = {.50F, .69F, 1}, GYPSUM = {1, 1, 1}, CALCIUM_CHLORIDE = {.80F, .94F, 1};

	static final GlowLayer GLOW = new GlowLayer("neutralizer", new String[]{"led_red", "led_green", "gauges"}, RenderFilterPress.GLOW.emissive).offsetPanelFaces();
	static final Map<String, IBakedModel> PARTS = new HashMap<>();

	static void bake()
	{
		GLOW.bake();
		PARTS.clear();
		try
		{
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : RenderPelletPress.json("models/" + ANIM + ".json").getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			IModel model = RenderFilterPress.load(ANIM + ".obj", textures.build());
			for(String[] names : new String[][]{TURNING, MATERIAL})
				for(String name : names)
					PARTS.put(name, RenderFilterPress.bakeGroup(model, name));
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the neutralizer's moving parts", e);
			PARTS.clear();
		}
	}

	@Override
	public void render(TileNeutralizer te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
		boolean mirrored = te.isMirrored(), working = te.clientState == STATE_RUNNING;
		if(te.clientPowered || working)
			GLOW.render(state, te.getFacing(), mirrored, x, y, z, !working, working, true);
		if(!ViewDistance.moving(x, y, z))
			return;
		float now = te.getWorld().getTotalWorldTime() + partialTicks;
		te.shownVat = LevelEasing.step(te.shownVat, te.clientVat, te.shownAt, now);
		te.shownAt = now;
		float clock = te.clock + te.speed * partialTicks / 20;

		int light = te.getWorld().getCombinedLight(pos.up(2), 0);
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		GlStateManager.translate(0.5, 0, 0.5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(te.getFacing()), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		if(mirrored)
		{
			// the mirrored OBJs swap z for 1 - z
			GlStateManager.translate(0, 0, 1);
			GlStateManager.scale(1, 1, -1);
		}
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.shadeModel(Minecraft.isAmbientOcclusionEnabled() ? GL11.GL_SMOOTH : GL11.GL_FLAT);
		GlStateManager.disableLighting();
		GlStateManager.enableCull();
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.FRONT);
		for(int i = 0; i < TURNING.length; i++)
		{
			float[] a = AXES[i];
			RenderPrecipitationUnit.spin(state, PARTS.get(TURNING[i]), light, a[0], a[1], a[2], a[3], a[4], a[5], clock * a[6] * 360 / CLOCK_SECONDS);
		}
		if(te.clientLime)
			ModelLists.drawShaded(state, PARTS.get(MATERIAL[PILE]), light, null);
		if(te.speed > .5F)
		{
			float u = clock % POCKET_SECONDS / POCKET_SECONDS;
			RenderPrecipitationUnit.spin(state, PARTS.get(MATERIAL[POCKET]), light, .5F, 2.5F, -.5F, 1, 0, 0, -45 * u);
			GlStateManager.pushMatrix();
			GlStateManager.translate(0, (-2.057F - 14 * u * u) / 16, 2.057F / 16);
			RenderPrecipitationUnit.spin(state, PARTS.get(MATERIAL[DROP]), light, .5F, (54.546F - 16) / 16, (24 - 35.511F) / 16, 1, 0, 0, -45);
			GlStateManager.popMatrix();
			if(!solid(te.clientResidue).isEmpty())
			{
				float t = clock % TURN_SECONDS;
				float[] tint = tint(te.clientResidue);
				shifted(state, CARRIED, light, tint, .901317F * t, 1.500043F * t);
				if(t < FALL_SECONDS)
					shifted(state, FALLING, light, tint, -34.8F * t * t / (FALL_SECONDS * FALL_SECONDS), 5.7F * Math.min(1, t * 4));
			}
		}
		if(te.clientHeap > 0)
		{
			GlStateManager.pushMatrix();
			GlStateManager.translate(0, (te.clientHeap - 1) * HEAP_HEIGHT, 0);
			ModelLists.drawShaded(state, PARTS.get(MATERIAL[HEAP]), light, tint(te.clientSolid));
			GlStateManager.popMatrix();
		}
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.BACK);
		Fluid fluid = residue(te.clientResidue);
		if(fluid != null && te.shownVat > .005F)
			liquid(fluid, te.shownVat, light);
		GlStateManager.enableLighting();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	private static float[] tint(int kind)
	{
		return kind == SULFURIC_ACID ? GYPSUM : kind == CHLORINE ? CALCIUM_CHLORIDE : FLUORITE;
	}

	/** A solid moved up and along the machine by so many of the model's units. */
	private static void shifted(IBlockState state, int part, int light, float[] tint, float up, float along)
	{
		GlStateManager.pushMatrix();
		GlStateManager.translate(0, up / 16, along / 16);
		ModelLists.drawShaded(state, PARTS.get(MATERIAL[part]), light, tint);
		GlStateManager.popMatrix();
	}

	/** The liquid's surface, in the model's units: the vat from its floor to 15 up (its sides slope in below 31.24), the trough along its sloping floor, the overflow box. */
	private static final float VAT_FLOOR = 25.5F, VAT_TOP = 41, VAT_SLOPE = 31.24F, OVERFLOW = 42;

	private static void liquid(Fluid fluid, float level, int light)
	{
		float y = VAT_FLOOR + (VAT_TOP - VAT_FLOOR) * Math.min(1, level), half = Math.min(21, 15.5F + (y - VAT_FLOOR) * 5.5F / (VAT_SLOPE - VAT_FLOOR));
		TextureAtlasSprite s = RenderChemicalProcessor.sprite(fluid.getStill().toString());
		int c = fluid.getColor();
		GlStateManager.disableCull();
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16 & 0xFFFF);
		BufferBuilder b = Tessellator.getInstance().getBuffer();
		b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		surface(b, s, c, 2, 48, -half, half, y);
		float end = 1.02F - (y - 27.43F) * 1.6643F - 1;   // where the trough's floor comes out of it, a unit into the plate
		if(end < 2)
			surface(b, s, c, end, 2, -Math.min(13, half), Math.min(13, half), y);
		if(level > .97F)
			surface(b, s, c, 3, 11, -31, -23, OVERFLOW);
		Tessellator.getInstance().draw();
		GlStateManager.enableCull();
	}

	/** A level rectangle, from the model's X x0 to x1 and Z z0 to z1, the sprite once a block. */
	private static void surface(BufferBuilder b, TextureAtlasSprite s, int c, float x0, float x1, float z0, float z1, float y)
	{
		int r = c >> 16 & 255, g = c >> 8 & 255, bl = c & 255;
		float h = (y - 16) / 16;
		for(float x = x0; x < x1; x += 16)
			for(float z = z0; z < z1; z += 16)
			{
				float w = Math.min(16, x1 - x), d = Math.min(16, z1 - z);
				float u0 = s.getInterpolatedU(0), u1 = s.getInterpolatedU(w), v0 = s.getInterpolatedV(0), v1 = s.getInterpolatedV(d);
				b.pos((z + 8) / 16, h, (24 - x) / 16).tex(u0, v0).color(r, g, bl, 255).endVertex();
				b.pos((z + d + 8) / 16, h, (24 - x) / 16).tex(u0, v1).color(r, g, bl, 255).endVertex();
				b.pos((z + d + 8) / 16, h, (24 - x - w) / 16).tex(u1, v1).color(r, g, bl, 255).endVertex();
				b.pos((z + 8) / 16, h, (24 - x - w) / 16).tex(u1, v0).color(r, g, bl, 255).endVertex();
			}
	}

	/** Its parts may be in sight while the master's chunk section is not. */
	@Override
	public boolean isGlobalRenderer(TileNeutralizer te)
	{
		return te.isMaster();
	}
}
