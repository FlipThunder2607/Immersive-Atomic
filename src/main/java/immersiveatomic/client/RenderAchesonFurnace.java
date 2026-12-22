package immersiveatomic.client;

import java.util.Collections;

import com.google.common.collect.ImmutableMap;
import immersiveatomic.common.block.TileAchesonFurnace;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;

/**
 * The Acheson Furnace's changing parts, drawn by the master: the electrodes that are fitted; the glow of the bed and, weaker, of
 * the electrodes, coming up and dying down with the heat; the end panels' LEDs (green running, red powered but stopped) and the
 * gauges' faint light while it has power.
 */
public class RenderAchesonFurnace extends TileEntitySpecialRenderer<TileAchesonFurnace>
{
	static final String[] ELECTRODE_PARTS = {"electrode_left", "electrode_right"};
	static final GlowLayer ELECTRODES = new GlowLayer("acheson_furnace", ELECTRODE_PARTS, Collections.singletonMap("#stone_decoration_coke", null)).ownPlane();
	static final GlowLayer HOT_ELECTRODES = new GlowLayer("acheson_furnace", ELECTRODE_PARTS, ImmutableMap.of("#stone_decoration_coke", "immersiveatomic:blocks/acheson_electrode_hot")).coplanar();
	static final GlowLayer GRAPHITE = bed("grafite"), COKE = bed("coque");
	static final GlowLayer PANELS = new GlowLayer("acheson_furnace", new String[]{"led_red", "led_green", "gauges"}, ImmutableMap.of(
			"#red_led", "immersiveatomic:blocks/red_led_emissive", "#metal_multiblock_refinery", "immersiveatomic:blocks/enrichment_led_green_emissive",
			"#metal_multiblock_mixer", "immersiveatomic:blocks/mixer_gauge_glass_emissive")).offsetPanelFaces();

	private static GlowLayer bed(String material)
	{
		return new GlowLayer("acheson_furnace", new String[]{"hot_bed"}, ImmutableMap.of("#acheson_leito_grafite_quente", "immersiveatomic:blocks/acheson_leito_" + material + "_emissive")).coplanar();
	}

	/** Called from ModelBakeEvent. */
	static void bake()
	{
		for(GlowLayer g : new GlowLayer[]{ELECTRODES, HOT_ELECTRODES, GRAPHITE, COKE, PANELS})
			g.bake();
	}

	@Override
	public void render(TileAchesonFurnace te, double x, double y, double z, float ticks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		boolean left = te.electrodeFitted(true), right = te.electrodeFitted(false), on = te.running(), powered = te.powered();
		IBlockState state = te.getWorld().getBlockState(te.getPos()).getActualState(te.getWorld(), te.getPos());
		if(left || right)
			ELECTRODES.renderLitBy(te.getWorld().getCombinedLight(te.getPos().up(2), 0), state, te.getFacing(), te.isMirrored(), x, y, z, left, right);
		float heat = te.heat();
		if(heat > 0)
		{
			// a slow breathing of the embers, only once they are bright
			float glow = heat * (1 - .04F * heat * (1 + (float)Math.sin((te.getWorld().getTotalWorldTime() % 36000 + ticks) * .11)));
			(te.carbide() ? COKE : GRAPHITE).renderFaded(glow, state, te.getFacing(), te.isMirrored(), x, y, z, true);
			if((left || right) && ViewDistance.moving(x, y, z))
				HOT_ELECTRODES.renderFaded(glow * glow * .8F, state, te.getFacing(), te.isMirrored(), x, y, z, left, right);
		}
		if(powered)
			PANELS.render(state, te.getFacing(), te.isMirrored(), x, y, z, !on, on, true);
	}
}
