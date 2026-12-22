package immersiveatomic.client;

import java.util.HashMap;
import java.util.Map;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileSulfuricAcidUnit;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;

/**
 * The Sulfuric Acid Unit's glowing parts (drawn by the master only), full bright so they shine in the dark: while it
 * runs, the blue flame in the burner's sight window and the firebox's glow behind it (their textures glow whole; the
 * static model draws the dark firebox, burner_glow_off, and no flame) and a faint heat over the sulfur melter's copper
 * steam jacket (as the Conversion Unit's coils); the manometers' faint backlight while it has power (only their glass,
 * the needle stays dark). On the panel, the two LEDs (red: power
 * but not running, green: running). The converter's three catalyst beds light up one after another in each cycle, and the
 * absorption tower's window shows the acid tank's level (07/12/2026). Over the flame, the burner's dark wired sight glass:
 * translucent, so the static model (cutout) leaves it to GLASS, drawn after the glow and blended, in the world's light. Everything else is the static blockstate model.
 */
public class RenderSulfuricAcidUnit extends TileEntitySpecialRenderer<TileSulfuricAcidUnit>
{
	static final GlowLayer GLOW, FIRE;
	static final GlowLayer BEDS = new GlowLayer("sulfuric_acid_unit", new String[]{"bed1", "bed2", "bed3"},
			com.google.common.collect.ImmutableMap.of("#converter_bed_lit", "immersiveatomic:blocks/converter_bed_lit")).ownPlane();
	/** Blockbench X -0.38..2.98, Y 4..12, Z 4.2..7.58 -> blocks ((Z - 5) / 2, Y / 2 - 1, (11 - X) / 2). */
	static final LevelWindow LEVEL = new LevelWindow(-0.4F, 1.29F, 4.01F, 5.69F, 1.01F, 4.98F);
	static final GlowLayer GLASS = new GlowLayer("sulfuric_acid_unit", new String[]{"glass"},
			com.google.common.collect.ImmutableMap.of("#burner_sight_glass", "immersiveatomic:blocks/burner_sight_glass")).ownPlane();

	static
	{
		Map<String, String> emissive = new HashMap<>();
		emissive.put("#sheetmetal_copper", "immersiveatomic:blocks/conversion_coil_heat");
		emissive.put("#metal_multiblock_mixer", "immersiveatomic:blocks/mixer_gauge_glass_emissive");
		emissive.put("#red_led", "immersiveatomic:blocks/red_led_emissive");
		emissive.put("#metal_multiblock_refinery", "immersiveatomic:blocks/enrichment_led_green_emissive");
		GLOW = new GlowLayer("sulfuric_acid_unit", new String[]{"coil", "gauges", "led_red", "led_green"}, emissive);
		Map<String, String> fire = new HashMap<>();
		fire.put("#burner_flame", null);
		fire.put("#burner_firebox_glow", null);
		// the flame and the firebox's lit lining are planes of their own (bb2obj overlays, not in the static model, which
		// keeps the cold firebrick 0.01 behind them): no pull towards the eye (with it their light showed along the edges of
		// the parts in front; drawn on the static walls' own plane, they flickered: the user 14/11)
		FIRE = new GlowLayer("sulfuric_acid_unit", new String[]{"flame", "flameglow"}, fire).ownPlane();
	}

	@Override
	public void render(TileSulfuricAcidUnit te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		boolean lit = te.burnerLit(), powered = te.powered();
		FIRE.render(te.getWorld().getBlockState(te.getPos()), te.getFacing(), te.isMirrored(), x, y, z, lit, lit);
		GLOW.render(te.getWorld().getBlockState(te.getPos()), te.getFacing(), te.isMirrored(), x, y, z, lit, powered || lit, powered && !lit, lit);
		if(te.bedTicks > 0)
		{
			float phase = (te.bedTicks - 1 + partialTicks) / TileSulfuricAcidUnit.CYCLE_TICKS;
			for(int i = 0; i < 3; i++)
			{
				// each bed heats up in its turn; all three cool as the cycle ends
				float heat = Math.min(1, Math.min((phase - i * 0.28F) * 6, (1 - phase) * 10));
				if(heat > 0.02F)
					BEDS.renderFaded(heat, te.getWorld().getBlockState(te.getPos()), te.getFacing(), te.isMirrored(), x, y, z, i == 0, i == 1, i == 2);
			}
		}
		if(ViewDistance.moving(x, y, z))
			LEVEL.render(IAContent.fluidSulfuricAcid, te.lastLevel + (te.shownLevel - te.lastLevel) * partialTicks, te.getWorld().getCombinedLight(te.getPos(), 0), te.getFacing(), te.isMirrored(), x, y, z);
		GLASS.renderLitBy(te.getWorld().getCombinedLight(te.getPos(), 0), te.getWorld().getBlockState(te.getPos()), te.getFacing(), te.isMirrored(), x, y, z, true);
	}

	@Override
	public boolean isGlobalRenderer(TileSulfuricAcidUnit te)
	{
		return te.isMaster();
	}
}
