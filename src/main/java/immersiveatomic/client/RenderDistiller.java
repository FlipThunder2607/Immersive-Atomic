package immersiveatomic.client;

import java.util.Collections;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileDistiller;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;

/**
 * The Distiller (25/12/2026), drawn by the master only: the bin's salt, as high as there is in the slot; the boiler's copper bands glow with its
 * heat, and dim as slowly as it cools; the panel's lamps (red stopped, green working) and gauge while it has power. It glows without lighting the world.
 * The parts come from models/block/obj/distiller_anim (destilador_exportar_jogo.py).
 */
public class RenderDistiller extends TileEntitySpecialRenderer<TileDistiller>
{
	static final String MACHINE = "distiller", ANIM = "block/obj/distiller_anim";
	static final GlowLayer GLOW = new GlowLayer(MACHINE, new String[]{"led_red", "led_yellow", "led_green", "gauges"}, RenderFilterPress.GLOW.emissive).offsetPanelFaces();
	static final GlowLayer COPPER = new GlowLayer(MACHINE, new String[]{"heater"}, Collections.singletonMap("#distiller_sheet", "immersiveatomic:blocks/conversion_coil_heat"));
	/** From the full heap's top to the bin's floor, which it sinks through as the bin empties. */
	private static final float HEAP_HEIGHT = (24.4F - 16.2F) / 16;
	static IBakedModel heap;

	/** Called from ModelBakeEvent. */
	static void bake()
	{
		GLOW.bake();
		COPPER.bake();
		heap = null;
		try
		{
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : RenderPelletPress.json("models/" + ANIM + ".json").getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			heap = RenderFilterPress.bakeGroup(RenderFilterPress.load(ANIM + ".obj", textures.build()), "heap");
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the distiller's salt", e);
		}
	}

	@Override
	public void render(TileDistiller te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		IBlockState state = te.getWorld().getBlockState(te.getPos()).getActualState(te.getWorld(), te.getPos());
		boolean mirrored = te.isMirrored(), working = te.clientState == TileDistiller.STATE_RUNNING, heating = te.clientState == TileDistiller.STATE_HEATING,
				ready = te.clientState == TileDistiller.STATE_NO_INPUT || te.clientState == TileDistiller.STATE_OUTPUT_FULL;        // hot, waiting
		if(te.clientPowered || working)
			GLOW.render(state, te.getFacing(), mirrored, x, y, z, !working && !heating && !ready, heating || ready, working || ready, true);
		float now = te.getWorld().getTotalWorldTime() + partialTicks;
		te.shownHeap = LevelEasing.step(te.shownHeap, te.clientHeap, te.shownAt, now);
		te.shownHeat = LevelEasing.step(te.shownHeat, te.clientHeat, te.shownAt, now);
		te.shownAt = now;
		if(te.shownHeap > .01F && heap != null && ViewDistance.moving(x, y, z))
			heap(state, te, mirrored, x, y - (1 - te.shownHeap) * HEAP_HEIGHT, z);
		if(te.shownHeat > .005F)
			COPPER.renderFaded(RenderReductionUnit.COPPER_GLOW * te.shownHeat, state, te.getFacing(), mirrored, x, y, z, true);
	}

	private void heap(IBlockState state, TileDistiller te, boolean mirrored, double x, double y, double z)
	{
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
		ModelLists.drawLit(state, heap, te.getWorld().getCombinedLight(te.getPos().up(), 0));
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.BACK);
		GlStateManager.enableLighting();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	/** Its parts may be in sight while the master's chunk section is not. */
	@Override
	public boolean isGlobalRenderer(TileDistiller te)
	{
		return te.isMaster();
	}
}
