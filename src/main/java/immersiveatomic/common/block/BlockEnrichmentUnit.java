package immersiveatomic.common.block;

import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.multiblock.EnrichmentUnitStructure;
import immersiveatomic.common.multiblock.MachineMultiblock;
import immersiveatomic.common.multiblock.MultiblockEnrichmentUnit;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;

/** Every part of a formed Enrichment Unit (see {@link BlockMachine}); its model depends on how many modules it has. */
public class BlockEnrichmentUnit extends BlockMachine
{
	/** From the tile entity, as the others. */
	public static final PropertyInteger MODULES = PropertyInteger.create("modules", 1, EnrichmentUnitStructure.MAX_MODULES);

	public BlockEnrichmentUnit()
	{
		super("enrichment_unit", MultiblockEnrichmentUnit.instance, IAGuiHandler.ENRICHMENT_UNIT, TileEnrichmentUnit::new);
		setDefaultState(getDefaultState().withProperty(MODULES, 1));
	}

	@Override
	protected BlockStateContainer createBlockState()
	{
		return new ExtendedBlockState(this, new IProperty[]{FACING, MASTER, MIRRORED, MODULES}, new IUnlistedProperty[]{OFFSET});
	}

	@Override
	public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		TileEntity te = MachinePartBlock.existingTile(world, pos);
		IBlockState actual = super.getActualState(state, world, pos);
		return te instanceof TileEnrichmentUnit ? actual.withProperty(MODULES, ((TileEnrichmentUnit)te).modules()) : actual;
	}

	@Override
	protected MachineMultiblock multiblockOf(TileMachinePart part)
	{
		return MultiblockEnrichmentUnit.of(((TileEnrichmentUnit)part).modules());
	}

	/** The parts of a machine of one size, for the slices of that size's model. */
	public static MachinePartBlock partsOf(int modules)
	{
		MultiblockEnrichmentUnit m = MultiblockEnrichmentUnit.of(modules);
		return (EnumFacing facing, boolean mirrored, BlockPos offset) ->
				m.structure.isPartFromMaster(offset.getX(), offset.getY(), offset.getZ(), m.turns(facing), mirrored);
	}
}
