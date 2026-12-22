package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockIndustrialDryer;

/** Every part of a formed Industrial Dryer (see {@link BlockLitMachine}). */
public class BlockIndustrialDryer extends BlockLitMachine
{
	public BlockIndustrialDryer()
	{
		super("industrial_dryer", MultiblockIndustrialDryer.instance, IAGuiHandler.INDUSTRIAL_DRYER, TileIndustrialDryer::new);
	}

	@Override
	protected boolean isLit(TileMachinePart part)
	{
		TileIndustrialDryer m = part instanceof TileIndustrialDryer ? ((TileIndustrialDryer)part).getMaster() : null;
		return m != null && m.heatersOn();
	}
}
