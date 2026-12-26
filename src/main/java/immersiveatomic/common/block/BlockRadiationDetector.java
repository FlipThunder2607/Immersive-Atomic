package immersiveatomic.common.block;

import javax.annotation.Nullable;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.item.ItemRadiationDetector;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.Rotation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * The field detector left somewhere: lying on a floor, its dial towards whoever put it there, or hung on a wall. It goes on
 * clicking, and its redstone signal follows the needle, 15 at the end of the chosen scale. A click changes the scale, a
 * sneaking click takes it back. It has no item of its own: ItemRadiationDetector places it.
 */
public class BlockRadiationDetector extends Block
{
	/** On a floor, the way the player was looking; on a wall, the wall's face. */
	public static final PropertyDirection FACING = BlockHorizontal.FACING;
	public static final PropertyBool WALL = PropertyBool.create("wall");

	public BlockRadiationDetector()
	{
		super(Material.CIRCUITS);
		setHardness(.5f);
		setSoundType(SoundType.METAL);
		setRegistryName(ImmersiveAtomic.MODID, "radiation_detector");
		setTranslationKey(ImmersiveAtomic.MODID + ".radiation_detector");
	}

	/** Places the detector from the hand, as an ItemBlock does. */
	public static EnumActionResult place(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing side)
	{
		if(world.getBlockState(pos).getBlock().isReplaceable(world, pos))
			side = EnumFacing.UP;
		else
			pos = pos.offset(side);
		if(side == EnumFacing.DOWN)
			return EnumActionResult.FAIL;
		boolean wall = side != EnumFacing.UP;
		IBlockState state = IAContent.blockRadiationDetector.getDefaultState().withProperty(WALL, wall).withProperty(FACING, wall ? side : player.getHorizontalFacing());
		ItemStack stack = player.getHeldItem(hand);
		if(!player.canPlayerEdit(pos, side, stack) || !held(world, pos, state) || !world.mayPlace(state.getBlock(), pos, false, side, player) || !world.setBlockState(pos, state, 11))
			return EnumActionResult.FAIL;
		TileEntity te = world.getTileEntity(pos);
		if(te instanceof TileRadiationDetector)
			((TileRadiationDetector)te).setScale(ItemRadiationDetector.scale(stack));
		if(player instanceof EntityPlayerMP)
			CriteriaTriggers.PLACED_BLOCK.trigger((EntityPlayerMP)player, pos, stack);
		world.playSound(player, pos, SoundType.METAL.getPlaceSound(), SoundCategory.BLOCKS, .6F, 1.2F);
		stack.shrink(1);
		return EnumActionResult.SUCCESS;
	}

	/** Whether the block it lies on or hangs from is there. */
	private static boolean held(World world, BlockPos pos, IBlockState state)
	{
		EnumFacing out = state.getValue(WALL) ? state.getValue(FACING) : EnumFacing.UP;
		return world.isSideSolid(pos.offset(out.getOpposite()), out);
	}

