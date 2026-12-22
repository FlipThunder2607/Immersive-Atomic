package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockHFKiln;

/** Every part of a formed Hydrofluoric Acid Kiln (see {@link BlockLitMachine}). */
public class BlockHFKiln extends BlockLitMachine
{
	public BlockHFKiln()
	{
		super("hf_kiln", MultiblockHFKiln.instance, IAGuiHandler.HF_KILN, TileHFKiln::new);
	}

	@Override
	protected boolean isLit(TileMachinePart part)
	{
		return part instanceof TileHFKiln && ((TileHFKiln)part).heaterLit();
	}
}
