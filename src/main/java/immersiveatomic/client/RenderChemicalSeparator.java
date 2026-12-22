package immersiveatomic.client;

import org.lwjgl.opengl.GL11;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileChemicalSeparator;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.IModel;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.fluids.Fluid;

/**
 * The liquid inside the two settlers of the Chemical Separation Unit (drawn by the master only), filling each
 * settler's whole inside: a sheet just behind the front wall and the liquid's surface. It shows through the sight
 * glass, whose slit is see-through in the model, so it needs no window coordinates. Same layers as the interface
 * (see {@link SettlerLayers}): cloudy while it fills, clearing from the top and the bottom while it settles, two
 * layers while it drains.
 * Positions are the settlers' insides in the OBJ model (master's model space, before the blockstate turn).
 */
public class RenderChemicalSeparator extends TileEntitySpecialRenderer<TileChemicalSeparator>
{
	/**
	 * Inside of the settlers (separacao-definitivo, 16/12/2026): settler A at the front (west), B at the back (east), both
	 * along the template z. WINDOW_X is just behind each one's outer wall (its sight glasses), INNER_X its liner.
	 */
	static final float[] WINDOW_X = {-1.43F, 3.43F}, INNER_X = {-0.22F, 2.22F};   // clear of the liners (Blockbench Z -19, 19) so they don't fight
	static final float Y0 = 1.44F, Y1 = 3.06F;
	static final float[] INSIDE_Z = {-1.75F, 3.875F};
	/** A uranium batch fills a settler to this share of its height (the user, 16/12: nearly full). */
	static final float SETTLER_FULL = 0.9F;
	/** Mixers A and B: the agitator's axis (template x, z), the inside (x0, x1 for each; z and y for both). */
	static final float[] MIXER_AXIS_X = {-0.75F, 2.75F};
	static final float MIXER_AXIS_Z = -2.625F;
	static final float[][] MIXER_X = {{-1.43F, -0.22F}, {2.22F, 3.43F}};
	static final float[] MIXER_Z = {-3.25F, -2.10F};   // clear of the back liner (Blockbench X 41)
	static final float MIXER_Y0 = 1.44F, MIXER_Y1 = 3.5F, MIXER_FULL = 0.9F;
	/** Per tick: the mixer fills in 3 s; the solvent clouds the solution in 5 s. */
	static final float MIXER_FILL_STEP = 1 / 60F, MIXER_BLEND_STEP = 1 / 100F;
	static final String ANIM = "block/obj/chemical_separator_anim";
	static final String[] ROTORS = {"rotor_a", "rotor_b"};
	static final IBakedModel[][] rotors = new IBakedModel[2][2];   // [mirrored][mixer]

	/** Called from ModelBakeEvent. */
	static void bake()
	{
		for(IBakedModel[] r : rotors)
			java.util.Arrays.fill(r, null);
		try(Reader r = new InputStreamReader(Minecraft.getMinecraft().getResourceManager()
				.getResource(new ResourceLocation(ImmersiveAtomic.MODID, "models/" + ANIM + ".json")).getInputStream(), StandardCharsets.UTF_8))
		{
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : new JsonParser().parse(r).getAsJsonObject().getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			ImmutableMap<String, String> map = textures.build();
			IModel normal = RenderFilterPress.load(ANIM + ".obj", map), mirrored = RenderFilterPress.load(ANIM + "_mirrored.obj", map);
			for(int i = 0; i < 2; i++)
			{
				rotors[0][i] = RenderFilterPress.bakeGroup(normal, ROTORS[i]);
				rotors[1][i] = RenderFilterPress.bakeGroup(mirrored, ROTORS[i]);
			}
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the chemical separation unit's agitators", e);
		}
	}

	/** The control panel's two LEDs, as on the other line 1 machines: green while it works, red while it is stopped with power
	 * (redstone, waiting for input, an output full); both off without power. Its two gauges are backlit while powered. */
	static final GlowLayer GLOW = new GlowLayer("chemical_separator", new String[]{"led_red", "led_green", "gauge_1", "gauge_2"},
			com.google.common.collect.ImmutableMap.of("#separacao_atlas", "immersiveatomic:blocks/chemical_separator_led_emissive")).offsetPanelFaces();

	/** Layers drawn over the base one sit a little further in front, so they never fight with it. */
	static final float STEP = 0.0008F;

