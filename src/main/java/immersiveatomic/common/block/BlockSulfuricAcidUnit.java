package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockSulfuricAcidUnit;

/** Every part of a formed Sulfuric Acid Unit (see {@link BlockLitMachine}). */
public class BlockSulfuricAcidUnit extends BlockLitMachine
{
	public BlockSulfuricAcidUnit()
	{
		super("sulfuric_acid_unit", MultiblockSulfuricAcidUnit.instance, IAGuiHandler.SULFURIC_ACID_UNIT, TileSulfuricAcidUnit::new);
	}

	@Override
	protected boolean isLit(TileMachinePart part)
	{
		return part instanceof TileSulfuricAcidUnit && ((TileSulfuricAcidUnit)part).burnerLit();
	}
}
