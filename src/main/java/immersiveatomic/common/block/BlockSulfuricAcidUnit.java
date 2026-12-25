package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockSulfuricAcidUnit;

/** Every part of a formed Sulfuric Acid Unit (see {@link BlockMachine}). */
public class BlockSulfuricAcidUnit extends BlockMachine
{
	public BlockSulfuricAcidUnit()
	{
		super("sulfuric_acid_unit", MultiblockSulfuricAcidUnit.instance, IAGuiHandler.SULFURIC_ACID_UNIT, TileSulfuricAcidUnit::new);
	}
}
