package immersiveatomic.client;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileFilterPress;
import immersiveatomic.common.item.ItemFilter;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.client.model.obj.OBJModel;
import net.minecraftforge.common.model.TRSRTransformation;

/**
 * The living parts of the Filtration Unit (drawn by the master only), following the machine's step:
 * the filter plates close towards the middle like an accordion, pushed by the two actuators (with their telescopic
 * pipes), and open again; when they are apart the solids fall on the conveyor, which runs with IE's moving belt and
 * carries them into the opening at the end. The parts come from models/block/obj/filter_press_anim (one OBJ group
 * per part, written by bb2obj.py with each part's closed displacement in filter_press_anim.json), modelled open;
 * the rest of the press is the static blockstate model.
 */
public class RenderFilterPress extends TileEntitySpecialRenderer<TileFilterPress>
{
	static final String ANIM = "block/obj/filter_press_anim";
	static final String PLATE = "plate_", CLOTH = "cloth_", BELT = "belt", BELT_TEXTURE = "#conveyor_off", BELT_RUNNING = "immersiveengineering:blocks/conveyor";

	/** Per moving part: baked model (normal, mirrored) and the displacement along template z when closed, in blocks. */
	static final List<IBakedModel> parts = new ArrayList<>(), partsMirrored = new ArrayList<>();
	static final List<Float> offsets = new ArrayList<>();
	/** Per part: the filter slot whose filter it is (plates, from the pump end on), or -1 (actuators). */
	static final List<Integer> slotOf = new ArrayList<>();
	/** Per part: true for the cloth of a plate, which takes the colour of its filter's wear. */
	static final List<Boolean> isCloth = new ArrayList<>();
	/** Index of the wash carriage among the parts, or -1. */
	static int carriage = -1, pinion = -1, spares = -1, spent = -1;
	/** The cabinet's two stacks (clean spares in the window, spent cloths in the slot below): floors in model space (blocks). */
	static final float SPARES_FLOOR = 37.4F / 16, SPENT_FLOOR = 19.7F / 16;
	/** The carriage's pinion, rolling on the rack: its axis (along x, model space, blocks) and its pitch radius. */
	static final float PINION_Y = 5.5764F, PINION_Z = -3.3125F, PINION_RADIUS = 4.482F / 16;
	// Cloth colour (multiplier of IE's texture): new, used (the brown of the residue soaking in), spent
	static final float[] NEW = {1, 1, 1}, USED = {0.72F, 0.55F, 0.36F}, SPENT = {0.36F, 0.32F, 0.28F};
	/** The belt, standing and running (IE's animated conveyor texture), normal and mirrored. */
	static IBakedModel belt, beltMirrored, beltRunning, beltRunningMirrored;

	// The falling solids, in the master's model space (reference orientation, master = base block under the plates'
	// middle): the belt runs along +z (south) into the residue port at the end of the conveyor
	static final float BELT_Y = 1.35F, PLATES_BOTTOM_Y = 2.6F, CHUTE_Z = 4.0F, BELT_SPEED = 0.08F, FALL_TICKS = 8;
	static final float[][] PIECES = {{0.30F, -1.8F}, {0.45F, -0.9F}, {0.35F, 0F}, {0.42F, 0.9F}, {0.32F, 1.8F}, {0.44F, 2.7F}};
	static final float PIECE_SCALE = 0.35F;
	static ItemStack residue;
	/** The tanks' sight glasses: the inside of each lining (model space, blocks: x0 y0 z0 x1 y1 z1), in the tile's
	 * windowTanks() order (feed, filtrate, wash, hydraulic); from the anim json's "windows" (filtro_prensa_exportar_jogo.py). */
	static final float[][] windows = new float[4][];
	static final String[] WINDOWS = {"feed", "filtrate", "wash", "hydraulic"};
	/** How far the liquid stays inside the lining, so it never fights with it. */
	static final float WINDOW_INSET = 0.01F;

