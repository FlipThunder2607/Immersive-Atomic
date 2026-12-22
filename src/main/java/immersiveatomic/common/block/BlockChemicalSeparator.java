package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockChemicalSeparator;

/** Every part of a formed Chemical Separation Unit (see {@link BlockMachine}). */
public class BlockChemicalSeparator extends BlockMachine
{
	public BlockChemicalSeparator()
	{
		super("chemical_separator", MultiblockChemicalSeparator.instance, IAGuiHandler.CHEMICAL_SEPARATOR, TileChemicalSeparator::new);
	}
}
