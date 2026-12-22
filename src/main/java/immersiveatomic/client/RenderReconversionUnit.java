package immersiveatomic.client;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.DrumCycle;
import immersiveatomic.common.block.TileReconversionUnit;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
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
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

/**
 * The Reconversion Unit's cabin at work (06/12/2026): the feeder's and the arm's pieces while their modules are in, the drum being opened,
 * filled, labelled and closed ({@link ReconversionPose}), the scale's nixie tubes, and the powder behind the silo's glass. The pieces are
 * the groups of models/block/obj/reconversion_unit_anim (ferramentas/reconversao_exportar_jogo.py), one display list each.
 */
public class RenderReconversionUnit extends TileEntitySpecialRenderer<TileReconversionUnit>
{
	static final String ANIM = "block/obj/reconversion_unit_anim";
	/** The block light the hot coils give the copper round the reactors. */
	static final int COPPER_LIGHT = 9;
	static final String SCREEN = ImmersiveAtomic.MODID + ":blocks/reconversion_25_visor_vidro";
	static final ResourceLocation NIXIE = new ResourceLocation(ImmersiveAtomic.MODID, "textures/models/reconversion_nixie.png");
	/** Pieces that come with the arm's module, the feeder's, and those of the drum inside; "nozzle" is the machine's own. */
	static final String[] ARM = {"arm", "link_1", "link_2", "wrist", "cable_0", "cable_1", "cable_2", "cable_3", "piston", "rod", "pinion"},
			FEEDER = {"leaf_a", "leaf_b", "lift", "carriage", "finger_a", "finger_b", "chain_low", "chain_up", "chain_end"},
			DRUM = {"drum", "clamp_0", "clamp_1", "clamp_2", "clamp_3", "lid"};
	private static final String POWDER_TEXTURE = ImmersiveAtomic.MODID + ":blocks/reconversion_powder_";
	private static final String[] LED_PANELS = {"hidrolise", "reducao", "silo", "cabine"};
	private static final String[] LED_SIGNALS = {"verde", "ambar", "vermelho"};
	private static final GlowLayer PANEL_LEDS = new GlowLayer("reconversion_unit", ledParts(),
			ImmutableMap.of("#reconversion_led_green", ImmersiveAtomic.MODID + ":blocks/reconversion_led_green",
					"#reconversion_led_amber", ImmersiveAtomic.MODID + ":blocks/reconversion_led_amber",
					"#reconversion_led_red", ImmersiveAtomic.MODID + ":blocks/reconversion_led_red",
					"#reconversion_gauge_lit", ImmersiveAtomic.MODID + ":blocks/reconversion_gauge_lit"));

	private static String[] ledParts()
	{
		String[] parts = new String[LED_PANELS.length * LED_SIGNALS.length + 1];
		parts[parts.length - 1] = "gauges";
		for(int i = 0; i < parts.length - 1; i++)
			parts[i] = "led_" + LED_PANELS[i / 3] + "_" + LED_SIGNALS[i % 3];
		return parts;
	}

	/**
	 * Three lamps a panel, following the batch along the machine: green while that stage works (the hydrolysis in the batch's first half,
	 * the reduction in the second, the silo while it has powder, the cabin while it moves), amber while it waits, red when it is stopped.
	 * The silo's amber blinks when it is full. Without power everything is dark.
	 */
	private static boolean[] ledStates(TileReconversionUnit te)
	{
		int reactor = te.shownReactorSignal, steps = te.shownReactorSteps;
		boolean full = te.shownSilo > TileReconversionUnit.SILO_CAPACITY - 1, blink = te.getWorld().getTotalWorldTime() % 20 < 12;
		int[] signals = {reactor == 1 && steps > 3 ? 2 : reactor, reactor == 1 && steps <= 3 ? 2 : reactor,
				reactor == 3 && te.shownCabinSignal == 3 ? 3 : full ? blink ? 2 : 0 : te.shownSilo > 0 ? 1 : 2, te.shownCabinSignal};
		boolean[] lit = new boolean[LED_PANELS.length * LED_SIGNALS.length + 1];
		lit[lit.length - 1] = te.shownPower;          // the gauges' dials, the belt's sensor, the instruments' amber key
		for(int panel = 0; panel < signals.length; panel++)
		{
			int signal = te.shownPower ? signals[panel] : 0;
			if(signal > 0)
				lit[panel * 3 + signal - 1] = true;
		}
		return lit;
	}

