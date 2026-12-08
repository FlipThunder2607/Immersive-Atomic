package immersiveatomic.common.block;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.INFuel;
import immersiveatomic.common.item.ItemPowderDrum;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * The powder drum standing in the world: after the drum of the Reconversion Unit's
 * cabin. This class is the empty one;
 * {@link Filled} keeps its grade and quarters of powder in the 16 states, so a store room full of drums has no tile entity.
 * The items are older than the blocks and stay plain items: they place the drum themselves ({@link #place}).
 */
public class BlockPowderDrum extends Block
{
	static final AxisAlignedBB BOX = new AxisAlignedBB(2 / 16D, 0, 2 / 16D, 14 / 16D, 1, 14 / 16D);

	public BlockPowderDrum(String name)
	{
		super(Material.IRON);
		setHardness(2.5f);
		setResistance(15f);
		setSoundType(SoundType.METAL);
		setHarvestLevel("pickaxe", 1);
		setRegistryName(ImmersiveAtomic.MODID, name);
		setTranslationKey(ImmersiveAtomic.MODID + "." + name);
	}

	/** The drum as an item. */
	public ItemStack stack(IBlockState state)
	{
		return new ItemStack(INFuel.itemPowderDrum);
	}

	/** Places the drum from the hand, as an ItemBlock does. */
	public static EnumActionResult place(IBlockState drum, EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing side)
	{
		if(!world.getBlockState(pos).getBlock().isReplaceable(world, pos))
			pos = pos.offset(side);
		ItemStack stack = player.getHeldItem(hand);
		if(stack.isEmpty() || !player.canPlayerEdit(pos, side, stack) || !world.mayPlace(drum.getBlock(), pos, false, side, player) || !world.setBlockState(pos, drum, 11))
			return EnumActionResult.FAIL;
		if(player instanceof EntityPlayerMP)
			CriteriaTriggers.PLACED_BLOCK.trigger((EntityPlayerMP)player, pos, stack);
		SoundType sound = drum.getBlock().getSoundType(drum, world, pos, player);
		world.playSound(player, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * .8F);
		stack.shrink(1);
		return EnumActionResult.SUCCESS;
	}

	@Override
	public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune)
	{
		drops.add(stack(state));
	}

	@Override
	protected boolean canSilkHarvest()
	{
		return false;
	}

	@Override
	public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player)
	{
		return stack(state);
	}

	@Override
	public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		return BOX;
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
		return face == EnumFacing.DOWN ? BlockFaceShape.CENTER_BIG : BlockFaceShape.UNDEFINED;
	}

	/** The drum with enriched powder: the Reconversion Unit fills it by quarters (4 powder). */
	public static class Filled extends BlockPowderDrum
	{
		public static final PropertyInteger GRADE = PropertyInteger.create("grade", 0, 3), QUARTERS = PropertyInteger.create("quarters", 1, 4);

		public Filled(String name)
		{
			super(name);
		}

		public IBlockState state(int grade, int powder)
		{
			return getDefaultState().withProperty(GRADE, grade).withProperty(QUARTERS, Math.max(1, powder * 4 / ItemPowderDrum.FULL));
		}

		@Override
		public ItemStack stack(IBlockState state)
		{
			return ItemPowderDrum.of(state.getValue(GRADE), state.getValue(QUARTERS) * ItemPowderDrum.FULL / 4);
		}

		@Override
		protected BlockStateContainer createBlockState()
		{
			return new BlockStateContainer(this, GRADE, QUARTERS);
		}

		@Override
		public int getMetaFromState(IBlockState state)
		{
			return state.getValue(GRADE) << 2 | state.getValue(QUARTERS) - 1;
		}

		@Override
		public IBlockState getStateFromMeta(int meta)
		{
			return getDefaultState().withProperty(GRADE, meta >> 2 & 3).withProperty(QUARTERS, (meta & 3) + 1);
		}
	}
}
