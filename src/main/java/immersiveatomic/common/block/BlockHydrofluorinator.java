package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockHydrofluorinator;

/** Every part of a formed Hydrofluorinator (see {@link BlockMachine}). */
public class BlockHydrofluorinator extends BlockRowMachine
{
	public BlockHydrofluorinator()
	{
		super("hydrofluorinator", MultiblockHydrofluorinator.instance, IAGuiHandler.HYDROFLUORINATOR, TileHydrofluorinator::new);
	}
}
