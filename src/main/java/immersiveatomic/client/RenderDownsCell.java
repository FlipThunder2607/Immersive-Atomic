package immersiveatomic.client;

import java.util.Collections;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileDownsCell;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;

/**
 * The Downs Cell (24/12/2026), drawn by the master only: the bath in the vat, as high as there is salt in the slot. Cold it is a grey crust; the glow
 * comes up over it with the heat, all the way to the molten salt, and dies down as slowly as the cell cools. With no salt left, the rest on the floor glows out. While it works, chlorine bubbles round the anode and
 * beads of sodium by the cathode's screen. The panel's lamps (red stopped, green working) and gauge while it has power. It glows without lighting the world.
 * The sheets come from models/block/obj/downs_cell_anim (downs_exportar_jogo.py), textura_banho_downs.py's textures animate by themselves.
 */
public class RenderDownsCell extends TileEntitySpecialRenderer<TileDownsCell>
{
	static final String MACHINE = "downs_cell", ANIM = "block/obj/downs_cell_anim";
	static final GlowLayer GLOW = new GlowLayer(MACHINE, new String[]{"led_red", "led_yellow", "led_green", "gauges"}, RenderFilterPress.GLOW.emissive).offsetPanelFaces();
	static final GlowLayer MELT = new GlowLayer(MACHINE, new String[]{"melt"}, Collections.singletonMap("#downs_melt", null)).ownPlane();
	static final GlowLayer BUBBLES = new GlowLayer(MACHINE, new String[]{"bubbles"}, Collections.singletonMap("#downs_bubbles", null)).ownPlane();
	/** The sodium tank's heater bands: they keep it liquid, warm as long as the bath is. */
	static final GlowLayer COPPER = new GlowLayer(MACHINE, new String[]{"heater"}, Collections.singletonMap("#downs_cell_cell", "immersiveatomic:blocks/conversion_coil_heat"));
	/** The sheets are exported at the full bath's level; how far they go down without salt, to a hair over the floor. */
	private static final float FALL = (57.5F - 24) / 16;
	static IBakedModel crust;

	/** Called from ModelBakeEvent. */
	static void bake()
	{
		GLOW.bake();
		MELT.bake();
		BUBBLES.bake();
		COPPER.bake();
		crust = null;
		try
		{
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : RenderPelletPress.json("models/" + ANIM + ".json").getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			crust = RenderFilterPress.bakeGroup(RenderFilterPress.load(ANIM + ".obj", textures.build()), "crust");
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the Downs cell's bath", e);
		}
	}

	@Override
	public void render(TileDownsCell te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		IBlockState state = te.getWorld().getBlockState(te.getPos()).getActualState(te.getWorld(), te.getPos());
		boolean mirrored = te.isMirrored(), working = te.clientState == TileDownsCell.STATE_RUNNING, heating = te.clientState == TileDownsCell.STATE_HEATING,
				ready = te.clientHeat == 1 && (te.clientState == TileDownsCell.STATE_NO_INPUT || te.clientState == TileDownsCell.STATE_OUTPUT_FULL);        // hot, waiting
		if(te.clientPowered || working)
			GLOW.render(state, te.getFacing(), mirrored, x, y, z, !working && !heating && !ready, heating || ready, working || ready, true);
		float now = te.getWorld().getTotalWorldTime() + partialTicks;
		te.shownBath = LevelEasing.step(te.shownBath, te.clientBath, te.shownAt, now);
		te.shownHeat = LevelEasing.step(te.shownHeat, te.clientHeat, te.shownAt, now);
		te.shownBubbles = LevelEasing.step(te.shownBubbles, te.clientMaking() ? 1 : 0, te.shownAt, now);
		te.shownAt = now;
		double level = y - (1 - te.shownBath) * FALL;
		if(te.shownBath > .01F && te.shownHeat < .99F && crust != null && ViewDistance.moving(x, y, z))
			crust(state, te, mirrored, x, level, z);
		// full bright from the start and blended by the heat: it only ever gets brighter, by day too
		if(te.shownHeat > .005F)
		{
			MELT.renderFaded(te.shownHeat < .99F ? te.shownHeat : 1, state, te.getFacing(), mirrored, x, level, z, true);
			COPPER.renderFaded(RenderReductionUnit.COPPER_GLOW * te.shownHeat, state, te.getFacing(), mirrored, x, y, z, true);
		}
		if(te.shownBubbles > .01F)
			BUBBLES.renderFaded(te.shownBubbles, state, te.getFacing(), mirrored, x, level, z, true);
	}

	private void crust(IBlockState state, TileDownsCell te, boolean mirrored, double x, double y, double z)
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
		ModelLists.drawLit(state, crust, te.getWorld().getCombinedLight(te.getPos().up(3), 0));
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.BACK);
		GlStateManager.enableLighting();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	/** Its parts may be in sight while the master's chunk section is not. */
	@Override
	public boolean isGlobalRenderer(TileDownsCell te)
	{
		return te.isMaster();
	}
}
