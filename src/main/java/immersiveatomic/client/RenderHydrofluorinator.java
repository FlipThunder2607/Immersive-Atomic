package immersiveatomic.client;

import com.google.common.collect.ImmutableMap;

import immersiveatomic.common.block.TileHydrofluorinator;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.math.BlockPos;

import static immersiveatomic.common.block.TileHydrofluorinator.*;

/**
 * What glows on the Hydrofluorinator, drawn by the master only: the desk's lamps (red stopped, yellow heating, green working), the
 * gauges while it has power, and the heaters' bands as hot as the reactors are, also as they cool. Nothing on it moves: the screws are inside.
 */
public class RenderHydrofluorinator extends TileEntitySpecialRenderer<TileHydrofluorinator>
{
	static final GlowLayer GLOW = new GlowLayer("hydrofluorinator", new String[]{"led_red", "led_yellow", "led_green", "gauges"}, RenderReductionUnit.GLOW.emissive).offsetPanelFaces();
	static final GlowLayer COPPER = new GlowLayer("hydrofluorinator", new String[]{"heater"}, ImmutableMap.of("#hydrofluorinator_sheet", "immersiveatomic:blocks/conversion_coil_heat"));

	static void bake()
	{
		GLOW.bake();
		COPPER.bake();
	}

	@Override
	public void render(TileHydrofluorinator te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster() || !te.clientPowered && te.heatShown <= 0)
			return;
		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
		float heat = te.heatLast + (te.heatShown - te.heatLast) * partialTicks;
		if(heat > 0)
			COPPER.renderFaded(RenderReductionUnit.COPPER_GLOW * heat, state, te.getFacing(), te.isMirrored(), x, y, z, true);
		boolean working = te.clientState == STATE_RUNNING, heating = te.clientState == STATE_HEATING,
				ready = te.clientState == TileHydrofluorinator.STATE_NO_INPUT || te.clientState == TileHydrofluorinator.STATE_OUTPUT_FULL;        // hot, waiting
		if(te.clientPowered)
			GLOW.render(state, te.getFacing(), te.isMirrored(), x, y, z, !working && !heating && !ready, heating || ready, working || ready, true);
	}

	/** Its parts may be in sight while the master's chunk section is not. */
	@Override
	public boolean isGlobalRenderer(TileHydrofluorinator te)
	{
		return te.isMaster();
	}
}
