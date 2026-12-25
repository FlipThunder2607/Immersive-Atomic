package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockNeutralizer;

/** Every part of a formed Neutralizer (see {@link BlockMachine}). */
public class BlockNeutralizer extends BlockMachine
{
	public BlockNeutralizer()
	{
		super("neutralizer", MultiblockNeutralizer.instance, IAGuiHandler.NEUTRALIZER, TileNeutralizer::new);
	}
}
