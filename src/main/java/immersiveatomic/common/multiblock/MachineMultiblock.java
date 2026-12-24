package immersiveatomic.common.multiblock;

import java.util.ArrayList;
import java.util.List;

import blusunrize.immersiveengineering.api.Lib;
import blusunrize.immersiveengineering.api.MultiblockHandler;
import blusunrize.immersiveengineering.api.MultiblockHandler.IMultiblock;
import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.TileEntityIESlab;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice0;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * What every machine's hammer formation shares: finding the build in any turn, forming it, taking it apart, and what IE's
 * manual shows of it. A machine gives its {@link MachineStructure}, the block of each code and its formed block and item,
 * and overrides whatever it does differently. It is also the layout its parts ask about themselves.
 */
public abstract class MachineMultiblock implements IMultiblock, TileMachinePart.Layout
{
	public final MachineStructure structure;
	final String uniqueName;

	protected MachineMultiblock(String uniqueName, MachineStructure structure)
	{
		this.uniqueName = uniqueName;
		this.structure = structure;
	}

	/** The block of the formed parts. */
	protected abstract Block block();

	/** The machine's item: only an icon, drawn as the formed machine in the manual. */
	protected abstract Item item();

	/** Required slab half: 0 = lower, 1 = upper, 2 = double, -1 = not a slab. Matches IE's TileEntityIESlab.slabType. */
	protected int slabTypeFor(char c)
	{
		return -1;
	}

	/** IE's fluid pump: one item placed as two blocks. */
	protected boolean isPump(char c)
	{
		ItemStack s = stackFor(c);
		return s.getItem() == Item.getItemFromBlock(IEContent.blockMetalDevice0) && s.getMetadata() == BlockTypes_MetalDevice0.FLUID_PUMP.getMeta();
	}

	/** The upper block of a pump (IE's dummy half). */
	boolean isPumpTop(int dx, int dy, int dz)
	{
		return get(dx, dy, dz) == get(dx, dy - 1, dz) && isPump(get(dx, dy, dz));
	}

	/** The block state a structure code stands for, or null for air. */
	public IBlockState stateFor(char c)
	{
		ItemStack stack = stackFor(c);
		return stack.isEmpty() ? null : Block.getBlockFromItem(stack.getItem()).getStateFromMeta(stack.getMetadata());
	}

	// ---------- the layout of the parts ----------
	@Override
	public char get(int dx, int dy, int dz)
	{
		return structure.get(dx, dy, dz);
	}

	@Override
	public int portAt(int dx, int dy, int dz)
	{
		return structure.portAt(dx, dy, dz);
	}

	@Override
	public int[] portFace(int dx, int dy, int dz)
	{
		return structure.portFace(dx, dy, dz);
	}

	@Override
	public int[] rotate(int dx, int dz, int turns, boolean mirror)
	{
		return MachineStructure.rotate(dx, dz, turns, mirror);
	}

	/** Clockwise quarter turns from the reference orientation (facing NORTH). */
	@Override
	public int turns(EnumFacing facing)
	{
		return (facing.getHorizontalIndex() + 2) & 3;
	}

	/** World position of a template offset, for a structure triggered at {@code trigger}. */
	@Override
	public BlockPos toWorld(BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz)
	{
		int[] w = rotate(dx, dz, turns(facing), mirror);
		return trigger.add(w[0], dy, w[1]);
	}

	@Override
	public int[] master()
	{
		return new int[]{structure.masterDx, structure.masterDy, structure.masterDz};
	}

	// ---------- forming ----------
	@Override
	public String getUniqueName()
	{
		return uniqueName;
	}

	@Override
	public boolean isBlockTrigger(IBlockState state)
	{
		return matches(state, stateFor(get(0, 0, 0)));
	}

	static boolean matches(IBlockState actual, IBlockState expected)
	{
		return actual.getBlock() == expected.getBlock() && actual.getBlock().getMetaFromState(actual) == expected.getBlock().getMetaFromState(expected);
	}

	@Override
	public boolean createStructure(World world, BlockPos pos, EnumFacing side, EntityPlayer player)
	{
		// The trigger sits on the back (dx 0); every turn is tried, the face the hammer hit first
		EnumFacing first = (side.getAxis().isHorizontal() ? side : player.getHorizontalFacing().getOpposite()).rotateY();
		for(int turn = 0; turn < 4; turn++)
		{
			EnumFacing facing = EnumFacing.byHorizontalIndex((first.getHorizontalIndex() + turn) & 3);
			boolean mirror = !structureCheck(world, pos, facing, false);
			if(mirror && !structureCheck(world, pos, facing, true))
				continue;
			// The client only confirms the hammer use; the server places the parts and syncs them
			if(world.isRemote)
				return true;
			if(!allowed(player, pos))
				return false;
			form(world, pos, facing, mirror);
			return true;
		}
		return false;
	}

