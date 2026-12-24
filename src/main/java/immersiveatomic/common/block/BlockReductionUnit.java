package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockReductionUnit;
import immersiveatomic.common.multiblock.ReductionUnitStructure;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Every part of a formed Reduction Unit (see {@link BlockMachine}). A comparator on the redstone block reads the hopper. */
public class BlockReductionUnit extends BlockRowMachine
{
	public BlockReductionUnit()
	{
		super("reduction_unit", MultiblockReductionUnit.instance, IAGuiHandler.REDUCTION_UNIT, TileReductionUnit::new);
	}

	@Override
	public boolean hasComparatorInputOverride(IBlockState state)
	{
		return true;
	}

	@Override
	public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos)
	{
		TileEntity te = world.getTileEntity(pos);
		TileReductionUnit m = te instanceof TileReductionUnit && ((TileReductionUnit)te).getPort() == ReductionUnitStructure.PORT_REDSTONE ? ((TileReductionUnit)te).getMaster() : null;
		return m == null ? 0 : m.hopperSignal();
	}
}
