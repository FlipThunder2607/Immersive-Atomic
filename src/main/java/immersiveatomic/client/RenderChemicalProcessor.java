package immersiveatomic.client;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileChemicalProcessor;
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
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.fluids.Fluid;

/**
 * What moves and lights up in the Chemical Processing Unit (drawn by the master only): the agitator, turning while the
 * batch reacts; the liquid round it, seen through the reactor's window, rising as it fills, turning into the product as it
 * reacts and going down as it drains; the panel's LEDs and gauges. Positions are in the master's model space before the
 * blockstate turn: Blockbench (X, Y, Z) -> blocks ((Z + 2) / 2, (Y - 4) / 2, (2 - X) / 2).
 */
public class RenderChemicalProcessor extends TileEntitySpecialRenderer<TileChemicalProcessor>
{
	static final String ANIM = "block/obj/chemical_processor_anim";
	/** The reactor's axis, which is the agitator's too. */
	static final float AXIS_X = 0.55F, AXIS_Z = 1;
	/** The octagon of liquid: middle to side, half a side; its bottom, and its top with a whole batch. */
	static final float R = 1.28F, S = 0.53F, FLOOR = -0.575F, FULL = 2.3F;
	/** How solid the liquid looks through the window, so the agitator shows behind it. */
	static final float OPACITY = 0.72F;
	static IBakedModel rotor, rotorMirrored;

	/** Red: power without production; green: working; the gauges' faint backlight while it has power. */
	// one atlas since 17/12: its emissive copy keeps only the lenses' texels and the gauge glass (processamento_exportar_jogo.py)
	static final GlowLayer GLOW = new GlowLayer("chemical_processor", new String[]{"led_red", "led_green", "gauges"}, ImmutableMap.of(
			"#processamento_atlas", "immersiveatomic:blocks/chemical_processor_led_emissive")).offsetPanelFaces();

	/** Called from ModelBakeEvent. */
	static void bake()
	{
		rotor = rotorMirrored = null;
		try(Reader r = new InputStreamReader(Minecraft.getMinecraft().getResourceManager()
				.getResource(new ResourceLocation(ImmersiveAtomic.MODID, "models/" + ANIM + ".json")).getInputStream(), StandardCharsets.UTF_8))
		{
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : new JsonParser().parse(r).getAsJsonObject().getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			ImmutableMap<String, String> map = textures.build();
			IModel normal = RenderFilterPress.load(ANIM + ".obj", map), mirrored = RenderFilterPress.load(ANIM + "_mirrored.obj", map);
			rotor = RenderFilterPress.bakeGroup(normal, "rotor");
			rotorMirrored = RenderFilterPress.bakeGroup(mirrored, "rotor");
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the chemical processing unit's agitator", e);
		}
	}