	/** Server: whether no other mod stops the formation. */
	boolean allowed(EntityPlayer player, BlockPos pos)
	{
		ItemStack held = player.getHeldItemMainhand();
		ItemStack hammer = held.getItem().getToolClasses(held).contains(Lib.TOOL_HAMMER) ? held : player.getHeldItemOffhand();
		return !MultiblockHandler.fireMultiblockFormationEventPost(player, this, pos, hammer).isCanceled();
	}

	boolean structureCheck(World world, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		return structureCheck(world, trigger, facing, mirror, structure.minDz);
	}

	/** Only the rows from {@code fromDz} on: what a machine that grows still lacks. */
	boolean structureCheck(World world, BlockPos trigger, EnumFacing facing, boolean mirror, int fromDz)
	{
		for(int dy = structure.minDy; dy <= structure.maxDy; dy++)
			for(int dz = fromDz; dz <= structure.maxDz; dz++)
				for(int dx = structure.minDx; dx <= structure.maxDx; dx++)
				{
					if(!structure.isPart(dx, dy, dz))
						continue;
					char c = get(dx, dy, dz);
					BlockPos partPos = toWorld(trigger, facing, mirror, dx, dy, dz);
					IBlockState expected = stateFor(c);
					// a part without a block (a cell the model's ladder is climbed in) has to be empty
					if(expected == null ? !world.isAirBlock(partPos) : !matches(world.getBlockState(partPos), expected))
						return false;
					int slab = slabTypeFor(c);
					if(slab >= 0)
					{
						TileEntity te = world.getTileEntity(partPos);
						if(!(te instanceof TileEntityIESlab) || ((TileEntityIESlab)te).slabType != slab)
							return false;
					}
				}
		return true;
	}

	void form(World world, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		form(world, trigger, facing, mirror, structure.minDz);
	}

	/** A part just placed, before it is sent to the clients. */
	protected void placed(TileMachinePart part)
	{
	}

	void form(World world, BlockPos trigger, EnumFacing facing, boolean mirror, int fromDz)
	{
		IBlockState formed = block().getDefaultState();
		for(int dy = structure.minDy; dy <= structure.maxDy; dy++)
			for(int dz = fromDz; dz <= structure.maxDz; dz++)
				for(int dx = structure.minDx; dx <= structure.maxDx; dx++)
				{
					if(!structure.isPart(dx, dy, dz))
						continue;
					BlockPos partPos = toWorld(trigger, facing, mirror, dx, dy, dz);
					// Keep the replaced block exactly (slab half, pump half) to put it back on disassembly; without the
					// removeTileEntity the pumps would break their other half
					IBlockState original = world.getBlockState(partPos);
					TileEntity originalTile = world.getTileEntity(partPos);
					NBTTagCompound originalNbt = originalTile != null ? originalTile.writeToNBT(new NBTTagCompound()) : null;
					world.removeTileEntity(partPos);
					world.setBlockState(partPos, formed);
					TileEntity te = world.getTileEntity(partPos);
					if(te instanceof TileMachinePart)
					{
						TileMachinePart part = (TileMachinePart)te;
						part.setPart(dx, dy, dz, facing, mirror);
						part.setOriginal(original, originalNbt);
						placed(part);
						world.notifyBlockUpdate(partPos, formed, formed, 3);
					}
				}
	}

	// ---------- taking apart ----------
	/**
	 * Puts the original blocks back, except at {@code broken} (the part being removed).
	 * Only parts still formed are restored, so a partly broken structure does not duplicate blocks. When the broken
	 * part is half of a pump, the other half of that pump is cleared too, since the broken half already drops it.
	 */
	public void disassemble(World world, BlockPos trigger, EnumFacing facing, boolean mirror, BlockPos broken)
	{
		for(int dy = structure.minDy; dy <= structure.maxDy; dy++)
			for(int dz = structure.minDz; dz <= structure.maxDz; dz++)
				for(int dx = structure.minDx; dx <= structure.maxDx; dx++)
				{
					if(!structure.isPart(dx, dy, dz))
						continue;
					BlockPos partPos = toWorld(trigger, facing, mirror, dx, dy, dz);
					if(partPos.equals(broken) || world.getBlockState(partPos).getBlock() != block())
						continue;
					TileEntity te = world.getTileEntity(partPos);
					IBlockState original = te instanceof TileMachinePart ? ((TileMachinePart)te).getOriginalState() : null;
					NBTTagCompound originalNbt = te instanceof TileMachinePart ? ((TileMachinePart)te).getOriginalNbt() : null;
					if(original == null)
						original = stateFor(get(dx, dy, dz)) != null ? stateFor(get(dx, dy, dz)) : Blocks.AIR.getDefaultState();
					// A machine formed from an older build may have something else than a pump there: that goes back
					boolean brokenPump = partPos.down().equals(broken) && isPumpTop(dx, dy, dz) || partPos.up().equals(broken) && isPumpTop(dx, dy + 1, dz);
					if(brokenPump && original.getBlock() == stateFor(get(dx, dy, dz)).getBlock())
						world.setBlockState(partPos, Blocks.AIR.getDefaultState());
					else
						restore(world, partPos, original, originalNbt);
				}
	}