	@Override
	public void render(TileChemicalSeparator te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		boolean mirrored = te.isMirrored();
		boolean running = te.clientState == TileChemicalSeparator.STATE_RUNNING, powered = te.clientPowered || running;
		GLOW.render(te.getWorld().getBlockState(te.getPos()), te.getFacing(), mirrored, x, y, z, powered && !running, running, powered, powered);
		if(!ViewDistance.moving(x, y, z))
			return;
		// a uranium batch shows SETTLER_FULL of the height (a zirconium one, bigger, is capped at the lid in fill)
		float scale = (Y1 - Y0) * SETTLER_FULL * TileChemicalSeparator.SETTLER_CAPACITY;
		SettlerLayers a = SettlerLayers.of(0, te.clientSettlerA, scale / (TileChemicalSeparator.aAqueous(TileChemicalSeparator.MAT_URANIUM) + TileChemicalSeparator.A_SOLVENT));
		SettlerLayers b = SettlerLayers.of(1, te.clientSettlerB, scale / (TileChemicalSeparator.B_SOLVENT + TileChemicalSeparator.B_AQUEOUS));
		stepMixers(te, partialTicks);
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		// Same turn as the blockstate (y 0 / 90 / 180 / 270 for north / east / south / west)
		GlStateManager.translate(0.5, 0, 0.5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(te.getFacing()), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		int light = te.getWorld().getCombinedLight(te.getPos().up(5), 0);
		// The agitators (mirrored OBJ: template z flipped round the block's middle)
		IBlockState state = te.getWorld().getBlockState(te.getPos()).getActualState(te.getWorld(), te.getPos());
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableLighting();
		GlStateManager.enableCull();
		for(int i = 0; i < 2; i++)
		{
			IBakedModel m = rotors[mirrored ? 1 : 0][i];
			if(m == null)
				continue;
			float az = mirrored ? 1 - MIXER_AXIS_Z : MIXER_AXIS_Z, angle = te.mixerAngle[i] + te.mixerSpeed[i] * TileChemicalSeparator.MIXER_DEGREES_PER_TICK * partialTicks;
			GlStateManager.pushMatrix();
			GlStateManager.translate(MIXER_AXIS_X[i], 0, az);
			GlStateManager.rotate(mirrored ? -angle : angle, 0, 1, 0);
			GlStateManager.translate(-MIXER_AXIS_X[i], 0, -az);
			ModelLists.drawLit(state, m, light);
			GlStateManager.popMatrix();
		}
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		if(mirrored)
		{
			GlStateManager.translate(0, 0, 1);
			GlStateManager.scale(1, 1, -1);
		}
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16);
		if(a != null)
			fill(a, 0);
		if(b != null)
			fill(b, 1);
		for(int i = 0; i < 2; i++)
			if(te.mixerLevel[i] > 0.002F)
				mixer(i, te.mixerLevel[i], te.mixerBlend[i], (i == 0 ? te.clientSettlerA : te.clientSettlerB)[4]);
		GlStateManager.disableBlend();
		GlStateManager.enableLighting();
		GlStateManager.enableCull();
		GlStateManager.popMatrix();
	}

	/**
	 * Each mixer fills while it runs (the solution and the solvent coming in) and empties once its settler stops filling;
	 * the solvent clouds the solution while it is stirred. Linear steps per tick, at any frame rate.
	 */
	static void stepMixers(TileChemicalSeparator te, float partialTicks)
	{
		float now = te.getWorld().getTotalWorldTime() + partialTicks, dt = te.mixerShownAt <= 0 ? 0 : Math.max(0, Math.min(20, now - te.mixerShownAt));
		te.mixerShownAt = now;
		int[][] settlers = {te.clientSettlerA, te.clientSettlerB};
		for(int i = 0; i < 2; i++)
		{
			boolean mixing = (te.clientMoving & (i == 0 ? TileChemicalSeparator.MOVE_MIXER_A : TileChemicalSeparator.MOVE_MIXER_B)) != 0;
			boolean filling = settlers[i][0] == TileChemicalSeparator.PHASE_FILL;
			float target = mixing ? 1 : filling ? te.mixerLevel[i] : 0;
			te.mixerLevel[i] += Math.max(-MIXER_FILL_STEP * dt, Math.min(MIXER_FILL_STEP * dt, target - te.mixerLevel[i]));
			if(mixing)
				te.mixerBlend[i] = Math.min(1, te.mixerBlend[i] + MIXER_BLEND_STEP * dt);
			else if(te.mixerLevel[i] <= 0.002F)
				te.mixerBlend[i] = 0;
		}
	}

