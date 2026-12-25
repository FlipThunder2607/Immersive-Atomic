package immersiveatomic.client;

import java.util.Map;

import org.lwjgl.opengl.GL11;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileSulfuricAcidUnit;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraftforge.client.model.IModel;

/**
 * The Sulfuric Acid Unit (24/12/2026), drawn by the master only: the blower's fan, spinning up and down; while it runs, the blue flame in
 * the burner and the acid falling onto the absorption tower's packing; the blue firebox behind the flame, which
 * brightens and fades with the work; the converter's bed, cold grey pellets that the heat reddens from the top down, and the gas over it; the heap in the pit, as high as there is sulfur in the machine; the panel's lamps (red stopped, green working) and gauges while it has power.
 * The parts come from models/block/obj/sulfuric_acid_unit_anim (acido_exportar_jogo.py). Positions are in the master's model space
 * (reference orientation, before the blockstate turn): x = (Z + 24) / 16, y = (Y - 16) / 16, z = (24 - X) / 16 from the Blockbench model's units.
 */
public class RenderSulfuricAcidUnit extends TileEntitySpecialRenderer<TileSulfuricAcidUnit>
{
	static final String MACHINE = "sulfuric_acid_unit", ANIM = "block/obj/sulfuric_acid_unit_anim";
	static final GlowLayer GLOW = new GlowLayer(MACHINE, new String[]{"led_red", "led_green", "gauges"}, RenderFilterPress.GLOW.emissive).offsetPanelFaces();
	static final GlowLayer FLAME = new GlowLayer(MACHINE, new String[]{"flame"}, java.util.Collections.singletonMap("#burner_flame", null)).ownPlane();
	/** The firebox and the hot bed are exported a hair in front of the static faces: a pull towards the eye drew the bed's top through the converter's wall. */
	static final GlowLayer FIREBOX = new GlowLayer(MACHINE, new String[]{"firebox_lit"}, java.util.Collections.singletonMap("#burner_firebox_glow", null)).ownPlane();
	static final GlowLayer BED = new GlowLayer(MACHINE, new String[]{"catalyst_lit_0", "catalyst_lit_1", "catalyst_lit_2", "catalyst_lit_3"},
			java.util.Collections.singletonMap("#converter_catalyst_hot", null)).ownPlane();
	static final GlowLayer GAS = new GlowLayer(MACHINE, new String[]{"gas"}, java.util.Collections.singletonMap("#converter_gas", null)).ownPlane();
	/** The bed's layers, from the top: the heat reaches each one this much later than the one over it. */
	private static final float LAYER_LAG = .2F;
	/** The drops repeat every half block of height; they fall that far in this many ticks. */
	private static final int DROP_TICKS = 10;
	/** How far the full heap sinks to show none of it: its top at the pit's floor. */
	private static final float HEAP_HEIGHT = 21 / 16F;
	static IBakedModel fan, drops, heap;

	/** Called from ModelBakeEvent. */
	static void bake()
	{
		GLOW.bake();
		FLAME.bake();
		FIREBOX.bake();
		BED.bake();
		GAS.bake();
		fan = drops = heap = null;
		try
		{
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : RenderPelletPress.json("models/" + ANIM + ".json").getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			IModel model = RenderFilterPress.load(ANIM + ".obj", textures.build());
			fan = RenderFilterPress.bakeGroup(model, "fan");
			drops = RenderFilterPress.bakeGroup(model, "drops");
			heap = RenderFilterPress.bakeGroup(model, "heap");
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the sulfuric acid unit's moving parts", e);
		}
	}

	@Override
	public void render(TileSulfuricAcidUnit te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		IBlockState state = te.getWorld().getBlockState(te.getPos()).getActualState(te.getWorld(), te.getPos());
		boolean mirrored = te.isMirrored(), lit = te.burnerLit();
		if(te.powered() || lit)
			GLOW.render(state, te.getFacing(), mirrored, x, y, z, !lit, lit, true);
		if(te.heat > 0)
		{
			FIREBOX.renderFaded(te.heat, state, te.getFacing(), mirrored, x, y, z, true);
			if(te.heat >= 1)
				BED.renderHeating(1, state, te.getFacing(), mirrored, x, y, z, true, true, true, true);
			else
				for(int i = 0; i < 4; i++)
					BED.renderHeating(Math.min(1, te.heat * (1 + 3 * LAYER_LAG) - i * LAYER_LAG), state, te.getFacing(), mirrored, x, y, z, i == 0, i == 1, i == 2, i == 3);
		}
		if(lit)
		{
			FLAME.render(state, te.getFacing(), mirrored, x, y, z, true);
			GAS.render(state, te.getFacing(), mirrored, x, y, z, true);
		}
		if(!ViewDistance.moving(x, y, z))
			return;

		int light = te.getWorld().getCombinedLight(te.getPos().up(4), 0);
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
		RenderPrecipitationUnit.spin(state, fan, light, .3125F, 1.75F, -1.984375F, 0, 0, -1, (te.turn + te.speed * partialTicks / 10) * 360);
		if(te.clientSulfur > 0 && heap != null)
		{
			GlStateManager.pushMatrix();
			GlStateManager.translate(0, (te.clientSulfur / (float)TileSulfuricAcidUnit.HEAP_LEVELS - 1) * HEAP_HEIGHT, 0);
			ModelLists.drawLit(state, heap, light);
			GlStateManager.popMatrix();
		}
		if(lit && drops != null)
		{
			GlStateManager.translate(0, -(te.getWorld().getTotalWorldTime() % DROP_TICKS + partialTicks) / DROP_TICKS / 2, 0);
			ModelLists.drawLit(state, drops, light);
		}
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.BACK);
		GlStateManager.enableLighting();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	/** Its parts may be in sight while the master's chunk section is not. */
	@Override
	public boolean isGlobalRenderer(TileSulfuricAcidUnit te)
	{
		return te.isMaster();
	}
}
