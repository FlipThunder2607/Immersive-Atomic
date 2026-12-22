package immersiveatomic.common.block;

import java.util.function.Supplier;

import immersiveatomic.common.multiblock.MachineMultiblock;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;

/** A machine whose blockstate has {@link #ACTIVE}: it draws some faces lit while the machine runs. */
public abstract class BlockLitMachine extends BlockMachine
{
	public static final PropertyBool ACTIVE = PropertyBool.create("active");

	protected BlockLitMachine(String name, MachineMultiblock multiblock, int gui, Supplier<? extends TileMachinePart> tile)
	{
		super(name, multiblock, gui, tile);
		setDefaultState(getDefaultState().withProperty(ACTIVE, false));
	}

	/**
	 * Whether this part's faces are lit now; every part asks, each draws its own slice. The tile may still be another
	 * machine's for a moment on the client, so check it.
	 */
	protected abstract boolean isLit(TileMachinePart part);

	@Override
	protected BlockStateContainer createBlockState()
	{
		return new ExtendedBlockState(this, new IProperty[]{FACING, MASTER, MIRRORED, ACTIVE}, new IUnlistedProperty[]{OFFSET});
	}

	@Override
	public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		TileEntity te = MachinePartBlock.existingTile(world, pos);
		return te instanceof TileMachinePart ? super.getActualState(state, world, pos).withProperty(ACTIVE, isLit((TileMachinePart)te)) : state;
	}
}