	/** The liquid in mixer i: its four sides just inside the walls and its surface; the solvent stirred in over it. */
	static void mixer(int i, float level, float blend, int material)
	{
		float top = MIXER_Y0 + (MIXER_Y1 - MIXER_Y0) * MIXER_FULL * level;
		Fluid water = i == 0 ? TileChemicalSeparator.crudeOf(material) : TileChemicalSeparator.strippingOf(material);
		int tint = i == 0 ? 0xffffff : 0xffb04a;   // the solvent: clear in A, amber (loaded) in B
		float[] xs = MIXER_X[i];
		box(water, xs, top, 0, 0xffffff, 0.85F);
		if(blend > 0.01F)   // a layer of its own just outside the solution: on the same planes the two fought in stripes
			box(TileChemicalSeparator.solventOf(material), xs, top, SOLVENT_OUT, tint, 0.56F * blend);
	}

	/** How far the stirred-in solvent is drawn outside the solution (still inside the walls and clear of the liners). */
	static final float SOLVENT_OUT = 0.012F;

	static void box(Fluid f, float[] x, float top, float out, int color, float alpha)
	{
		float[] xs = {x[0] - out, x[1] + out}, zs = {MIXER_Z[0] + STEP - out, MIXER_Z[1] - STEP + out};
		top += out;
		front(f, xs[0], zs, MIXER_Y0, top, color, alpha);
		front(f, xs[1], zs, MIXER_Y0, top, color, alpha);
		frontZ(f, zs[0], xs, MIXER_Y0, top, color, alpha);
		frontZ(f, zs[1], xs, MIXER_Y0, top, color, alpha);
		surface(f, top, xs[0], xs[1], zs, color, alpha);
	}

	/** Like front, on the plane z, from xs[0] to xs[1]. */
	static void frontZ(Fluid f, float z, float[] xs, float y0, float y1, int color, float alpha)
	{
		TextureAtlasSprite s = RenderChemicalProcessor.sprite(f.getStill().toString());
		float r = (color >> 16 & 255) / 255F, g = (color >> 8 & 255) / 255F, b = (color & 255) / 255F;
		BufferBuilder buf = Tessellator.getInstance().getBuffer();
		buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		for(float xa = xs[0]; xa < xs[1] - 1e-4F; xa = Math.min(xs[1], xa + 1))
		{
			float xb = Math.min(xs[1], xa + 1);
			float u0 = s.getInterpolatedU(0), u1 = s.getInterpolatedU((xb - xa) * 16);
			for(float ya = y0; ya < y1 - 1e-4F; )
			{
				float base = (float)Math.floor(ya + 1e-4F);
				float yb = Math.min(y1, base + 1);
				float va = s.getInterpolatedV(16 - (ya - base) * 16), vb = s.getInterpolatedV(16 - (yb - base) * 16);
				buf.pos(xa, ya, z).tex(u0, va).color(r, g, b, alpha).endVertex();
				buf.pos(xb, ya, z).tex(u1, va).color(r, g, b, alpha).endVertex();
				buf.pos(xb, yb, z).tex(u1, vb).color(r, g, b, alpha).endVertex();
				buf.pos(xa, yb, z).tex(u0, vb).color(r, g, b, alpha).endVertex();
				ya = yb;
			}
		}
		Tessellator.getInstance().draw();
	}

