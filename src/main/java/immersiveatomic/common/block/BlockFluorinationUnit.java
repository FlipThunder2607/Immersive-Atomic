package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.FluorinationUnitStructure;
import immersiveatomic.common.multiblock.MultiblockFluorinationUnit;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Every part of a formed Fluorination Unit (see {@link BlockMachine}). A comparator on the redstone block reads the fluorine charge. */
public class BlockFluorinationUnit extends BlockRowMachine
{
	public BlockFluorinationUnit()
	{
		super("fluorination_unit", MultiblockFluorinationUnit.instance, IAGuiHandler.FLUORINATION_UNIT, TileFluorinationUnit::new);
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
		TileFluorinationUnit m = te instanceof TileFluorinationUnit && ((TileFluorinationUnit)te).getPort() == FluorinationUnitStructure.PORT_REDSTONE ? ((TileFluorinationUnit)te).getMaster() : null;
		return m == null ? 0 : m.chargeSignal();
	}
}
