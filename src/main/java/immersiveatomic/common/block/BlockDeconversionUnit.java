package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.DeconversionUnitStructure;
import immersiveatomic.common.multiblock.MultiblockDeconversionUnit;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Every part of a formed Deconversion Unit (see {@link BlockMachine}). A comparator on the redstone block reads the dust on the filters. */
public class BlockDeconversionUnit extends BlockMachine
{
	public BlockDeconversionUnit()
	{
		super("deconversion_unit", MultiblockDeconversionUnit.instance, IAGuiHandler.DECONVERSION_UNIT, TileDeconversionUnit::new);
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
		TileDeconversionUnit m = te instanceof TileDeconversionUnit && ((TileDeconversionUnit)te).getPort() == DeconversionUnitStructure.PORT_REDSTONE ? ((TileDeconversionUnit)te).getMaster() : null;
		return m == null ? 0 : m.dustSignal();
	}
}