	/** The dust the filling leaves on the tray, which the arm vacuums: x, z. */
	static final double[][] DUST = {{-5.06, .72}, {-5.08, .58}, {-5.11, .45}, {-5.14, .66}, {-5.17, .52}, {-5.22, .74}, {-5.25, .6}, {-5.28, .42}, {-5.32, .68}, {-5.37, .5}};
	/** The silo's window: the powder behind it, empty and full (model height). */
	static final double SILO_LOW = 3.33, SILO_HIGH = 5.86;
	/** The drum's band (ferramentas/tambor_cabine.py), a tenth of a pixel over its steel: the corners round it, its height. */
	static final double[][] BAND = new double[8][];
	static final double BAND_LOW = 4.1 * ReconversionPose.PX, BAND_HIGH = 9.4 * ReconversionPose.PX;

	static final Map<String, IBakedModel> PARTS = new HashMap<>(), PARTS_MIRRORED = new HashMap<>();
	static final double[][] SPACE = {ReconversionPose.toBlock(false), ReconversionPose.toBlock(true)};
	/** From each piece as the OBJ holds it back to its own origin: normal, mirrored. */
	static final Map<String, double[][]> HOME = new HashMap<>();
	/** Each machine's cabin as last drawn: while nothing moves in it, nothing is worked out again. */
	static final Map<TileReconversionUnit, Cabin> CABINS = new WeakHashMap<>();
	static final FloatBuffer MATRIX = GLAllocation.createDirectFloatBuffer(16);

	static
	{
		double h = 4.767 * ReconversionPose.PX, k = 2.625 * ReconversionPose.PX;
		double[][] corners = {{-k, -h}, {k, -h}, {h, -k}, {h, k}, {k, h}, {-k, h}, {-h, k}, {-h, -k}};
		System.arraycopy(corners, 0, BAND, 0, 8);
		for(Map.Entry<String, double[]> e : new ReconversionPose().set(ReconversionPose.REST, .25).at.entrySet())
			HOME.put(e.getKey(), new double[][]{ReconversionPose.inverse(ReconversionPose.mul(SPACE[0], e.getValue())), ReconversionPose.inverse(ReconversionPose.mul(SPACE[1], e.getValue()))});
	}

	/** A cabin's pose and, for the moment it holds, the matrix of each piece drawn. */
	static final class Cabin
	{
		final ReconversionPose pose = new ReconversionPose();
		final Map<String, double[]> placed = new HashMap<>();
		float second = -1, level;
		int side;

		void set(float second, float level, int side)
		{
			if(second == this.second && level == this.level && side == this.side)
				return;
			this.second = second;
			this.level = level;
			this.side = side;
			pose.set(second, level);
			placed.clear();
		}

		double[] place(String piece)
		{
			double[] m = placed.get(piece);
			if(m == null)
				placed.put(piece, m = ReconversionPose.mul(SPACE[side], ReconversionPose.mul(pose.at.get(piece), HOME.get(piece)[side])));
			return m;
		}
	}

