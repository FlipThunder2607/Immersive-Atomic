package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.DeconversionUnitStructure.*;

import java.util.LinkedHashMap;
import java.util.Map;

import blusunrize.immersiveengineering.api.Lib;
import blusunrize.immersiveengineering.api.MultiblockHandler;
import blusunrize.immersiveengineering.api.MultiblockHandler.IMultiblock;
import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsAll;
import blusunrize.immersiveengineering.common.blocks.TileEntityIESlab;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration0;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration1;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice1;
import immersiveatomic.common.INContent;
import immersiveatomic.common.block.TileDeconversionUnit;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Hammer formation of the Deconversion Unit (see {@link DeconversionUnitStructure}). */
public class MultiblockDeconversionUnit implements IMultiblock
{
	public static final MultiblockDeconversionUnit instance = new MultiblockDeconversionUnit();

	/** The block (as an item) that a structure code stands for. Empty for air. */
	public static ItemStack stackFor(char c)
	{
		switch(c)
		{
			case 's': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_SCAFFOLDING_0.getMeta());
			case 'S': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			case 'I': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.IRON.getMeta());
			case 'b': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			case 'i': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.IRON.getMeta());
			case 'T': return new ItemStack(IEContent.blockStorage, 1, blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsIE.STEEL.getMeta());
			case 'L': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.COIL_LV.getMeta());
			case 'l': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.LIGHT_ENGINEERING.getMeta());
			case 'G': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.GENERATOR.getMeta());
			case 'H': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.HEAVY_ENGINEERING.getMeta());
			case 'R': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.RS_ENGINEERING.getMeta());
			case 'X': return new ItemStack(INContent.blockEngineering[3]);
			case 'p': return new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.FLUID_PIPE.getMeta());
			case 'P': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.LEAD.getMeta());
			case 'q': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.LEAD.getMeta());
			case 'c': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.COPPER.getMeta());
			case 't': return new ItemStack(IEContent.blockStorageSlabs, 1, blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsIE.STEEL.getMeta());
			case 'h': return new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.FURNACE_HEATER.getMeta());
			case 'f': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_FENCE.getMeta());
			case 'Q': return new ItemStack(INContent.blockEngineering[4]);
			case 'B': return new ItemStack(IEContent.blockMetalDevice0, 1, blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice0.BARREL.getMeta());
			case 'C': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.COPPER.getMeta());
			default: return ItemStack.EMPTY;
		}
	}

	/** Required slab half: 0 = lower, -1 = not a slab. Matches IE's TileEntityIESlab.slabType. */
	static int slabTypeFor(char c)
	{
		return c == 'b' || c == 'i' || c == 'q' || c == 'c' || c == 't' ? 0 : -1;
	}

	/** The block state a structure code stands for, or null for air. */
	public static IBlockState stateFor(char c)
	{
		ItemStack stack = stackFor(c);
		if(stack.isEmpty())
			return null;
		return Block.getBlockFromItem(stack.getItem()).getStateFromMeta(stack.getMetadata());
	}

	/** Clockwise quarter turns from the reference orientation (facing NORTH). */
	public static int turns(EnumFacing facing)
	{
		return (facing.getHorizontalIndex() + 2) & 3;
	}

	/** World position of a template offset, for a structure triggered at {@code trigger}. */
	public static BlockPos toWorld(BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz)
	{
		int[] w = rotate(dx, dz, turns(facing), mirror);
		return trigger.add(w[0], dy, w[1]);
	}

	@Override
	public String getUniqueName()
	{
		return "IN:DeconversionUnit";
	}

	@Override
	public boolean isBlockTrigger(IBlockState state)
	{
		return state.getBlock() == IEContent.blockMetalDecoration0 && state.getBlock().getMetaFromState(state) == BlockTypes_MetalDecoration0.RS_ENGINEERING.getMeta();
	}

	@Override
	public boolean createStructure(World world, BlockPos pos, EnumFacing side, EntityPlayer player)
	{
		// The trigger is at the back (its EAST face in the reference orientation); every turn and mirror is tried
		if(side.getAxis() == EnumFacing.Axis.Y)
			side = player.getHorizontalFacing().getOpposite();
		EnumFacing facing = side.rotateY();

		boolean mirror = false, ok = false;
		for(int turn = 0; turn < 4 && !ok; turn++, facing = facing.rotateY())
			for(int m = 0; m < 2 && !ok; m++)
			{
				mirror = m == 1;
				ok = structureCheck(world, pos, facing, mirror);
			}
		if(!ok)
			return false;
		// The loop turned once more after the match
		facing = facing.rotateYCCW();
		// The client only confirms the hammer use; the server places the parts and syncs them
		if(world.isRemote)
			return true;

		ItemStack hammer = player.getHeldItemMainhand().getItem().getToolClasses(player.getHeldItemMainhand()).contains(Lib.TOOL_HAMMER) ? player.getHeldItemMainhand() : player.getHeldItemOffhand();
		if(MultiblockHandler.fireMultiblockFormationEventPost(player, this, pos, hammer).isCanceled())
			return false;

		for(int dy = MIN_DY; dy <= MAX_DY; dy++)
			for(int dz = MIN_DZ; dz <= MAX_DZ; dz++)
				for(int dx = MIN_DX; dx <= MAX_DX; dx++)
				{
					if(!isPart(dx, dy, dz))
						continue;
					BlockPos partPos = toWorld(pos, facing, mirror, dx, dy, dz);
					// Keep the replaced block exactly (slab half, barrel contents) to put it back on disassembly
					IBlockState original = world.getBlockState(partPos);
					TileEntity originalTile = world.getTileEntity(partPos);
					NBTTagCompound originalNbt = originalTile != null ? originalTile.writeToNBT(new NBTTagCompound()) : null;
					world.removeTileEntity(partPos);
					IBlockState formed = INContent.blockDeconversionUnit.getDefaultState();
					world.setBlockState(partPos, formed);
					TileEntity te = world.getTileEntity(partPos);
					if(te instanceof TileDeconversionUnit)
					{
						TileDeconversionUnit part = (TileDeconversionUnit)te;
						part.setPart(dx, dy, dz, facing, mirror);
						part.setOriginal(original, originalNbt);
						world.notifyBlockUpdate(partPos, formed, formed, 3);
					}
				}
		return true;
	}

	boolean structureCheck(World world, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		for(int dy = MIN_DY; dy <= MAX_DY; dy++)
			for(int dz = MIN_DZ; dz <= MAX_DZ; dz++)
				for(int dx = MIN_DX; dx <= MAX_DX; dx++)
				{
					char c = get(dx, dy, dz);
					if(c == '.')
						continue;
					IBlockState expected = stateFor(c);
					BlockPos partPos = toWorld(trigger, facing, mirror, dx, dy, dz);
					IBlockState actual = world.getBlockState(partPos);
					if(actual.getBlock() != expected.getBlock() || actual.getBlock().getMetaFromState(actual) != expected.getBlock().getMetaFromState(expected))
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

	/**
	 * Puts the original blocks back, except at {@code broken} (the part being removed).
	 * Only parts still formed are restored, so a partly broken structure does not duplicate blocks.
	 */
	public static void disassemble(World world, BlockPos trigger, EnumFacing facing, boolean mirror, BlockPos broken)
	{
		for(int dy = MIN_DY; dy <= MAX_DY; dy++)
			for(int dz = MIN_DZ; dz <= MAX_DZ; dz++)
				for(int dx = MIN_DX; dx <= MAX_DX; dx++)
				{
					if(!isPart(dx, dy, dz))
						continue;
					BlockPos partPos = toWorld(trigger, facing, mirror, dx, dy, dz);
					if(partPos.equals(broken) || world.getBlockState(partPos).getBlock() != INContent.blockDeconversionUnit)
						continue;
					TileEntity te = world.getTileEntity(partPos);
					IBlockState original = te instanceof TileDeconversionUnit ? ((TileDeconversionUnit)te).getOriginalState() : null;
					NBTTagCompound originalNbt = te instanceof TileDeconversionUnit ? ((TileDeconversionUnit)te).getOriginalNbt() : null;
					if(original == null)
						original = stateFor(get(dx, dy, dz));
					world.setBlockState(partPos, original);
					if(originalNbt != null)
					{
						TileEntity restored = world.getTileEntity(partPos);
						if(restored != null)
						{
							NBTTagCompound nbt = originalNbt.copy();
							nbt.setInteger("x", partPos.getX());
							nbt.setInteger("y", partPos.getY());
							nbt.setInteger("z", partPos.getZ());
							restored.readFromNBT(nbt);
							restored.markDirty();
							world.notifyBlockUpdate(partPos, original, original, 3);
						}
					}
				}
	}

	static ItemStack[][][] manualStructure;

	/** structure[h][l][w]: h = layer from the bottom, l = row (dz), w = column (dx). */
	@Override
	public ItemStack[][][] getStructureManual()
	{
		if(manualStructure == null)
		{
			manualStructure = new ItemStack[MAX_DY - MIN_DY + 1][MAX_DZ - MIN_DZ + 1][MAX_DX - MIN_DX + 1];
			for(int dy = MIN_DY; dy <= MAX_DY; dy++)
				for(int dz = MIN_DZ; dz <= MAX_DZ; dz++)
					for(int dx = MIN_DX; dx <= MAX_DX; dx++)
						manualStructure[dy - MIN_DY][dz - MIN_DZ][MAX_DX - dx] = stackFor(get(dx, dy, dz));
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

	static IngredientStack[] materials;

	@Override
	public IngredientStack[] getTotalMaterials()
	{
		if(materials == null)
		{
			Map<Character, Integer> counts = new LinkedHashMap<>();
			counts.put('S', count('S'));
			counts.put('I', count('I'));
			counts.put('s', count('s'));
			counts.put('b', count('b'));
			counts.put('i', count('i'));
			counts.put('T', count('T'));
			counts.put('L', count('L'));
			counts.put('H', count('H'));
			counts.put('X', count('X'));
			counts.put('l', count('l'));
			counts.put('G', count('G'));
			counts.put('p', count('p'));
			counts.put('R', count('R'));
			counts.put('Q', count('Q'));
			counts.put('B', count('B'));
			counts.put('C', count('C'));
			counts.put('P', count('P'));
			counts.put('q', count('q'));
			counts.put('c', count('c'));
			counts.put('t', count('t'));
			counts.put('h', count('h'));
			counts.put('f', count('f'));
			counts.values().removeIf(v -> v <= 0);  // codes the build no longer uses
			materials = new IngredientStack[counts.size()];
			int i = 0;
			for(Map.Entry<Character, Integer> e : counts.entrySet())
			{
				ItemStack s = stackFor(e.getKey()).copy();
				s.setCount(e.getValue());
				materials[i++] = new IngredientStack(s);
			}
		}
		return materials;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean overwriteBlockRender(ItemStack stack, int iterator)
	{
		return false;
	}

	@Override
	public float getManualScale()
	{
		return 10;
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
		immersiveatomic.client.FormedPreview.render(new ItemStack(INContent.itemDeconversionUnit), MASTER_DX - MIN_DX, MASTER_DY - MIN_DY, MASTER_DZ - MIN_DZ, MAX_DX - MIN_DX + 1);
	}
}