	/** Called from ModelBakeEvent: bakes every group of the animated OBJ on its own. */
	static void bake()
	{
		parts.clear();
		partsMirrored.clear();
		offsets.clear();
		slotOf.clear();
		isCloth.clear();
		carriage = pinion = spares = spent = -1;
		belt = beltMirrored = beltRunning = beltRunningMirrored = null;
		try
		{
			ResourceLocation json = new ResourceLocation(ImmersiveAtomic.MODID, "models/" + ANIM + ".json");
			JsonObject side;
			try(Reader r = new InputStreamReader(Minecraft.getMinecraft().getResourceManager().getResource(json).getInputStream(), StandardCharsets.UTF_8))
			{
				side = new JsonParser().parse(r).getAsJsonObject();
			}
			java.util.Arrays.fill(windows, null);
			for(int i = 0; i < WINDOWS.length; i++)
				if(side.has("windows") && side.getAsJsonObject("windows").has(WINDOWS[i]))
				{
					com.google.gson.JsonArray a = side.getAsJsonObject("windows").getAsJsonArray(WINDOWS[i]);
					windows[i] = new float[6];
					for(int k = 0; k < 6; k++)
						windows[i][k] = a.get(k).getAsFloat();
				}
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder(), running = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : side.getAsJsonObject("textures").entrySet())
			{
				textures.put(e.getKey(), e.getValue().getAsString());
				running.put(e.getKey(), e.getKey().equals(BELT_TEXTURE) ? BELT_RUNNING : e.getValue().getAsString());
			}
			IModel normal = load(ANIM + ".obj", textures.build()), mirrored = load(ANIM + "_mirrored.obj", textures.build());
			// Plates are named plate_<Blockbench x>; the pump end has the highest x and takes filter slot 0
			List<Float> plateX = new ArrayList<>();
			for(Map.Entry<String, JsonElement> e : side.getAsJsonObject("parts").entrySet())
				if(e.getKey().startsWith(PLATE))
					plateX.add(Float.parseFloat(e.getKey().substring(PLATE.length())));
			plateX.sort(java.util.Collections.reverseOrder());
			for(Map.Entry<String, JsonElement> e : side.getAsJsonObject("parts").entrySet())
			{
				if(e.getKey().equals("gauges") || e.getKey().startsWith("led_"))
					continue;          // the manometers and the LEDs are the glow layer's (GLOW), drawn only lit
				if(e.getKey().equals(BELT))
				{
					belt = bakeGroup(normal, BELT);
					beltMirrored = bakeGroup(mirrored, BELT);
					beltRunning = bakeGroup(load(ANIM + ".obj", running.build()), BELT);
					beltRunningMirrored = bakeGroup(load(ANIM + "_mirrored.obj", running.build()), BELT);
					continue;
				}
				if(e.getKey().equals("carriage"))
					carriage = parts.size();
				if(e.getKey().equals("pinion"))
					pinion = parts.size();
				if(e.getKey().equals("spares"))
					spares = parts.size();
				if(e.getKey().equals("spent"))
					spent = parts.size();
				parts.add(bakeGroup(normal, e.getKey()));
				partsMirrored.add(bakeGroup(mirrored, e.getKey()));
				offsets.add(e.getValue().getAsFloat());
				String k = e.getKey();
				String plate = k.startsWith(PLATE) ? k.substring(PLATE.length()) : k.startsWith(CLOTH) ? k.substring(CLOTH.length()) : null;
				slotOf.add(plate == null ? -1 : plateX.indexOf(Float.parseFloat(plate)));
				isCloth.add(k.startsWith(CLOTH));
			}
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the filter press moving parts", e);
			parts.clear();
			partsMirrored.clear();
			offsets.clear();
			slotOf.clear();
			isCloth.clear();
		}
	}

	/** A moving-part OBJ, flat lit like the machine's own model: it is drawn every frame, and smooth lighting would ask
	 * the light of several neighbours for every face of every part. */
	static IModel load(String obj, ImmutableMap<String, String> textures) throws Exception
	{
		return ModelLoaderRegistry.getModel(new ResourceLocation(ImmersiveAtomic.MODID, obj))
				.process(ImmutableMap.of("flip-v", "true", "ambient", "false")).retexture(textures);
	}

	static IBakedModel bakeGroup(IModel model, String group)
	{
		return model.bake(new OBJModel.OBJState(ImmutableList.of(group), true, TRSRTransformation.identity()), DefaultVertexFormats.BLOCK, ModelLoader.defaultTextureGetter());
	}

	/** The manometers' glass, backlit while powered, and the control panel's two LEDs (red stopped, green working), as on the other machines. */
	static final GlowLayer GLOW = new GlowLayer("filter_press", new String[]{"gauges", "led_red", "led_green"}, ImmutableMap.of(
			"#metal_multiblock_mixer", "immersiveatomic:blocks/mixer_gauge_glass_emissive",
			"#atomic_control_panel", "immersiveatomic:blocks/filter_press_led_red_emissive", "#enrichment_unit_yellow_led", "immersiveatomic:blocks/yellow_led_emissive",
			"#metal_multiblock_refinery", "immersiveatomic:blocks/enrichment_led_green_emissive")).offsetPanelFaces();

	/** The master's packed light, read once per frame for every part. */
	int light;

	@Override
	public void render(TileFilterPress te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster() || parts.isEmpty())
			return;
		boolean running = te.clientRunning, powered = te.clientPowered || running;
		GLOW.render(te.getWorld().getBlockState(te.getPos()), te.getFacing(), te.isMirrored(), x, y, z, powered, powered && !running, running);
		if(!ViewDistance.moving(x, y, z))
			return;
		float closed = te.closing(partialTicks);
		float fall = te.fallTicks(partialTicks);

		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
		boolean mirrored = te.isMirrored();
		List<IBakedModel> models = mirrored ? partsMirrored : parts;
		light = te.getWorld().getCombinedLight(pos, 0);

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

		for(int i = 0; i < models.size(); i++)
		{
			// A plate only shows when its slot holds a filter: the press fills up one plate at a time
			int slot = slotOf.get(i);
			if(slot >= 0 && (te.clientFilters & 1 << slot) == 0)
				continue;
			// Mirrored, left and right swap: the parts move the other way along template z
			if(i == spares || i == spent)
			{
				drawStack(te, models.get(i), state, pos, i == spares ? te.clientSpares : te.clientSpent, i == spares ? SPARES_FLOOR : SPENT_FLOOR, i == spent);
				continue;
			}
			float f = i == carriage || i == pinion ? te.carriage(partialTicks) : closed;   // the wash carriage runs its rails only while washing
			float dz = (mirrored ? -1 : 1) * offsets.get(i) * f;
			// the pinion turns as it rolls along the rack: angle = distance / radius
			float turn = i == pinion ? (float)Math.toDegrees(dz / PINION_RADIUS) : 0;
			draw(te, models.get(i), state, pos, dz, isCloth.get(i) ? clothColour(te.clientWear[slot]) : null, turn, i != pinion ? 0 : mirrored ? 1 - PINION_Z : PINION_Z);
		}
		// The belt runs while the solids are on it
		IBakedModel b = fall >= 0 ? (mirrored ? beltRunningMirrored : beltRunning) : (mirrored ? beltMirrored : belt);
		if(b != null)
			draw(te, b, state, pos, 0, null);
		RenderHelper.enableStandardItemLighting();

		if(fall >= 0)
			drawSolids(fall, mirrored);
		drawTanks(te, partialTicks, mirrored);
		GlStateManager.popMatrix();
	}

	/** The liquid behind each sight glass: four sides just inside the lining and the surface, as high as the tank is full. */
	void drawTanks(TileFilterPress te, float partialTicks, boolean mirrored)
	{
		float now = te.getWorld().getTotalWorldTime() + partialTicks;
		for(int i = 0; i < windows.length; i++)
			te.shownTankLevel[i] = LevelEasing.step(te.shownTankLevel[i], te.clientTankLevel[i], te.tanksShownAt, now);
		te.tanksShownAt = now;
		GlStateManager.pushMatrix();
		if(mirrored)
		{
			GlStateManager.translate(0, 0, 1);
			GlStateManager.scale(1, 1, -1);
		}
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >> 16);
		for(int i = 0; i < windows.length; i++)
		{
			float[] w = windows[i];
			net.minecraftforge.fluids.Fluid f = te.clientTankFluid[i];
			if(w == null || f == null || te.shownTankLevel[i] < 0.005F)
				continue;
			float[] xs = {w[0] + WINDOW_INSET, w[3] - WINDOW_INSET}, zs = {w[2] + WINDOW_INSET, w[5] - WINDOW_INSET};
			float y0 = w[1] + WINDOW_INSET, top = y0 + (w[4] - WINDOW_INSET - y0) * Math.min(1, te.shownTankLevel[i]);
			int color = f.getColor() & 0xffffff;
			RenderChemicalSeparator.front(f, xs[0], zs, y0, top, color, 1);
			RenderChemicalSeparator.front(f, xs[1], zs, y0, top, color, 1);
			RenderChemicalSeparator.frontZ(f, zs[0], xs, y0, top, color, 1);
			RenderChemicalSeparator.frontZ(f, zs[1], xs, y0, top, color, 1);
			RenderChemicalSeparator.surface(f, top, xs[0], xs[1], zs, color, 1);
		}
		GlStateManager.disableBlend();
		GlStateManager.enableCull();
		GlStateManager.enableLighting();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	/** A stack of cloths in the cabinet: hidden when empty, as high as its count (the model is the full 32), dark when spent. */
	void drawStack(TileFilterPress te, IBakedModel model, IBlockState state, BlockPos pos, int count, float floor, boolean dirty)
	{
		if(count <= 0)
			return;
		float h = 0.15F + 0.85F * Math.min(1, count / (float)TileFilterPress.SPARES);
		GlStateManager.pushMatrix();
		GlStateManager.translate(0, floor, 0);
		GlStateManager.scale(1, h, 1);
		GlStateManager.translate(0, -floor, 0);
		draw(te, model, state, pos, 0, dirty ? SPENT : NEW);
		GlStateManager.popMatrix();
	}

	/** Clean cloth while new, browner as it wears, dark once spent (like the item's three looks). */
	static float[] clothColour(int wear)
	{
		if(wear >= ItemFilter.LIFE)
			return SPENT;
		return CLOTH_COLOURS[Math.max(0, wear)];
	}

	/** The colour per wear, made once (no array per cloth per frame). */
	static final float[][] CLOTH_COLOURS = new float[ItemFilter.LIFE][];
	static
	{
		for(int wear = 0; wear < ItemFilter.LIFE; wear++)
		{
			float t = Math.min(1, wear / (float)(ItemFilter.LIFE - 1));
			CLOTH_COLOURS[wear] = new float[]{NEW[0] + (USED[0] - NEW[0]) * t, NEW[1] + (USED[1] - NEW[1]) * t, NEW[2] + (USED[2] - NEW[2]) * t};
		}
	}

	/** One part, lit like a chunk at the master's position with the world's light, shifted along template z;
	 * {@code tint} multiplies its colour (null = as textured). */
	void draw(TileFilterPress te, IBakedModel model, IBlockState state, BlockPos pos, float dz, float[] tint)
	{
		draw(te, model, state, pos, dz, tint, 0, 0);
	}

	/** ... also turned by {@code turn} degrees round the x axis through (PINION_Y, axisZ), after the shift. */
	void draw(TileFilterPress te, IBakedModel model, IBlockState state, BlockPos pos, float dz, float[] tint, float turn, float axisZ)
	{
		GlStateManager.pushMatrix();
		GlStateManager.translate(0, 0, dz);
		if(turn != 0)
		{
			GlStateManager.translate(0, PINION_Y, axisZ);
			GlStateManager.rotate(turn, 1, 0, 0);
			GlStateManager.translate(0, -PINION_Y, -axisZ);
		}
		// compiled once (ModelLists), lit by the master's light: rebuilding ~1,800 faces with smooth light every frame cost the frame rate
		if(axisZ != 0)                                      // the pinion: the shade follows its turn
			ModelLists.drawTurning(model, state, light);
		else
			ModelLists.drawShaded(state, model, light, tint);   // block shading by face direction, or the parts look flat
		GlStateManager.popMatrix();
	}

	/** Lumps of wet residue: they drop from under the plates onto the belt and ride it into the opening. */
	void drawSolids(float t, boolean mirrored)
	{
		if(residue == null)
			residue = new ItemStack(IAContent.itemResidue);
		for(float[] p : PIECES)
		{
			float py, pz = p[1];
			if(t < FALL_TICKS)
			{
				float f = t / FALL_TICKS;
				py = PLATES_BOTTOM_Y + (BELT_Y + 0.1F - PLATES_BOTTOM_Y) * f * f;
			}
			else
			{
				py = BELT_Y + 0.1F;
				pz += (t - FALL_TICKS) * BELT_SPEED;
			}
			if(pz > CHUTE_Z - 0.1F)
				continue;
			GlStateManager.pushMatrix();
			GlStateManager.translate(p[0], py, mirrored ? 1 - pz : pz);
			GlStateManager.rotate((p[1] * 97) % 360, 0, 1, 0);
			GlStateManager.scale(PIECE_SCALE, PIECE_SCALE, PIECE_SCALE);
			Minecraft.getMinecraft().getRenderItem().renderItem(residue, ItemCameraTransforms.TransformType.FIXED);
			GlStateManager.popMatrix();
		}
	}

	/** Drawn whenever the machine's render box is on screen, not only while the master's chunk section is. */
	@Override
	public boolean isGlobalRenderer(TileFilterPress te)
	{
		return te.isMaster();
	}
}
