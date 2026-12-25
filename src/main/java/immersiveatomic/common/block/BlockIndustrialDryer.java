package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockIndustrialDryer;

/** Every part of a formed Industrial Dryer (see {@link BlockMachine}). */
public class BlockIndustrialDryer extends BlockMachine
{
	public BlockIndustrialDryer()
	{
		super("industrial_dryer", MultiblockIndustrialDryer.instance, IAGuiHandler.INDUSTRIAL_DRYER, TileIndustrialDryer::new);
	}
}
