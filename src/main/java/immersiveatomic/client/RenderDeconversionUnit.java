package immersiveatomic.client;

import java.util.HashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileDeconversionUnit;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.model.IModel;

/**
 * The Deconversion Unit (23/12/2026), drawn by the master only.
 *   The rotary kiln (shell, tyres, girth gear) round its axis, spinning up and down; the pinion meshed with it (44 teeth to 18, the other
 *   way) and the four rollers under the tyres (17 units to 4, the other way).
 *   The furnace's window glass. The copper of its rods, on the reactor and on the superheater glows.
 *   The dust on the filters' candles, a step for every two cycles, gone when the steam blows it off.
 *   The desk's lamps: red stopped, green working, yellow the filters are full; the gauges while it has power.
 * The parts come from models/block/obj/deconversion_unit_anim (desconversao_exportar_jogo.py, modelled at rest). Positions are in the
 * master's model space (reference orientation, before the blockstate turn): x = (Z + 24) / 16, y = (Y - 48) / 16, z = (8 - X) / 16 from
 * the Blockbench model's units.
 */
public class RenderDeconversionUnit extends TileEntitySpecialRenderer<TileDeconversionUnit>
{
	static final String ANIM = "block/obj/deconversion_unit_anim", SHEET = "#deconversion_unit_sheet";
	/** What turns: its axis (x, y; along z) and its speed, in turns of the kiln. */
	static final String[] TURNING = {"drum", "pinion", "roller0", "roller1", "roller2", "roller3"};
	static final float[][] AXES = {{0.5F, 0.125F, 1}, {2.095F, -0.8125F, -44 / 18F}, {-0.1955F, -0.98806F, -17 / 4F}, {1.1955F, -0.98806F, -17 / 4F}, {-0.1955F, -0.98806F, -17 / 4F}, {1.1955F, -0.98806F, -17 / 4F}};
	/** The dust's steps, each from its own floor up; the last is the heap at the candles' feet. */
	static final int CAKES = 5;
	static final float CAKE_FLOOR = (90 - 48) / 16F, CAKE_STEP = 9.5F / 16;

	static final GlowLayer GLOW = new GlowLayer("deconversion_unit", new String[]{"led_red", "led_yellow", "led_green", "gauges"}, RenderReductionUnit.GLOW.emissive).offsetPanelFaces();
	static final GlowLayer COPPER = new GlowLayer("deconversion_unit", new String[]{"heater"}, ImmutableMap.of(SHEET, "immersiveatomic:blocks/conversion_coil_heat"));
	static final Map<String, String> OWN = new HashMap<>();
	static
	{
		OWN.put(SHEET, null);
	}
	/** The furnace's window, blended over the rods and the kiln behind it. */
	static final GlowLayer GLASS = new GlowLayer("deconversion_unit", new String[]{"glass"}, OWN).ownPlane();

	/** [mirrored][part] */
	static final IBakedModel[][] TURN = new IBakedModel[2][TURNING.length], CAKE = new IBakedModel[2][CAKES];

	static void bake()
	{
		GLOW.bake();
		COPPER.bake();
		GLASS.bake();
		try
		{
			Map<String, String> textures = new HashMap<>();
			for(Map.Entry<String, JsonElement> e : RenderPelletPress.json("models/" + ANIM + ".json").getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			for(int m = 0; m < 2; m++)
			{
				IModel model = RenderFilterPress.load(ANIM + (m == 1 ? "_mirrored.obj" : ".obj"), ImmutableMap.copyOf(textures));
				for(int i = 0; i < TURNING.length; i++)
					TURN[m][i] = RenderFilterPress.bakeGroup(model, TURNING[i]);
				for(int i = 0; i < CAKES; i++)
					CAKE[m][i] = RenderFilterPress.bakeGroup(model, "cake" + (i + 1));
			}
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the deconversion unit's moving parts", e);
			for(IBakedModel[][] all : new IBakedModel[][][]{TURN, CAKE})
				for(IBakedModel[] some : all)
					java.util.Arrays.fill(some, null);
		}
	}

	@Override
	public void render(TileDeconversionUnit te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
		boolean mirrored = te.isMirrored(), running = te.running(), powered = te.powered() || running;
		// the copper warms up and cools down with the kiln's speed
		if(te.drumSpeed > .02F)
			COPPER.renderFaded(RenderReductionUnit.COPPER_GLOW * te.drumSpeed, state, te.getFacing(), mirrored, x, y, z, true);
		if(powered)
			GLOW.render(state, te.getFacing(), mirrored, x, y, z, !running, te.clogged(), running, true);
		if(!ViewDistance.moving(x, y, z))
			return;
		float now = te.getWorld().getTotalWorldTime() + partialTicks;
		te.shownDust = LevelEasing.step(te.shownDust, te.clientDust, te.dustAt, now);
		te.dustAt = now;

		int front = te.getWorld().getCombinedLight(new BlockPos(te.modelPoint(0, 50, -44)), 0),
				high = te.getWorld().getCombinedLight(new BlockPos(te.modelPoint(-3, 110, 4)), 0);
		int m = mirrored ? 1 : 0;
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		// the same turn as the blockstate's; the mirrored OBJ is already mirrored
		GlStateManager.translate(0.5, 0, 0.5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(te.getFacing()), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.shadeModel(Minecraft.isAmbientOcclusionEnabled() ? GL11.GL_SMOOTH : GL11.GL_FLAT);
		GlStateManager.enableCull();
		GlStateManager.disableLighting();
		float drum = te.drumAngle + te.drumSpeed * TileDeconversionUnit.DRUM_DEGREES_PER_TICK * partialTicks;
		for(int i = 0; i < TURNING.length; i++)          // along z: mirrored, the turn is reversed
			RenderPrecipitationUnit.spin(state, TURN[m][i], front, AXES[i][0], AXES[i][1], 0, 0, 0, mirrored ? 1 : -1, drum * AXES[i][2]);
		for(int i = 0; i < CAKES; i++)
		{
			float height = Math.min(1, te.shownDust * CAKES / TileDeconversionUnit.DUST_FULL - i), floor = CAKE_FLOOR + (i < CAKES - 1 ? i * CAKE_STEP : 0);
			if(height < .02F || CAKE[m][i] == null)
				break;
			GlStateManager.pushMatrix();
			GlStateManager.translate(0, floor, 0);
			GlStateManager.scale(1, height, 1);
			GlStateManager.translate(0, -floor, 0);
			ModelLists.drawShaded(state, CAKE[m][i], high, null);
			GlStateManager.popMatrix();
		}
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
		GLASS.renderLitBy(front, state, te.getFacing(), mirrored, x, y, z, true);
	}

	/** Its parts may be in sight while the master's chunk section is not. */
	@Override
	public boolean isGlobalRenderer(TileDeconversionUnit te)
	{
		return te.isMaster();
	}
}
