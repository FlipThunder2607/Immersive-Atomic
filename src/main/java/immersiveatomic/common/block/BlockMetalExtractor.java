package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockMetalExtractor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Every part of a formed Metal Extractor (see {@link BlockMachine}). */
public class BlockMetalExtractor extends BlockMachine
{
	public BlockMetalExtractor()
	{
		super("metal_extractor", MultiblockMetalExtractor.instance, IAGuiHandler.METAL_EXTRACTOR, TileMetalExtractor::new);
	}

	/** A part of the old, smaller extractor stands alone: it only drops what it holds. */
	@Override
	public void breakBlock(World world, BlockPos pos, IBlockState state)
	{
		TileEntity te = world.getTileEntity(pos);
		if(disassembling || world.isRemote || !(te instanceof TileMetalExtractor) || !((TileMetalExtractor)te).legacyLayout)
		{
			super.breakBlock(world, pos, state);
			return;
		}
		if(((TileMetalExtractor)te).hasLegacyInventory())
			((TileMetalExtractor)te).dropContents();
		world.removeTileEntity(pos);
	}

	/** Restoring an obsolete part must not disassemble neighbouring parts using the new footprint. */
	static void restoreOldPart(World world, BlockPos pos, IBlockState restored)
	{
		boolean previous = disassembling;
		disassembling = true;
		try
		{
			world.removeTileEntity(pos);
			world.setBlockState(pos, restored, 3);
		}
		finally
		{
			disassembling = previous;
		}
	}
}
