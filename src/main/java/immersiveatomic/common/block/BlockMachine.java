package immersiveatomic.common.block;

import java.util.function.Supplier;

import blusunrize.immersiveengineering.api.Lib;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.multiblock.MachineMultiblock;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * What every formed machine's block shares: all its parts are this block, the tile entity says which part each one is, and
 * each draws its own slice of the machine's model. A machine gives its registry name, its {@link MachineMultiblock}, its
 * interface and its tile, and overrides whatever it does differently ({@link BlockLitMachine}: lit faces while it runs).
 */
public abstract class BlockMachine extends Block implements MachinePartBlock
{
	/** All from the tile entity, nothing is stored in meta. */
	public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
	public static final PropertyBool MASTER = PropertyBool.create("master");
	public static final PropertyBool MIRRORED = PropertyBool.create("mirrored");

	/** Set while parts are being put back, so restoring one part does not start another disassembly. */
	static boolean disassembling;

	private final MachineMultiblock multiblock;
	private final int gui;
	private final Supplier<? extends TileMachinePart> tile;

	/** @param gui the interface's id in IAGuiHandler */
	protected BlockMachine(String name, MachineMultiblock multiblock, int gui, Supplier<? extends TileMachinePart> tile)
	{
		super(Material.IRON);
		this.multiblock = multiblock;
		this.gui = gui;
		this.tile = tile;
		setRegistryName(ImmersiveAtomic.MODID, name);
		setTranslationKey(ImmersiveAtomic.MODID + "." + name);
		setHardness(3.0F);
		setResistance(15.0F);
		setSoundType(SoundType.METAL);
		setLightOpacity(0);
		setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(MASTER, false).withProperty(MIRRORED, false));
	}

	/** The build a part belongs to, for a machine that comes in more than one size. */
	protected MachineMultiblock multiblockOf(TileMachinePart part)
	{
		return multiblock;
	}

	@Override
	protected BlockStateContainer createBlockState()
	{
		return new ExtendedBlockState(this, new IProperty[]{FACING, MASTER, MIRRORED}, new IUnlistedProperty[]{OFFSET});
	}

	@Override
	public int getMetaFromState(IBlockState state)
	{
		return 0;
	}

	@Override
	public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		TileEntity te = MachinePartBlock.existingTile(world, pos);
		if(te instanceof TileMachinePart)
		{
			TileMachinePart part = (TileMachinePart)te;
			return state.withProperty(FACING, part.getFacing()).withProperty(MASTER, part.isMaster())
					.withProperty(MIRRORED, part.isMirrored());
		}
		return state;
	}

	@Override
	public boolean hasTileEntity(IBlockState state)
	{
		return true;
	}

	@Override
	public TileEntity createTileEntity(World world, IBlockState state)
	{
		return tile.get();
	}

	@Override
	public void breakBlock(World world, BlockPos pos, IBlockState state)
	{
		TileEntity te = world.getTileEntity(pos);
		if(!disassembling && !world.isRemote && te instanceof TileMachinePart)
		{
			TileMachinePart part = (TileMachinePart)te;
			TileMachinePart master = part.getMaster();
			if(master != null)
				master.dropContents();
			disassembling = true;
			try
			{
				multiblockOf(part).disassemble(world, part.getTriggerPos(), part.getFacing(), part.isMirrored(), pos);
			}
			finally
			{
				disassembling = false;
			}
		}
		super.breakBlock(world, pos, state);
	}

	/** A broken part drops the block it replaced; nothing in creative, as harvestBlock is survival only. */
	@Override
	public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity te, ItemStack stack)
	{
		player.addExhaustion(0.005F);
		if(te instanceof TileMachinePart)
			spawnAsEntity(world, pos, ((TileMachinePart)te).getOriginalStack());
	}

	/** Right click on any part opens the interface of the master, like IE's multiblocks (not while sneaking; the hammer goes to the part, which inverts the redstone port). */
	@Override
	public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ)
	{
		ItemStack held = player.getHeldItem(hand);
		if(!held.isEmpty() && held.getItem().getToolClasses(held).contains(Lib.TOOL_HAMMER))
		{
			// IE's own blocks hand the hammer to their tile (the hammer item does not): the redstone port inverts
			TileEntity tile = world.getTileEntity(pos);
			return tile instanceof IHammerInteraction && ((IHammerInteraction)tile).hammerUseSide(side, player, hitX, hitY, hitZ);
		}
		if(player.isSneaking())
			return false;
		TileEntity te = world.getTileEntity(pos);
		if(!(te instanceof TileMachinePart))
			return false;
		TileMachinePart master = ((TileMachinePart)te).getMaster();
		if(master == null)
			return false;
		if(!world.isRemote)
		{
			BlockPos m = master.getPos();
			player.openGui(ImmersiveAtomic.instance, gui, world, m.getX(), m.getY(), m.getZ());
		}
		return true;
	}

	/** Only the redstone port (the trigger) takes a signal, so redstone dust only bends towards it. */
	@Override
	public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side)
	{
		TileEntity te = world.getTileEntity(pos);
		return te instanceof TileMachinePart && ((TileMachinePart)te).getPort() == multiblock.portAt(0, 0, 0);
	}

	/** The parts are placed by the structure; the hammer (or anything else) must not turn them. */
	@Override
	public boolean rotateBlock(World world, BlockPos pos, EnumFacing axis)
	{
		return false;
	}

	@Override
	public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player)
	{
		// The block the part stands for (the template block it replaced), never the machine's model: the machine items are
		// only icons (JEI, the 3D model) and must not reach an inventory
		net.minecraft.tileentity.TileEntity te = world.getTileEntity(pos);
		if(te instanceof TileMachinePart)
		{
			ItemStack s = ((TileMachinePart)te).getOriginalStack();
			if(s != null && !s.isEmpty())
				return s;
		}
		return ItemStack.EMPTY;
	}

	/** Shaped like the model (MachineBounds): outline, collision and cursor; ports keep the whole block. */
	@Override
	public net.minecraft.util.math.AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		return MachineBounds.outline(world, pos);
	}

	@Override
	public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, net.minecraft.util.math.AxisAlignedBB entityBox,
									  java.util.List<net.minecraft.util.math.AxisAlignedBB> boxes, @javax.annotation.Nullable net.minecraft.entity.Entity entity, boolean isActualState)
	{
		MachineBounds.addCollision(world, pos, entityBox, boxes, entity);
	}

	@Override
	public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, net.minecraft.util.math.Vec3d start, net.minecraft.util.math.Vec3d end)
	{
		return MachineBounds.rayTrace(world, pos, start, end);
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

	/** The model's own ladders, where the player stands as he climbs them: the build has no ladder blocks. */
	@Override
	public boolean isLadder(IBlockState state, IBlockAccess world, BlockPos pos, net.minecraft.entity.EntityLivingBase entity)
	{
		TileEntity te = world.getTileEntity(pos);
		if(!(te instanceof TileMachinePart))
			return false;
		TileMachinePart part = (TileMachinePart)te;
		return multiblock.structure.isLadder(part.dx, part.dy, part.dz);
	}

	/** Which slice of the machine's model this part draws: its offset from the master. */
	@Override
	public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		TileEntity te = MachinePartBlock.existingTile(world, pos);
		if(state instanceof IExtendedBlockState && te instanceof TileMachinePart)
			return ((IExtendedBlockState)state).withProperty(OFFSET, pos.subtract(((TileMachinePart)te).getMasterPos()));
		return state;
	}

	@Override
	public boolean isPartAt(EnumFacing facing, boolean mirrored, BlockPos offset)
	{
		return multiblock.structure.isPartFromMaster(offset.getX(), offset.getY(), offset.getZ(), multiblock.turns(facing), mirrored);
	}

	/** The model's light: the brightest of the spot and its neighbours, so a solid block beside the master does not darken it. */
	@Override
	@SideOnly(Side.CLIENT)
	public int getPackedLightmapCoords(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		return MachineLight.packed(world, pos);
	}

	@Override
	public BlockRenderLayer getRenderLayer()
	{
		return BlockRenderLayer.CUTOUT;
	}
}
