package immersivenuclear.client;

import com.google.common.collect.ImmutableMap;

import immersivenuclear.common.block.TileElectrolyzer;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;

/**
 * The Electrolyzer's glowing bits, drawn by the master only: while the cells run, the signal lamp (element "lamp", on IE's
 * arc furnace texture) and the cells between the copper plates (a soft blue: the emissive layer of electrolyzer_cell_stack);
 * the panels' LEDs as on the Deconversion Unit (21/11/2026, the user's model: red = powered but not running, green =
 * running) and the manometers' faint backlight while it has power (elements named by eletrolisador_preparo_jogo.py).
 * Full bright, but they light nothing around them. The rest is the static blockstate model.
 */
public class RenderElectrolyzer extends TileEntitySpecialRenderer<TileElectrolyzer>
{
	static final GlowLayer GLOW = new GlowLayer("electrolyzer", new String[]{"lamp", "cells", "led_red", "led_green", "gauges"}, ImmutableMap.of(
			"#arc_furnace_active", "immersivenuclear:blocks/arc_furnace_lamp_emissive",
			"#electrolyzer_cell_stack", "immersivenuclear:blocks/electrolyzer_cell_stack_emissive",
			"#red_led", "immersivenuclear:blocks/red_led_emissive", "#metal_multiblock_refinery", "immersivenuclear:blocks/enrichment_led_green_emissive",
			"#metal_multiblock_mixer", "immersivenuclear:blocks/mixer_gauge_glass_emissive"));

	@Override
	public void render(TileElectrolyzer te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		boolean on = te.running(), powered = te.powered();
		// one flag per glowing part (lamp, cells, red LED, green LED, manometers)
		GLOW.render(te.getWorld().getBlockState(te.getPos()), te.getFacing(), te.isMirrored(), x, y, z, on, on, powered && !on, on, powered || on);
	}

	@Override
	public boolean isGlobalRenderer(TileElectrolyzer te)
	{
		return te.isMaster();
	}
}
