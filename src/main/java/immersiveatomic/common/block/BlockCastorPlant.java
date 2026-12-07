package immersiveatomic.common.block;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.INCrops;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

/**
 * The castor plant (27/11/2026): a perennial bush three blocks tall, drawn with crossed sprites like IE's hemp.
 * Stages: 0 seedling (1 block), 1 young (2), 2 adult (3), 3 green pods, 4 ripe pods. Every block of the plant carries the same stage in
 * its metadata; the part (0 bottom, 1, 2 top) comes from the blocks below. Only the bottom block grows.
 * Ripe pods are picked with a right click on any block of the plant, which goes back to adult. Left ripe too long, the pods burst: the
 * plant goes back to adult and seeds fall around (the castor is invasive). Only the green castor (the user, 27/11: the red one left).
 */
public class BlockCastorPlant extends BlockBush implements IGrowable
{
	public static final PropertyInteger STAGE = PropertyInteger.create("stage", 0, 4);
	public static final PropertyInteger PART = PropertyInteger.create("part", 0, 2);
	/** Chance per random tick of the bottom block: to grow a stage, and for ripe pods to burst. */

	public BlockCastorPlant()
	{
		setRegistryName(ImmersiveAtomic.MODID, "castor_plant");
		setTranslationKey(ImmersiveAtomic.MODID + ".castor_plant");
		setSoundType(SoundType.PLANT);
		setHardness(0.2f);
		setTickRandomly(true);
		setDefaultState(blockState.getBaseState().withProperty(STAGE, 0).withProperty(PART, 0));
	}

	@Override
	protected BlockStateContainer createBlockState()
	{
		return new BlockStateContainer(this, STAGE, PART);
	}

	@Override
	public IBlockState getStateFromMeta(int meta)
	{
		return getDefaultState().withProperty(STAGE, Math.min(4, meta & 7));
	}

	@Override
	public int getMetaFromState(IBlockState state)
	{
		return state.getValue(STAGE);
	}

	/** How many castor blocks are under this one: 0 bottom, 1, 2 top. */
	static int partOf(IBlockAccess world, BlockPos pos)
	{
		int n = 0;
		while(n < 2 && world.getBlockState(pos.down(n + 1)).getBlock() instanceof BlockCastorPlant)
			n++;
		return n;
	}

	@Override
	public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		return state.withProperty(PART, partOf(world, pos));
	}

	static int height(int stage)
	{
		return stage == 0 ? 1 : stage == 1 ? 2 : 3;
	}

	BlockPos bottom(World world, BlockPos pos)
	{
		return pos.down(partOf(world, pos));
	}

	/** Puts the whole plant at a stage: the right height, every block with the same stage. */
	void setStage(World world, BlockPos base, int stage)
	{
		IBlockState s = getDefaultState().withProperty(STAGE, stage);
		int h = height(stage);
		for(int i = 0; i < 3; i++)
		{
			BlockPos p = base.up(i);
			if(i < h)
			{
				if(i == 0 || world.isAirBlock(p) || world.getBlockState(p).getBlock() == this)
					world.setBlockState(p, s, 2);
			}
			else if(world.getBlockState(p).getBlock() == this)
				world.setBlockToAir(p);
		}
	}

	boolean roomAbove(World world, BlockPos base, int stage)
	{
		for(int i = 1; i < height(stage); i++)
		{
			BlockPos p = base.up(i);
			if(!world.isAirBlock(p) && world.getBlockState(p).getBlock() != this)
				return false;
		}
		return true;
	}

	@Override
	public void updateTick(World world, BlockPos pos, IBlockState state, Random rand)
	{
		super.updateTick(world, pos, state, rand);
		if(world.isRemote || partOf(world, pos) != 0 || world.getBlockState(pos).getBlock() != this)
			return;
		int stage = state.getValue(STAGE);
		if(stage == 4)
		{
			if(rand.nextFloat() < immersiveatomic.common.INConfig.crops.castor.burstChance)
				burst(world, pos, rand);
			return;
		}
		if(world.getLightFromNeighbors(pos.up()) >= 9 && rand.nextFloat() < immersiveatomic.common.INConfig.crops.castor.growthChance && roomAbove(world, pos, stage + 1))
			setStage(world, pos, stage + 1);
	}

	/** The ripe pods burst: back to adult, a few seeds thrown around. */
	void burst(World world, BlockPos base, Random rand)
	{
		setStage(world, base, 2);
		int n = 1 + rand.nextInt(3);
		for(int i = 0; i < n; i++)
		{
			EntityItem e = new EntityItem(world, base.getX() + 0.5, base.getY() + 2.5, base.getZ() + 0.5, new ItemStack(INCrops.itemSeeds));
			e.motionX = (rand.nextDouble() - 0.5) * 0.6;
			e.motionZ = (rand.nextDouble() - 0.5) * 0.6;
			e.motionY = 0.25;
			world.spawnEntity(e);
		}
	}

	@Override
	public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side, float hx, float hy, float hz)
	{
		if(state.getValue(STAGE) != 4)
			return false;
		if(!world.isRemote)
		{
			BlockPos base = bottom(world, pos);
			setStage(world, base, 2);
			spawnAsEntity(world, pos, new ItemStack(INCrops.itemPods, 2 + world.rand.nextInt(2)));
			if(world.rand.nextFloat() < 0.25f)
				spawnAsEntity(world, pos, new ItemStack(INCrops.itemSeeds));
		}
		return true;
	}

	/** The upper blocks stand on the plant; the bottom one needs soil and light, like any bush. */
	@Override
	public boolean canBlockStay(World world, BlockPos pos, IBlockState state)
	{
		if(world.getBlockState(pos.down()).getBlock() == this)
			return true;
		return super.canBlockStay(world, pos, state);
	}

	/** Breaking any block takes the whole plant down (the blocks above lose their support and drop nothing). */
	@Override
	public void breakBlock(World world, BlockPos pos, IBlockState state)
	{
		super.breakBlock(world, pos, state);
		BlockPos below = pos.down();
		if(world.getBlockState(below).getBlock() == this)
			world.destroyBlock(below, true);
	}

	@Override
	public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune)
	{
		if(partOf(world, pos) != 0)
			return;
		int stage = state.getValue(STAGE);
		drops.add(new ItemStack(INCrops.itemSeeds, stage >= 2 ? 2 : 1));
		if(stage == 4)
			drops.add(new ItemStack(INCrops.itemPods, 2));
	}

	@Override
	public ItemStack getPickBlock(IBlockState state, net.minecraft.util.math.RayTraceResult target, World world, BlockPos pos, EntityPlayer player)
	{
		return new ItemStack(INCrops.itemSeeds);
	}

	@Override
	public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos)
	{
		return new AxisAlignedBB(0.15, 0, 0.15, 0.85, 1, 0.85);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public BlockRenderLayer getRenderLayer()
	{
		return BlockRenderLayer.CUTOUT;
	}

	// ---------------------------------------------------------------- bone meal: one stage at a time, never past adult

	@Override
	public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient)
	{
		return state.getValue(STAGE) < 2;
	}

	@Override
	public boolean canUseBonemeal(World world, Random rand, BlockPos pos, IBlockState state)
	{
		return true;
	}

	@Override
	public void grow(World world, Random rand, BlockPos pos, IBlockState state)
	{
		BlockPos base = bottom(world, pos);
		int stage = world.getBlockState(base).getValue(STAGE);
		if(stage < 2 && roomAbove(world, base, stage + 1))
			setStage(world, base, stage + 1);
	}
}
