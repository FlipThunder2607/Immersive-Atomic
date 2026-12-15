package immersiveatomic.common.block;

import blusunrize.immersiveengineering.api.Lib;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.multiblock.FuelLineStructure;
import immersiveatomic.common.multiblock.MultiblockFuelLine;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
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
 * Every part of a formed fuel line machine; one block per machine (models/block/obj/&lt;name&gt;*.obj), all with
 * {@link TileFuelLine}. Same properties as {@link BlockChemicalProcessor}, from the tile entity; each part draws its own
 * slice of the model (see {@link MachinePartBlock}).
 */
public class BlockFuelLine extends Block implements MachinePartBlock
{
	/** Set while parts are being put back, so restoring one part does not start another disassembly. */
	static boolean disassembling;

	final int kind;

	public BlockFuelLine(int kind)
	{
		super(Material.IRON);
		this.kind = kind;
		String name = FuelLineStructure.ALL[kind].name;
		setRegistryName(ImmersiveAtomic.MODID, name);
		setTranslationKey(ImmersiveAtomic.MODID + "." + name);
		setHardness(3.0F);
		setResistance(15.0F);
		setSoundType(SoundType.METAL);
		setLightOpacity(0);
		setDefaultState(blockState.getBaseState().withProperty(BlockChemicalProcessor.FACING, EnumFacing.NORTH)
				.withProperty(BlockChemicalProcessor.MASTER, false).withProperty(BlockChemicalProcessor.MIRRORED, false));
	}

	/** The machines with a glass cabin: its panes are drawn in the translucent pass. */
	public boolean hasGlass()
	{
		return kind == FuelLineStructure.RECONVERSION.kind() || kind == FuelLineStructure.PELLET_PRESS.kind();
	}

	/** Which of the family (FuelLineStructure.ALL index). */
	public int kind()
	{
		return kind;
	}

	FuelLineStructure structure()
	{
		return FuelLineStructure.ALL[kind];
	}

	@Override
	protected BlockStateContainer createBlockState()
	{
		return new ExtendedBlockState(this, new IProperty[]{BlockChemicalProcessor.FACING, BlockChemicalProcessor.MASTER, BlockChemicalProcessor.MIRRORED}, new IUnlistedProperty[]{OFFSET});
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
		if(te instanceof TileFuelLine)
		{
			TileFuelLine part = (TileFuelLine)te;
			return state.withProperty(BlockChemicalProcessor.FACING, part.getFacing()).withProperty(BlockChemicalProcessor.MASTER, part.isMaster())
					.withProperty(BlockChemicalProcessor.MIRRORED, part.isMirrored());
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
		if(kind == FuelLineStructure.ACHESON.kind())
			return new TileAchesonFurnace();
		if(kind == FuelLineStructure.PELLET_PRESS.kind())
			return new TilePelletPress();
		return kind == FuelLineStructure.ASSEMBLY_STATION.kind() ? new TileAssemblyStation()
				: kind == FuelLineStructure.RECONVERSION.kind() ? new TileReconversionUnit() : new TileFuelLine(kind);
	}

	@Override
	public void breakBlock(World world, BlockPos pos, IBlockState state)
	{
		TileEntity te = world.getTileEntity(pos);
		if(!disassembling && !world.isRemote && te instanceof TileFuelLine)
		{
			TileFuelLine part = (TileFuelLine)te;
			if(te instanceof TileAssemblyStation)
			{
				TileAssemblyStation master = ((TileAssemblyStation)te).getMaster();
				if(master != null)
					master.dropContents();
			}
			if(te instanceof TileReconversionUnit)
			{
				TileReconversionUnit master = ((TileReconversionUnit)te).getMaster();
				if(master != null)
					master.dropContents();
			}
			if(te instanceof TilePelletPress)
			{
				TilePelletPress master = ((TilePelletPress)te).getMaster();
				if(master != null)
					master.dropContents();
			}
			if(te instanceof TileAchesonFurnace)
			{
				TileAchesonFurnace master = ((TileAchesonFurnace)te).getMaster();
				if(master != null)
					master.dropContents();
			}
			disassembling = true;
			try
			{
				part.multiblock().disassemble(world, part.getTriggerPos(), part.getFacing(), part.isMirrored(), pos);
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
		if(te instanceof TileFuelLine)
			spawnAsEntity(world, pos, ((TileFuelLine)te).getOriginalStack());
	}

	/** The machines that work open their interface (the master's); the Sintering Furnace has none yet. The hammer goes to the tile (the redstone port). */
	@Override
	public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ)
	{
		ItemStack held = player.getHeldItem(hand);
		TileEntity te = world.getTileEntity(pos);
		if(!held.isEmpty() && held.getItem().getToolClasses(held).contains(Lib.TOOL_HAMMER))
		{
			if(te instanceof blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction)
				((blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction)te).hammerUseSide(side, player, hitX, hitY, hitZ);
			return true;
		}
		if(player.isSneaking() || !(te instanceof TileAssemblyStation || te instanceof TileReconversionUnit || te instanceof TilePelletPress || te instanceof TileAchesonFurnace))
			return false;
		TileMachinePart master = ((TileMachinePart)te).master();
		if(master == null)
			return false;
		if(!world.isRemote)
		{
			BlockPos m = master.getPos();
			player.openGui(immersiveatomic.ImmersiveAtomic.instance, te instanceof TileAssemblyStation ? immersiveatomic.common.INGuiHandler.ASSEMBLY_STATION
					: te instanceof TileAchesonFurnace ? immersiveatomic.common.INGuiHandler.ACHESON_FURNACE
					: te instanceof TilePelletPress ? immersiveatomic.common.INGuiHandler.PELLET_PRESS
					: immersiveatomic.common.INGuiHandler.RECONVERSION_UNIT, world, m.getX(), m.getY(), m.getZ());
		}
		return true;
	}

	/** Only the redstone port takes a signal, so redstone dust only bends towards it. */
	@Override
	public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side)
	{
		TileEntity te = world.getTileEntity(pos);
		return te instanceof TileFuelLine && ((TileFuelLine)te).getPort() == FuelLineStructure.PORT_REDSTONE;
	}

	@Override
	public boolean rotateBlock(World world, BlockPos pos, EnumFacing axis)
	{
		return false;
	}

	@Override
	public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player)
	{
		TileEntity te = world.getTileEntity(pos);
		if(te instanceof TileFuelLine)
		{
			ItemStack s = ((TileFuelLine)te).getOriginalStack();
			if(s != null && !s.isEmpty())
				return s;
		}
		return ItemStack.EMPTY;
	}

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

	@Override
	public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		TileEntity te = MachinePartBlock.existingTile(world, pos);
		if(state instanceof IExtendedBlockState && te instanceof TileFuelLine)
			return ((IExtendedBlockState)state).withProperty(OFFSET, pos.subtract(((TileFuelLine)te).getMasterPos()));
		return state;
	}

	@Override
	public boolean isPartAt(EnumFacing facing, boolean mirrored, BlockPos offset)
	{
		int[] t = FuelLineStructure.unrotate(offset.getX(), offset.getZ(), MultiblockFuelLine.turns(facing), mirrored);
		return structure().isPart(FuelLineStructure.MASTER_DX + t[0], FuelLineStructure.MASTER_DY + offset.getY(), FuelLineStructure.MASTER_DZ + t[1]);
	}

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

	@Override
	public boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer)
	{
		return layer == BlockRenderLayer.CUTOUT || (hasGlass() && layer == BlockRenderLayer.TRANSLUCENT);
	}
}
