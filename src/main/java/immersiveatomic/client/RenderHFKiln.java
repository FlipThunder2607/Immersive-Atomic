package immersiveatomic.client;

import java.util.Collections;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileHFKiln;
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
 * The Hydrofluoric Acid Kiln (25/12/2026), drawn by the master only: the drum with its girth gear, the pinion that turns it and the four
 * rollers its tyres turn, speeding up and slowing down; the coils glow with the drum's heat, and dim as slowly as it cools; the panel's
 * lamps (red stopped, green working) and gauge while it has power.
 * The parts come from models/block/obj/hf_kiln_anim (forno_hf_exportar_jogo.py). Axes are in the master's model space (reference
 * orientation, before the blockstate turn): x = (Z + 24) / 16, y = (Y - 32) / 16 from the Blockbench model's units; all run north to south.
 */
public class RenderHFKiln extends TileEntitySpecialRenderer<TileHFKiln>
{
	static final String MACHINE = "hf_kiln", ANIM = "block/obj/hf_kiln_anim";
	static final String[] PARTS = {"drum", "pinion", "roller0", "roller1", "roller2", "roller3"};
	/** Per part: the axis (x, y) and its speed over the drum's: 16 teeth on the gear's 44; the tyre's radius over the roller's. */
	private static final float PINION = -44 / 16F, ROLLER = -17.6F / 4.8F;
	private static final float[][] AXES = {
			{15 / 16F, 11 / 16F, 1},
			{40.528F / 16, -2 / 16F, PINION},
			{2.139F / 16, -8.068F / 16, ROLLER},
			{27.861F / 16, -8.068F / 16, ROLLER},
			{2.139F / 16, -8.068F / 16, ROLLER},
			{27.861F / 16, -8.068F / 16, ROLLER},
	};
	static final GlowLayer GLOW = new GlowLayer(MACHINE, new String[]{"led_red", "led_yellow", "led_green", "gauges"}, ImmutableMap.of(
			"#enrichment_unit_red_led", "immersiveatomic:blocks/red_led_emissive", "#enrichment_unit_yellow_led", "immersiveatomic:blocks/yellow_led_emissive",
			"#metal_multiblock_refinery", "immersiveatomic:blocks/enrichment_led_green_emissive",
			"#metal_multiblock_mixer", "immersiveatomic:blocks/mixer_gauge_glass_emissive")).offsetPanelFaces();
	static final GlowLayer COPPER = new GlowLayer(MACHINE, new String[]{"heater"}, Collections.singletonMap("#hf_kiln_sheet", "immersiveatomic:blocks/conversion_coil_heat"));
	static IBakedModel[] parts = new IBakedModel[PARTS.length];

	/** Called from ModelBakeEvent. */
	static void bake()
	{
		GLOW.bake();
		COPPER.bake();
		parts = new IBakedModel[PARTS.length];
		try
		{
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : RenderPelletPress.json("models/" + ANIM + ".json").getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			IModel model = RenderFilterPress.load(ANIM + ".obj", textures.build());
			for(int i = 0; i < PARTS.length; i++)
				parts[i] = RenderFilterPress.bakeGroup(model, PARTS[i]);
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the hydrofluoric acid kiln's turning parts", e);
		}
	}

	@Override
	public void render(TileHFKiln te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
		boolean mirrored = te.isMirrored(), working = te.clientState == TileHFKiln.STATE_RUNNING, heating = te.clientState == TileHFKiln.STATE_HEATING,
				ready = te.clientState == TileHFKiln.STATE_NO_INPUT || te.clientState == TileHFKiln.STATE_OUTPUT_FULL;        // hot, waiting
		if(te.powered())
			GLOW.render(state, te.getFacing(), mirrored, x, y, z, !working && !heating && !ready, heating || ready, working || ready, true);
		float now = te.getWorld().getTotalWorldTime() + partialTicks;
		te.shownHeat = LevelEasing.step(te.shownHeat, te.clientHeat, te.shownAt, now);
		te.shownAt = now;
		if(te.shownHeat > .005F)
			COPPER.renderFaded(RenderReductionUnit.COPPER_GLOW * te.shownHeat, state, te.getFacing(), mirrored, x, y, z, true);
		if(!ViewDistance.moving(x, y, z))
			return;

		float drum = te.drumAngle + te.drumSpeed * TileHFKiln.DRUM_DEGREES_PER_TICK * partialTicks;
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
		for(int i = 0; i < PARTS.length; i++)
			RenderPrecipitationUnit.spin(state, parts[i], light, AXES[i][0], AXES[i][1], 0, 0, 0, -1, drum * AXES[i][2]);
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.BACK);
		GlStateManager.enableLighting();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	/** Its parts may be in sight while the master's chunk section is not. */
	@Override
	public boolean isGlobalRenderer(TileHFKiln te)
	{
		return te.isMaster();
	}
}
