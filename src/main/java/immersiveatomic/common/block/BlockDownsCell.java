package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockDownsCell;

/** Every part of a formed Downs Cell (see {@link BlockMachine}). */
public class BlockDownsCell extends BlockMachine
{
	public BlockDownsCell()
	{
		super("downs_cell", MultiblockDownsCell.instance, IAGuiHandler.DOWNS_CELL, TileDownsCell::new);
	}
}