	@Override
	public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from)
	{
		if(!world.isRemote && !held(world, pos, state))
		{
			dropBlockAsItem(world, pos, state, 0);
			world.setBlockToAir(pos);
		}
	}

	@Override
	public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ)
	{
		TileEntity te = world.getTileEntity(pos);
		if(!(te instanceof TileRadiationDetector))
			return false;
		if(world.isRemote)
			return true;
		TileRadiationDetector detector = (TileRadiationDetector)te;
		if(player.isSneaking())
		{
			ItemStack stack = ItemRadiationDetector.withScale(detector.getScale());
			world.setBlockToAir(pos);
			if(player.getHeldItem(hand).isEmpty())
				player.setHeldItem(hand, stack);
			else
				ItemHandlerHelper.giveItemToPlayer(player, stack);
		}
		else
		{
			detector.setScale((detector.getScale() + 1) % ItemRadiationDetector.SCALES.length);
			ItemRadiationDetector.tellScale(player, detector.getScale());
		}
		return true;
	}

	// ---------- redstone ----------

	@Override
	public boolean canProvidePower(IBlockState state)
	{
		return true;
	}

	@Override
	public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side)
	{
		TileEntity te = world.getTileEntity(pos);
		return te instanceof TileRadiationDetector ? ((TileRadiationDetector)te).getSignal() : 0;
	}

	@Override
	public void breakBlock(World world, BlockPos pos, IBlockState state)
	{
		super.breakBlock(world, pos, state);
		world.notifyNeighborsOfStateChange(pos, this, false);
	}

	// ---------- keeping its scale when broken: the block stays until it has dropped ----------

	private static ItemStack stack(@Nullable TileEntity te)
	{
		return ItemRadiationDetector.withScale(te instanceof TileRadiationDetector ? ((TileRadiationDetector)te).getScale() : 0);
	}

	@Override
	public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest)
	{
		return willHarvest || super.removedByPlayer(state, world, pos, player, false);
	}

	@Override
	public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, @Nullable TileEntity te, ItemStack tool)
	{
		super.harvestBlock(world, player, pos, state, te, tool);
		world.setBlockToAir(pos);
	}

	@Override
	public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune)
	{
		drops.add(stack(world.getTileEntity(pos)));
	}

	@Override
	protected boolean canSilkHarvest()
	{
		return false;
	}

	@Override
	public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player)
	{
		return stack(world.getTileEntity(pos));
	}

	// ---------- shape ----------

	private static final AxisAlignedBB[] BOXES = new AxisAlignedBB[8];

	static
	{
		// facing north: 80 x 49 x 22 of a block's 80 units standing, 80 x 51 x 23 on a wall (ferramentas/detectores_obj.py)
		for(EnumFacing f : EnumFacing.HORIZONTALS)
		{
			boolean along = f.getAxis() == EnumFacing.Axis.Z;
			BOXES[f.getHorizontalIndex()] = along ? new AxisAlignedBB(0, 0, .36, 1, .62, .64) : new AxisAlignedBB(.36, 0, 0, .64, .62, 1);
			BOXES[4 + f.getHorizontalIndex()] = along ? new AxisAlignedBB(0, .2, f == EnumFacing.SOUTH ? 0 : .71, 1, .84, f == EnumFacing.SOUTH ? .29 : 1)
					: new AxisAlignedBB(f == EnumFacing.EAST ? 0 : .71, .2, 0, f == EnumFacing.EAST ? .29 : 1, .84, 1);
		}
	}

	@Override
	public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		return BOXES[getMetaFromState(state)];
	}

	@Override
	public boolean isOpaqueCube(IBlockState state)
	{
		return false;
	}

	@Override
	public boolean isFullCube(IBlockState state)
	{
		return false;
	}

	@Override
	public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face)
	{
		return BlockFaceShape.UNDEFINED;
	}

	// ---------- states ----------

	@Override
	protected BlockStateContainer createBlockState()
	{
		return new BlockStateContainer(this, FACING, WALL);
	}

	@Override
	public int getMetaFromState(IBlockState state)
	{
		return state.getValue(FACING).getHorizontalIndex() | (state.getValue(WALL) ? 4 : 0);
	}

	@Override
	public IBlockState getStateFromMeta(int meta)
	{
		return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3)).withProperty(WALL, (meta & 4) != 0);
	}

	/** Structures may turn it; IE's hammer may not (rotateBlock), or it would leave its wall. */
	@Override
	public IBlockState withRotation(IBlockState state, Rotation rotation)
	{
		return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public boolean rotateBlock(World world, BlockPos pos, EnumFacing axis)
	{
		return false;
	}

	@Override
	public boolean hasTileEntity(IBlockState state)
	{
		return true;
	}

	@Override
	public TileEntity createTileEntity(World world, IBlockState state)
	{
		return new TileRadiationDetector();
	}
}
