package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockHFKiln;

/** Every part of a formed Hydrofluoric Acid Kiln (see {@link BlockMachine}). */
public class BlockHFKiln extends BlockMachine
{
	public BlockHFKiln()
	{
		super("hf_kiln", MultiblockHFKiln.instance, IAGuiHandler.HF_KILN, TileHFKiln::new);
	}
}
