package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockDistiller;

/** Every part of a formed Distiller (see {@link BlockMachine}). */
public class BlockDistiller extends BlockMachine
{
	public BlockDistiller()
	{
		super("distiller", MultiblockDistiller.instance, IAGuiHandler.DISTILLER, TileDistiller::new);
	}
}
