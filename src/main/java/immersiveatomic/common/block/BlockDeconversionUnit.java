package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockDeconversionUnit;

/** Every part of a formed Deconversion Unit (see {@link BlockMachine}). */
public class BlockDeconversionUnit extends BlockMachine
{
	public BlockDeconversionUnit()
	{
		super("deconversion_unit", MultiblockDeconversionUnit.instance, IAGuiHandler.DECONVERSION_UNIT, TileDeconversionUnit::new);
	}
}
