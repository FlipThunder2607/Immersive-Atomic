package immersiveatomic.common.block;

import java.util.function.Supplier;

import immersiveatomic.common.multiblock.MachineMultiblock;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;
import net.minecraftforge.common.property.Properties;

/** A block of a machine of the conversion row ({@link TileRowMachine}): its model also knows where the pipe rack goes on into the next machine. */
public class BlockRowMachine extends BlockMachine
{
	public static final IUnlistedProperty<Integer> JOINED = new Properties.PropertyAdapter<>(PropertyInteger.create("joined", 0, 2));

	public BlockRowMachine(String name, MachineMultiblock multiblock, int gui, Supplier<? extends TileMachinePart> tile)
	{
		super(name, multiblock, gui, tile);
	}

	@Override
	protected BlockStateContainer createBlockState()
	{
		return new ExtendedBlockState(this, new IProperty[]{FACING, MASTER, MIRRORED}, new IUnlistedProperty[]{OFFSET, JOINED});
	}

	@Override
	public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		IBlockState extended = super.getExtendedState(state, world, pos);
		TileEntity te = MachinePartBlock.existingTile(world, pos);
		return extended instanceof IExtendedBlockState && te instanceof TileRowMachine ? ((IExtendedBlockState)extended).withProperty(JOINED, ((TileRowMachine)te).joined(world)) : extended;
	}
}
