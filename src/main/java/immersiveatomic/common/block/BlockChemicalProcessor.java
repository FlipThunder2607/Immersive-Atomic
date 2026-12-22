package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.MultiblockChemicalProcessor;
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

/** Every part of a formed Chemical Processing Unit; machines side by side draw joined (client/JoinedMachineModel). */
public class BlockChemicalProcessor extends BlockMachine
{
	/** Sides where another machine is joined on (TileChemicalProcessor.JOINED_*), for client/JoinedMachineModel. */
	public static final IUnlistedProperty<Integer> JOINED = new Properties.PropertyAdapter<>(PropertyInteger.create("joined", 0, 3));

	public BlockChemicalProcessor()
	{
		super("chemical_processor", MultiblockChemicalProcessor.instance, IAGuiHandler.CHEMICAL_PROCESSOR, TileChemicalProcessor::new);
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
		return extended instanceof IExtendedBlockState && te instanceof TileChemicalProcessor ? ((IExtendedBlockState)extended).withProperty(JOINED, ((TileChemicalProcessor)te).getJoined()) : extended;
	}
}