	@Override
	public void render(TileChemicalProcessor te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		boolean mirrored = te.isMirrored(), running = te.clientRunning, powered = te.clientPowered || running;
		BlockPos pos = te.getPos();
		GLOW.render(te.getWorld().getBlockState(pos), te.getFacing(), mirrored, x, y, z, powered && !running, running, powered);
		if(!ViewDistance.moving(x, y, z))
			return;

		// Ease towards the synced level so it rises and falls smoothly
		float now = te.getWorld().getTotalWorldTime() + partialTicks;
		te.shownLevel = LevelEasing.step(te.shownLevel, Math.min(1, te.clientReactor / (float)TileChemicalProcessor.BATCH_WATER), te.shownAt, now);
		te.shownAt = now;
		float level = Math.min(1, te.shownLevel);

		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		// Same turn as the blockstate (y 0 / 90 / 180 / 270 for north / east / south / west)
		GlStateManager.translate(0.5, 0, 0.5);
		GlStateManager.rotate(-turnDegrees(te.getFacing()), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableLighting();
		GlStateManager.enableCull();
		GlStateManager.shadeModel(Minecraft.isAmbientOcclusionEnabled() ? GL11.GL_SMOOTH : GL11.GL_FLAT);
		int light = te.getWorld().getCombinedLight(pos, 0);
		IBakedModel m = mirrored ? rotorMirrored : rotor;
		if(m != null)
		{
			IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
			float az = mirrored ? 1 - AXIS_Z : AXIS_Z, angle = te.rotorAngle + te.rotorSpeed * TileChemicalProcessor.ROTOR_DEGREES_PER_TICK * partialTicks;
			GlStateManager.pushMatrix();
			GlStateManager.translate(AXIS_X, 0, az);
			GlStateManager.rotate(mirrored ? -angle : angle, 0, 1, 0);
			GlStateManager.translate(-AXIS_X, 0, -az);
			ModelLists.drawLit(state, m, light);
			GlStateManager.popMatrix();
		}
		if(level > 0.002F)
		{
			if(mirrored)
			{
				// Left and right swapped (template z), like the mirrored OBJ
				GlStateManager.translate(0, 0, 1);
				GlStateManager.scale(1, 1, -1);
			}
			GlStateManager.disableCull();
			GlStateManager.enableBlend();
			GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
			OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16);
			GlStateManager.color(1, 1, 1, 1);
			float mix = te.clientMix / (float)TileChemicalProcessor.MIX_STEPS, top = FLOOR + (FULL - FLOOR) * level;
			Fluid before = TileChemicalProcessor.liquidOf(te.clientMaterial), after = TileChemicalProcessor.outputOf(te.clientMaterial);
			BufferBuilder b = Tessellator.getInstance().getBuffer();
			b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
			// The surface first, then the side behind the window; on each, the product over the batch's liquid
			if(mix < 1)
				surface(b, sprite(before.getStill().toString()), top, 1);
			if(mix > 0)
				surface(b, sprite(after.getStill().toString()), top, mix);
			if(mix < 1)
				front(b, sprite(before.getStill().toString()), top, 1 - (1 - OPACITY) / (1 - OPACITY * mix));
			if(mix > 0)
				front(b, sprite(after.getStill().toString()), top, OPACITY * mix);
			Tessellator.getInstance().draw();
			GlStateManager.disableBlend();
			GlStateManager.enableCull();
		}
		GlStateManager.shadeModel(GL11.GL_FLAT);
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	static float turnDegrees(EnumFacing facing)
	{
		switch(facing)
		{
			case EAST: return 90;
			case SOUTH: return 180;
			case WEST: return 270;
			default: return 0;
		}
	}

	static TextureAtlasSprite sprite(String name)
	{
		return Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(name);
	}

	/** The octagon seen from above, quarter by quarter (two quads each, inside one sprite). */
	static void surface(BufferBuilder b, TextureAtlasSprite t, float y, float alpha)
	{
		for(int i = -1; i <= 1; i += 2)
			for(int k = -1; k <= 1; k += 2)
			{
				corners(b, t, y, alpha, i, k, 0, 0, R, 0, R, S, 0, S);
				corners(b, t, y, alpha, i, k, 0, S, R, S, S, R, 0, R);
			}
	}

	static void corners(BufferBuilder b, TextureAtlasSprite t, float y, float alpha, int sx, int sz, float... p)
	{
		for(int i = 0; i < 8; i += 2)
			b.pos(AXIS_X + sx * p[i], y, AXIS_Z + sz * p[i + 1]).tex(t.getInterpolatedU(p[i] * 16 / R), t.getInterpolatedV(p[i + 1] * 16 / R)).color(1F, 1F, 1F, alpha).endVertex();
	}

	/** The side behind the window, floor to surface, the sprite repeated once per block of height. */
	static void front(BufferBuilder b, TextureAtlasSprite t, float top, float alpha)
	{
		float x = AXIS_X - R, u0 = t.getMinU(), u1 = t.getMaxU(), c = .85F;
		for(float y = FLOOR; y < top; y++)
		{
			float y1 = Math.min(top, y + 1), v0 = t.getMaxV(), v1 = t.getInterpolatedV(16 - (y1 - y) * 16);
			b.pos(x, y1, AXIS_Z - S).tex(u0, v1).color(c, c, c, alpha).endVertex();
			b.pos(x, y, AXIS_Z - S).tex(u0, v0).color(c, c, c, alpha).endVertex();
			b.pos(x, y, AXIS_Z + S).tex(u1, v0).color(c, c, c, alpha).endVertex();
			b.pos(x, y1, AXIS_Z + S).tex(u1, v1).color(c, c, c, alpha).endVertex();
		}
	}
}
