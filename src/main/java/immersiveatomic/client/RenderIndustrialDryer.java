package immersiveatomic.client;

import java.util.Collections;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileIndustrialDryer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.math.BlockPos;

/**
 * The Industrial Dryer (24/12/2026), drawn by the master only: the fan, spinning up and down; the drums on their conveyor, each one the
 * Concentrate Drum's own block, and IE's moving belt under them while they go; the heaters' bars while they run on energy; the panel's
 * lamps (red stopped, green working) and gauges while it has power.
 * The parts come from models/block/obj/industrial_dryer_anim (secador_exportar_jogo.py). Positions are in the master's model space
 * (reference orientation, before the blockstate turn): x = (Z + 32) / 16, y = (Y - 32) / 16, z = (8 - X) / 16 from the Blockbench model's units.
 */
public class RenderIndustrialDryer extends TileEntitySpecialRenderer<TileIndustrialDryer>
{
	static final String ANIM = "block/obj/industrial_dryer_anim", BELT_TEXTURE = "#conveyor_off", BELT_RUNNING = "immersiveengineering:blocks/conveyor";
	static final GlowLayer GLOW = new GlowLayer("industrial_dryer", new String[]{"led_red", "led_yellow", "led_green", "gauges"}, RenderFilterPress.GLOW.emissive).offsetPanelFaces();
	static final GlowLayer BARS = new GlowLayer("industrial_dryer", new String[]{"heating_bars"}, Collections.singletonMap("#metal_device1_furnace_heater_active_overlay", null));
	/** The middle of the conveyor and its top. */
	private static final float DRUM_X = 2.5F, DRUM_Y = -.875F;
	static IBakedModel fan, belt, beltRunning;

	/** Called from ModelBakeEvent. */
	static void bake()
	{
		GLOW.bake();
		BARS.bake();
		fan = belt = beltRunning = null;
		try
		{
			ImmutableMap.Builder<String, String> still = ImmutableMap.builder(), running = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : RenderPelletPress.json("models/" + ANIM + ".json").getAsJsonObject("textures").entrySet())
			{
				still.put(e.getKey(), e.getValue().getAsString());
				running.put(e.getKey(), e.getKey().equals(BELT_TEXTURE) ? BELT_RUNNING : e.getValue().getAsString());
			}
			fan = RenderFilterPress.bakeGroup(RenderFilterPress.load(ANIM + ".obj", still.build()), "fan");
			belt = RenderFilterPress.bakeGroup(RenderFilterPress.load(ANIM + ".obj", still.build()), "belt");
			beltRunning = RenderFilterPress.bakeGroup(RenderFilterPress.load(ANIM + ".obj", running.build()), "belt");
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the industrial dryer's moving parts", e);
		}
	}

	@Override
	public void render(TileIndustrialDryer te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
		boolean mirrored = te.isMirrored(), working = te.clientState == TileIndustrialDryer.STATE_RUNNING, heating = te.clientState == TileIndustrialDryer.STATE_HEATING,
				ready = te.clientState == TileIndustrialDryer.STATE_NO_INPUT || te.clientState == TileIndustrialDryer.STATE_OUTPUT_FULL;        // hot, waiting
		if(te.clientPowered || working)
			GLOW.render(state, te.getFacing(), mirrored, x, y, z, !working && !heating && !ready, heating || ready, working || ready, true);
		if(te.glow > 0)
			BARS.renderFaded(te.glow, state, te.getFacing(), mirrored, x, y, z, true);
		if(!ViewDistance.moving(x, y, z))
			return;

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
		RenderPrecipitationUnit.spin(state, fan, light, .625F, 3, 1.53125F, 0, 0, -1, (te.turn + te.speed * partialTicks / 10) * 360);
		ModelLists.drawShaded(state, te.beltRuns ? beltRunning : belt, light, null);
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.BACK);
		IBlockState drum = IAContent.blockConcentrateDrum.getDefaultState();
		IBakedModel drumModel = Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(drum);
		for(int i = 0; i < TileIndustrialDryer.DRUMS_SHOWN; i++)
		{
			float at = te.drumAt(i, partialTicks);
			if(Float.isNaN(at))
				continue;
			GlStateManager.pushMatrix();
			GlStateManager.translate(DRUM_X, DRUM_Y, (8 - at) / 16);
			if(mirrored)
				GlStateManager.scale(1, 1, -1);       // the drum's own model is not mirrored
			GlStateManager.translate(-.5F, 0, -.5F);
			ModelLists.drawShaded(drum, drumModel, light, null);
			GlStateManager.popMatrix();
		}
		GlStateManager.enableLighting();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	/** Its parts may be in sight while the master's chunk section is not. */
	@Override
	public boolean isGlobalRenderer(TileIndustrialDryer te)
	{
		return te.isMaster();
	}
}