	/** Called from ModelBakeEvent. */
	static void bake()
	{
		PANEL_LEDS.bake();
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
				if(p.getKey().startsWith("led_"))
					continue;
				PARTS.put(p.getKey(), RenderFilterPress.bakeGroup(normal, p.getKey()));
				PARTS_MIRRORED.put(p.getKey(), RenderFilterPress.bakeGroup(mirrored, p.getKey()));
			}
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the reconversion unit's cabin", e);
			PARTS.clear();
			PARTS_MIRRORED.clear();
		}
	}

	@Override
	public void render(TileReconversionUnit te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster() || PARTS.isEmpty())
			return;
		if(!ViewDistance.moving(x, y, z))
		{
			PANEL_LEDS.render(te.getWorld().getBlockState(te.getPos()), te.getFacing(), te.isMirrored(), x, y, z, ledStates(te));
			return;
		}
		boolean lights = ViewDistance.lights(x, y, z);
		int side = te.isMirrored() ? 1 : 0;
		Map<String, IBakedModel> parts = side == 1 ? PARTS_MIRRORED : PARTS;
		DrumCycle cabin = te.cabin;
		float s = cabin.inside ? DrumCycle.second(te.lastTick + (cabin.tick - te.lastTick) * partialTicks, TileReconversionUnit.cabinTicks()) : 0;
		float level = cabin.inside ? cabin.level(s) : 0;
		Cabin shown = CABINS.computeIfAbsent(te, k -> new Cabin());
		shown.set(s, level, side);
		ReconversionPose pose = shown.pose;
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
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16 & 0xFFFF);

		boolean drum = cabin.inside && s < 39;
		if(te.heat > 0 && lights)
		{
			// the hot coils come in over the cold ones; the copper between them only catches some of their light
			GlStateManager.enableBlend();
			GlStateManager.blendFunc(GL11.GL_CONSTANT_ALPHA, GL11.GL_ONE_MINUS_CONSTANT_ALPHA);
			GL14.glBlendColor(0, 0, 0, te.heat);
			OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(light & 0xFFFF, COPPER_LIGHT << 4), light >> 16 & 0xFFFF);
			ModelLists.draw(state, parts.get("coil_thick"));
			OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
			ModelLists.draw(state, parts.get("coil_thin"));
			GL14.glBlendColor(0, 0, 0, 0);
			GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
			GlStateManager.disableBlend();
			OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16 & 0xFFFF);
		}
		piece(parts, shown, state, "nozzle");
		if((te.shownModules & 1) != 0)
		{
			ModelLists.draw(state, parts.get("arm_fixed"));
			for(String p : ARM)
				piece(parts, shown, state, p);
		}
		if((te.shownModules & 2) != 0)
		{
			ModelLists.draw(state, parts.get("feeder_fixed"));
			for(String p : FEEDER)
				piece(parts, shown, state, p);
		}
		if(drum)
			for(String p : DRUM)
				piece(parts, shown, state, p);

		// what has no model, in the animation's space
		GlStateManager.disableCull();
		GlStateManager.color(1, 1, 1, 1);
		GlStateManager.pushMatrix();
		mult(SPACE[side]);
		Tessellator t = Tessellator.getInstance();
		BufferBuilder b = t.getBuffer();
		b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		TextureMap sheet = Minecraft.getMinecraft().getTextureMapBlocks();
		TextureAtlasSprite siloPowder = sheet.getAtlasSprite(POWDER_TEXTURE + te.shownSiloGrade);
		TextureAtlasSprite drumPowder = sheet.getAtlasSprite(POWDER_TEXTURE + te.drumGrade);
		float silo = te.lastSilo + (te.shownSilo - te.lastSilo) * partialTicks;
		if(silo > 0.05F)
		{
			double h = SILO_LOW + (SILO_HIGH - SILO_LOW) * Math.min(1, silo / TileReconversionUnit.SILO_CAPACITY);
			powder(b, siloPowder, -3.83 + ReconversionPose.SHIFT, SILO_LOW, -1.03, -1.87 + ReconversionPose.SHIFT, h, .99);
		}
		if(drum && level > 0)
			drumSurface(b, drumPowder, pose.drum[3], pose.drum[7] + pose.surface, pose.drum[11]);
		if(drum && te.shownMoving && cabin.pouring(s))
			powder(b, drumPowder, ReconversionPose.X1 - .03, ReconversionPose.Y + pose.surface, ReconversionPose.Z - .03, ReconversionPose.X1 + .03, pose.tip, ReconversionPose.Z + .03);
		if(drum && s > 5.5)
			for(int i = 0; i < DUST.length; i++)
				if(level > (i + 1) * .048 && s < 21.45 + (DUST[i][0] + 5.37) / .31 * 2.2)
				{
					double w = i % 3 == 0 ? .042 : .021;
					powder(b, drumPowder, DUST[i][0] - w, 3.478, DUST[i][1] - .021, DUST[i][0] + w, 3.49, DUST[i][1] + .021);
				}
		// the sign in the arm's hand, then the grade's band with its four signs on the drum, as on the drum's block
		TextureAtlasSprite sign = sheet.getAtlasSprite(ImmersiveAtomic.MODID + ":blocks/powder_drum_sign_" + te.drumGrade);
		if(drum && (s > 13.45 || s <= 5.5 && cabin.fill > 0))
		{
			TextureAtlasSprite band = sheet.getAtlasSprite(ImmersiveAtomic.MODID + ":blocks/powder_drum_band_" + te.drumGrade);
			for(int i = 0; i < 8; i++)
			{
				double[] from = BAND[i], to = BAND[i + 1 & 7];
				label(b, i % 2 == 0 ? sign : band, pose.drum, i % 2 == 0 ? 6.2 : 3.54, 6.4, i % 4 == 0 ? .8F : i % 4 == 2 ? .6F : .7F,
						new double[][]{{to[0], BAND_HIGH, to[1]}, {from[0], BAND_HIGH, from[1]}, {from[0], BAND_LOW, from[1]}, {to[0], BAND_LOW, to[1]}});
			}
		}
		else if(drum && s > 11.65 && (te.shownModules & 1) != 0)
		{
			double half = 2.4 * ReconversionPose.PX;
			label(b, sign, pose.hand, 6, 6, 1, new double[][]{{half, -.304, half}, {-half, -.304, half}, {-half, -.304, -half}, {half, -.304, -half}});
		}
		t.draw();

		GlStateManager.enableBlend();
		GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		// the reactors' windows: hexafluoride in the hydrolysis, powder in the reduction
		reactor(b, sheet.getAtlasSprite(TileReconversionUnit.hexafluoride(te.shownBatchGrade).getStill().toString()), 3.75, te.lastUf6 + (te.shownUf6 - te.lastUf6) * partialTicks);
		reactor(b, sheet.getAtlasSprite(POWDER_TEXTURE + "fluid_" + te.shownBatchGrade), .25, te.lastPowder + (te.shownPowder - te.lastPowder) * partialTicks);
		t.draw();
		GlStateManager.disableBlend();

		// what has its own light while there is power: the console's screen (its glass, without the rim), the lamp, the scale's nixie tubes
		if(te.shownPower && lights)
		{
			OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
			TextureAtlasSprite screen = sheet.getAtlasSprite(SCREEN);
			double w = 2.2 / 16, h = 1.212 / 16, left = 3.1 + ReconversionPose.SHIFT - 2 * w, top = 3.78 - 2 * h, sz = -3.108;
			b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
			for(int i = 0; i < 4; i++)
			{
				int u = i == 0 || i == 3 ? 0 : 12, v = i < 2 ? 0 : 12;
				b.pos(left - u * w, top - v * h, sz).tex(screen.getInterpolatedU(2 + u), screen.getInterpolatedV(2 + v)).color(1F, 1F, 1F, 1F).endVertex();
			}
			t.draw();
		}
		bindTexture(NIXIE);
		b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		lamp(b, te.shownPower ? 1 : .35F);
		nixie(b, 0, 0, 30, 17, 0, 0, 1.53);
		if(te.shownPower)
		{
			int tenths = drum && s > 4.9 && s < 33.3 ? Math.round(level * 160) : 0;
			nixie(b, 3, 5, 5, 7, tenths / 100 * 6, 20, 1.525);
			nixie(b, 12, 5, 5, 7, tenths / 10 % 10 * 6, 20, 1.525);
			nixie(b, 22, 5, 5, 7, tenths % 10 * 6, 20, 1.525);
		}
		t.draw();
		GlStateManager.popMatrix();
		GlStateManager.enableCull();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
		PANEL_LEDS.render(state, te.getFacing(), te.isMirrored(), x, y, z, ledStates(te));
	}

	/** Draws a piece moved from where the model holds it to where it is now. */
	static void piece(Map<String, IBakedModel> parts, Cabin cabin, IBlockState state, String name)
	{
		IBakedModel model = parts.get(name);
		if(model == null)
			return;
		GlStateManager.pushMatrix();
		mult(cabin.place(name));
		ModelLists.draw(state, model);
		GlStateManager.popMatrix();
	}

	static void mult(double[] m)
	{
		MATRIX.clear();
		for(int c = 0; c < 4; c++)
			for(int r = 0; r < 4; r++)
				MATRIX.put(r < 3 ? (float)m[r * 4 + c] : c == 3 ? 1 : 0);
		MATRIX.flip();
		GlStateManager.multMatrix(MATRIX);
	}

	/** The inside of a reactor's octagon, just clear of its lining: middle to side, and half a side. */
	static final double REACTOR_R = 1.345, REACTOR_S = .555, REACTOR_FLOOR = 5.915;

	/**
	 * What a reactor holds, 0..1, over its window's height, from wall to wall: the surface, then the front behind the glass, a
	 * little see-through, so the shaft shows.
	 */
	static void reactor(BufferBuilder b, TextureAtlasSprite t, double x, float level)
	{
		if(level <= 0.01F)
			return;
		x += ReconversionPose.SHIFT;
		double top = 6.08 + level * .62, r = REACTOR_R, s = REACTOR_S;
		for(int i = -1; i <= 1; i += 2)
			for(int k = -1; k <= 1; k += 2)
			{
				surface(b, t, x, top, i, k, 0, 0, r, 0, r, s, 0, s);
				surface(b, t, x, top, i, k, 0, s, r, s, s, r, 0, r);
			}
		float u0 = t.getMinU(), u1 = t.getInterpolatedU(s * 16), v0 = t.getInterpolatedV(16 - (top - REACTOR_FLOOR) * 8), v1 = t.getMaxV();
		b.pos(x + s, top, -r).tex(u0, v0).color(.8F, .8F, .8F, .72F).endVertex();
		b.pos(x - s, top, -r).tex(u1, v0).color(.8F, .8F, .8F, .72F).endVertex();
		b.pos(x - s, REACTOR_FLOOR, -r).tex(u1, v1).color(.8F, .8F, .8F, .72F).endVertex();
		b.pos(x + s, REACTOR_FLOOR, -r).tex(u0, v1).color(.8F, .8F, .8F, .72F).endVertex();
	}

	/** Four corners (x, z from the middle) of one quarter of a reactor's surface; two model units per sprite. */
	static void surface(BufferBuilder b, TextureAtlasSprite t, double x, double y, int sx, int sz, double... p)
	{
		for(int i = 0; i < 8; i += 2)
			b.pos(x + sx * p[i], y, sz * p[i + 1]).tex(t.getInterpolatedU(p[i] * 8), t.getInterpolatedV(p[i + 1] * 8)).color(1F, 1F, 1F, 1F).endVertex();
	}

	/** A block of powder: front, left, right and top. */
	static void powder(BufferBuilder b, TextureAtlasSprite t, double x0, double y0, double z0, double x1, double y1, double z1)
	{
		if(y1 <= y0)
			return;
		quad(b, t, .8F, x1 - x0, y1 - y0, x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0);
		quad(b, t, .6F, z1 - z0, y1 - y0, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0);
		quad(b, t, .6F, z1 - z0, y1 - y0, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1);
		quad(b, t, 1, x1 - x0, z1 - z0, x1, y1, z1, x0, y1, z1, x0, y1, z0, x1, y1, z0);
	}

	/** A clipped octagon inside the circular drum, sharing the stream's powder texture. */
	static void drumSurface(BufferBuilder b, TextureAtlasSprite t, double x, double y, double z)
	{
		double radius = .25;
		for(int face = 0; face < 4; face++)
			for(int corner : new int[]{-1, face * 2, face * 2 + 1, face * 2 + 2})
			{
				double angle = (corner + .5) * Math.PI / 4;
				double u = corner < 0 ? 0 : Math.cos(angle), v = corner < 0 ? 0 : Math.sin(angle);
				b.pos(x + u * radius, y, z + v * radius).tex(t.getInterpolatedU(8 + u * 7.9), t.getInterpolatedV(8 + v * 7.9))
						.color(1F, 1F, 1F, 1F).endVertex();
			}
	}

	/** A face of the current grade's powder. Width and height use two model units per block. */
	static void quad(BufferBuilder b, TextureAtlasSprite t, float shade, double w, double h, double... p)
	{
		float u0 = t.getMinU(), u1 = t.getInterpolatedU(Math.min(16, w * 8)), v0 = t.getInterpolatedV(Math.max(0, 16 - h * 8)), v1 = t.getMaxV();
		for(int i = 0; i < 4; i++)
			b.pos(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).tex(i == 0 || i == 3 ? u0 : u1, i < 2 ? v0 : v1).color(shade, shade, shade, 1F).endVertex();
	}

	/** The middle of a sprite (u, v: half its width and height in texels) on four corners (top left, top right, bottom right, bottom left) of a piece. */
	static void label(BufferBuilder b, TextureAtlasSprite t, double[] m, double u, double v, float shade, double[][] corners)
	{
		for(int i = 0; i < 4; i++)
		{
			double[] c = corners[i];
			b.pos(m[0] * c[0] + m[1] * c[1] + m[2] * c[2] + m[3], m[4] * c[0] + m[5] * c[1] + m[6] * c[2] + m[7], m[8] * c[0] + m[9] * c[1] + m[10] * c[2] + m[11])
					.tex(t.getInterpolatedU(i == 0 || i == 3 ? 8 - u : 8 + u), t.getInterpolatedV(i < 2 ? 8 - v : 8 + v)).color(shade, shade, shade, 1F).endVertex();
		}
	}

	/** The cabin's lamp: the diffuser under the roof, from below, the front and the back. */
	static void lamp(BufferBuilder b, float c)
	{
		double x0 = -7.5 + ReconversionPose.SHIFT, x1 = -5.4 + ReconversionPose.SHIFT, y0 = 5.24, y1 = 5.29, z0 = -1.21, z1 = -1.02;
		double[][] faces = {{x1, y0, z0, x0, y0, z0, x0, y0, z1, x1, y0, z1}, {x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0}, {x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1}};
		for(double[] f : faces)
			for(int i = 0; i < 4; i++)
				b.pos(f[i * 3], f[i * 3 + 1], f[i * 3 + 2]).tex(44 / 64D, 4 / 32D).color(c, c, c, 1F).endVertex();
	}

	/** A piece of the readout: its pixels on the 30 x 17 face, and where they are on the sheet (64 x 32). */
	static void nixie(BufferBuilder b, int x, int y, int w, int h, int u, int v, double z)
	{
		double x0 = -5.06 - x * .56 / 30, x1 = x0 - w * .56 / 30, y1 = 4.69 - y * .3 / 17, y0 = y1 - h * .3 / 17;
		b.pos(x0, y1, z).tex(u / 64D, v / 32D).color(1F, 1F, 1F, 1F).endVertex();
		b.pos(x1, y1, z).tex((u + w) / 64D, v / 32D).color(1F, 1F, 1F, 1F).endVertex();
		b.pos(x1, y0, z).tex((u + w) / 64D, (v + h) / 32D).color(1F, 1F, 1F, 1F).endVertex();
		b.pos(x0, y0, z).tex(u / 64D, (v + h) / 32D).color(1F, 1F, 1F, 1F).endVertex();
	}
}
