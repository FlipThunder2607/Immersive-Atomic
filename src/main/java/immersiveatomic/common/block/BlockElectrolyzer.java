package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockElectrolyzer;

/** Every part of a formed Electrolyzer (see {@link BlockLitMachine}). */
public class BlockElectrolyzer extends BlockLitMachine
{
	public BlockElectrolyzer()
	{
		super("electrolyzer", MultiblockElectrolyzer.instance, IAGuiHandler.ELECTROLYZER, TileElectrolyzer::new);
	}

	@Override
	protected boolean isLit(TileMachinePart part)
	{
		return part instanceof TileElectrolyzer && ((TileElectrolyzer)part).running();
	}
}