	/** The layers on the front sheet, and the surface of the top layer. */
	static void fill(SettlerLayers l, int settler)
	{
		float[] zs = INSIDE_Z;
		float wx = WINDOW_X[settler], step = settler == 0 ? -STEP : STEP;
		float x0 = Math.min(wx, INNER_X[settler]), x1 = Math.max(wx, INNER_X[settler]);
		float top = Math.min(Y1, Y0 + l.height), bottom = Math.min(top, Y0 + l.clearBottom);
		if(l.clearBottom > 0.001F)
			front(l.outBottom, wx, zs, Y0, bottom, 0xffffff, 1);
		if(l.mixed > 0.001F)
		{
			// Emulsion: the water phase with the solvent stirred through it
			front(l.inBottom, wx, zs, bottom, bottom + l.mixed, 0xffffff, 1);
			front(l.inTop, wx + step, zs, bottom, bottom + l.mixed, l.inTopTint & 0xffffff, 0.56F);
		}
		if(l.clearTop > 0.001F)
			front(l.outTop, wx, zs, top - l.clearTop, top, l.outTopTint & 0xffffff, 1);
		// Surface: what floats on top (the mixture while it is still cloudy)
		if(l.clearTop > 0.001F)
			surface(l.outTop, top, x0, x1, zs, l.outTopTint & 0xffffff, 1);
		else if(l.mixed > 0.001F)
			surface(l.inBottom, top, x0, x1, zs, 0xffffff, 1);
		else
			surface(l.outBottom, top, x0, x1, zs, 0xffffff, 1);
	}

	/**
	 * A vertical sheet on the plane x, from zs[0] to zs[1] and y0 to y1, the texture repeated once per block both ways
	 * (the settlers are wider than a block: one quad stretched over them would read neighbouring atlas sprites).
	 */
	static void front(Fluid f, float x, float[] zs, float y0, float y1, int color, float alpha)
	{
		TextureAtlasSprite s = RenderChemicalProcessor.sprite(f.getStill().toString());
		float r = (color >> 16 & 255) / 255F, g = (color >> 8 & 255) / 255F, b = (color & 255) / 255F;
		BufferBuilder buf = Tessellator.getInstance().getBuffer();
		buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		for(float za = zs[0]; za < zs[1] - 1e-4F; za = Math.min(zs[1], za + 1))
		{
			float zb = Math.min(zs[1], za + 1);
			float u0 = s.getInterpolatedU(0), u1 = s.getInterpolatedU((zb - za) * 16);
			for(float ya = y0; ya < y1 - 1e-4F; )
			{
				float base = (float)Math.floor(ya + 1e-4F);
				float yb = Math.min(y1, base + 1);
				float va = s.getInterpolatedV(16 - (ya - base) * 16), vb = s.getInterpolatedV(16 - (yb - base) * 16);
				buf.pos(x, ya, za).tex(u0, va).color(r, g, b, alpha).endVertex();
				buf.pos(x, ya, zb).tex(u1, va).color(r, g, b, alpha).endVertex();
				buf.pos(x, yb, zb).tex(u1, vb).color(r, g, b, alpha).endVertex();
				buf.pos(x, yb, za).tex(u0, vb).color(r, g, b, alpha).endVertex();
				ya = yb;
			}
		}
		Tessellator.getInstance().draw();
	}

	/** A horizontal sheet over the whole inside at height y, the texture repeated once per block. */
	static void surface(Fluid f, float y, float x0, float x1, float[] zs, int color, float alpha)
	{
		TextureAtlasSprite s = RenderChemicalProcessor.sprite(f.getStill().toString());
		float r = (color >> 16 & 255) / 255F, g = (color >> 8 & 255) / 255F, b = (color & 255) / 255F;
		BufferBuilder buf = Tessellator.getInstance().getBuffer();
		buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		for(float xa = x0; xa < x1 - 1e-4F; xa = Math.min(x1, xa + 1))
		{
			float xb = Math.min(x1, xa + 1);
			for(float za = zs[0]; za < zs[1] - 1e-4F; za = Math.min(zs[1], za + 1))
			{
				float zb = Math.min(zs[1], za + 1);
				float u0 = s.getInterpolatedU(0), u1 = s.getInterpolatedU((xb - xa) * 16), v0 = s.getInterpolatedV(0), v1 = s.getInterpolatedV((zb - za) * 16);
				buf.pos(xa, y, za).tex(u0, v0).color(r, g, b, alpha).endVertex();
				buf.pos(xa, y, zb).tex(u0, v1).color(r, g, b, alpha).endVertex();
				buf.pos(xb, y, zb).tex(u1, v1).color(r, g, b, alpha).endVertex();
				buf.pos(xb, y, za).tex(u1, v0).color(r, g, b, alpha).endVertex();
			}
		}
		Tessellator.getInstance().draw();
	}

	/** Drawn whenever the machine's render box is on screen, not only while the master's chunk section is. */
	@Override
	public boolean isGlobalRenderer(TileChemicalSeparator te)
	{
		return te.isMaster();
	}
}
