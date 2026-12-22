package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockPrecipitationUnit;

/** Every part of a formed Precipitation Unit (see {@link BlockMachine}). */
public class BlockPrecipitationUnit extends BlockMachine
{
	public BlockPrecipitationUnit()
	{
		super("precipitation_unit", MultiblockPrecipitationUnit.instance, IAGuiHandler.PRECIPITATION_UNIT, TilePrecipitationUnit::new);
	}
}
