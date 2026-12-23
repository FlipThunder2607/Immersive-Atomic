package immersiveatomic.client;

import com.google.common.collect.ImmutableMap;

import immersiveatomic.common.block.TileEnrichmentUnit;
import immersiveatomic.common.multiblock.EnrichmentUnitStructure;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.math.MathHelper;

/**
 * The Enrichment Unit's lamps, drawn by the master only. On the panels: red stopped, yellow spinning up, yellow and green
 * at full speed with nothing to process, green processing; the lamps in front of the centrifuges only while it processes,
 * the gauges while it has power. The feed autoclave's copper heater glows
 * faintly while it processes, the motors' coils on the centrifuges with their speed. The parts come from the
 * biggest model: a module stands at the same distance from the master in every size.
 */
public class RenderEnrichmentUnit extends TileEntitySpecialRenderer<TileEnrichmentUnit>
{
	static final int KINDS = 5;
	static final GlowLayer GLOW = new GlowLayer("enrichment_unit_4", parts(), ImmutableMap.of(
			"#enrichment_unit_red_led", "immersiveatomic:blocks/red_led_emissive", "#enrichment_unit_yellow_led", "immersiveatomic:blocks/yellow_led_emissive", "#metal_multiblock_refinery", "immersiveatomic:blocks/enrichment_led_green_emissive",
			"#metal_multiblock_mixer", "immersiveatomic:blocks/mixer_gauge_glass_emissive")).offsetPanelFaces();
	/** The heater and each module's coils, over their own copper: how much of the glow shows when hot, and the ticks to heat up or cool down. */
	static final GlowLayer COPPER = new GlowLayer("enrichment_unit_4", new String[]{"heater_1", "coils_1", "coils_2", "coils_3", "coils_4"}, ImmutableMap.of("#enrichment_unit_4", "immersiveatomic:blocks/conversion_coil_heat"));
	static final float COPPER_GLOW = 0.17F, HEATER_TICKS = 100;
	private static final boolean[] LIT = new boolean[KINDS * EnrichmentUnitStructure.MAX_MODULES];

	private static String[] parts()
	{
		String[] p = new String[KINDS * EnrichmentUnitStructure.MAX_MODULES];
		for(int n = 0; n < EnrichmentUnitStructure.MAX_MODULES; n++)
		{
			p[n * KINDS] = "led_red_" + (n + 1);
			p[n * KINDS + 1] = "led_yellow_" + (n + 1);
			p[n * KINDS + 2] = "led_green_" + (n + 1);
			p[n * KINDS + 3] = "led_front_" + (n + 1);
			p[n * KINDS + 4] = "gauges_" + (n + 1);
		}
		return p;
	}

	@Override
	public void render(TileEnrichmentUnit te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		boolean working = te.clientState == TileEnrichmentUnit.STATE_RUNNING;
		float now = te.getWorld().getTotalWorldTime() + partialTicks, step = te.heatAt == 0 ? 1 : (now - te.heatAt) / HEATER_TICKS;          // just loaded: no warm-up
		te.heat = MathHelper.clamp(te.heat + (working ? step : -step), 0, 1);
		te.heatAt = now;
		if(te.heat > 0)
			COPPER.renderFaded(COPPER_GLOW * te.heat, te.getWorld().getBlockState(te.getPos()), te.getFacing(), te.isMirrored(), x, y, z, true);
		if(te.clientSpin > 0)
			COPPER.renderFaded(COPPER_GLOW * te.clientSpin, te.getWorld().getBlockState(te.getPos()), te.getFacing(), te.isMirrored(), x, y, z, false, true, te.modules() > 1, te.modules() > 2, te.modules() > 3);
		if(!te.clientPowered && !working)
			return;
		boolean spinning = te.clientState == TileEnrichmentUnit.STATE_SPINNING_UP;
		boolean ready = te.clientSpin == 1 && (te.clientState == TileEnrichmentUnit.STATE_NO_INPUT || te.clientState == TileEnrichmentUnit.STATE_OUTPUT_FULL);
		boolean[] lit = {!working && !spinning && !ready, spinning || ready, working || ready, working, true};
		for(int i = 0; i < LIT.length; i++)
			LIT[i] = i / KINDS < te.modules() && lit[i % KINDS];
		GLOW.render(te.getWorld().getBlockState(te.getPos()), te.getFacing(), te.isMirrored(), x, y, z, LIT);
	}

	/** Its lamps may be in sight while the master's chunk section is not. */
	@Override
	public boolean isGlobalRenderer(TileEnrichmentUnit te)
	{
		return te.isMaster();
	}
}
