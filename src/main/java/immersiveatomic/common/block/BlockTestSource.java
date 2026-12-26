package immersiveatomic.common.block;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAGuiHandler;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A block that radiates as much as its interface says, to try the detectors and the dose. Creative mode only (no recipe): for now the one thing that radiates. */
public class BlockTestSource extends Block
{
	public BlockTestSource()
	{
		super(Material.IRON);
		setHardness(1);
		setSoundType(SoundType.METAL);
		setRegistryName(ImmersiveAtomic.MODID, "test_radiation_source");
		setTranslationKey(ImmersiveAtomic.MODID + ".test_radiation_source");
		setCreativeTab(IAContent.TAB);
	}

	@Override
	public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ)
	{
		if(player.isSneaking())
			return false;
		if(!world.isRemote)
			player.openGui(ImmersiveAtomic.instance, IAGuiHandler.TEST_SOURCE, world, pos.getX(), pos.getY(), pos.getZ());
		return true;
	}

	@Override
	public boolean hasTileEntity(IBlockState state)
	{
		return true;
	}

	@Override
	public TileEntity createTileEntity(World world, IBlockState state)
	{
		return new TileTestSource();
	}
}