	/** Puts a block back with the data it was saved with. */
	public static void restore(World world, BlockPos pos, IBlockState original, NBTTagCompound originalNbt)
	{
		world.setBlockState(pos, original);
		TileEntity restored = originalNbt == null ? null : world.getTileEntity(pos);
		if(restored == null)
			return;
		NBTTagCompound nbt = originalNbt.copy();
		nbt.setInteger("x", pos.getX());
		nbt.setInteger("y", pos.getY());
		nbt.setInteger("z", pos.getZ());
		restored.readFromNBT(nbt);
		restored.markDirty();
		world.notifyBlockUpdate(pos, original, original, 3);
	}

	// ---------- IE's manual ----------
	private ItemStack[][][] manualStructure;

	/** structure[h][l][w]: h = layer from the bottom, l = row (dz), w = column (dx). */
	@Override
	public ItemStack[][][] getStructureManual()
	{
		if(manualStructure == null)
		{
			manualStructure = new ItemStack[structure.maxDy - structure.minDy + 1][structure.maxDz - structure.minDz + 1][structure.maxDx - structure.minDx + 1];
			for(int dy = structure.minDy; dy <= structure.maxDy; dy++)
				for(int dz = structure.minDz; dz <= structure.maxDz; dz++)
					for(int dx = structure.minDx; dx <= structure.maxDx; dx++)
						manualStructure[dy - structure.minDy][dz - structure.minDz][structure.maxDx - dx] = isPumpTop(dx, dy, dz) ? ItemStack.EMPTY : stackFor(get(dx, dy, dz));
		}
		return manualStructure;
	}

	@Override
	public IBlockState getBlockstateFromStack(int index, ItemStack stack)
	{
		if(!stack.isEmpty() && stack.getItem() instanceof ItemBlock)
			return ((ItemBlock)stack.getItem()).getBlock().getStateFromMeta(stack.getItemDamage());
		return null;
	}

	private IngredientStack[] materials;

	/** Every block of the build, in the order they are laid; a pump is one item, a double slab two. */
	@Override
	public IngredientStack[] getTotalMaterials()
	{
		if(materials == null)
		{
			List<ItemStack> totals = new ArrayList<>();
			for(int dy = structure.minDy; dy <= structure.maxDy; dy++)
				for(int dz = structure.minDz; dz <= structure.maxDz; dz++)
					for(int dx = structure.minDx; dx <= structure.maxDx; dx++)
						if(!stackFor(get(dx, dy, dz)).isEmpty() && !isPumpTop(dx, dy, dz))
							add(totals, stackFor(get(dx, dy, dz)), slabTypeFor(get(dx, dy, dz)) == 2 ? 2 : 1);
			materials = totals.stream().map(IngredientStack::new).toArray(IngredientStack[]::new);
		}
		return materials;
	}

	private static void add(List<ItemStack> totals, ItemStack stack, int count)
	{
		for(ItemStack t : totals)
			if(ItemStack.areItemsEqual(t, stack) && ItemStack.areItemStackTagsEqual(t, stack))   // conveyors differ by their tag
			{
				t.grow(count);
				return;
			}
		ItemStack first = stack.copy();
		first.setCount(count);
		totals.add(first);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean overwriteBlockRender(ItemStack stack, int iterator)
	{
		return false;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean canRenderFormedStructure()
	{
		return true;
	}

	/** The formed machine in IE's manual and the projector's preview, as our 3D item model. */
	@Override
	@SideOnly(Side.CLIENT)
	public void renderFormedStructure()
	{
		immersiveatomic.client.FormedPreview.render(new ItemStack(item()), structure.masterDx - structure.minDx, structure.masterDy - structure.minDy,
				structure.masterDz - structure.minDz, structure.maxDx - structure.minDx + 1);
	}
}
