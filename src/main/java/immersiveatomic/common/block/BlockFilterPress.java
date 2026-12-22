package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockFilterPress;

/** Every part of a formed Filter Press (see {@link BlockMachine}). */
public class BlockFilterPress extends BlockMachine
{
	public BlockFilterPress()
	{
		super("filter_press", MultiblockFilterPress.instance, IAGuiHandler.FILTER_PRESS, TileFilterPress::new);
	}
}
