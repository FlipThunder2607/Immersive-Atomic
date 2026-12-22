package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.FuelLineStructure.*;

import java.util.LinkedHashMap;
import java.util.Map;

import blusunrize.immersiveengineering.api.Lib;
import blusunrize.immersiveengineering.api.MultiblockHandler;
import blusunrize.immersiveengineering.api.MultiblockHandler.IMultiblock;
import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsAll;
import blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsIE;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration0;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration1;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice0;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice1;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IARawMaterials;
import immersiveatomic.common.block.BlockSheetmetalSlab;
import immersiveatomic.common.block.TileFuelLine;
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

/** Hammer formation of the fuel line machines (see {@link FuelLineStructure}); one instance per machine. */
public class MultiblockFuelLine implements IMultiblock
{
	public static final MultiblockFuelLine RECONVERSION = new MultiblockFuelLine(FuelLineStructure.RECONVERSION, "IA:ReconversionUnit");
	public static final MultiblockFuelLine PELLET_PRESS = new MultiblockFuelLine(FuelLineStructure.PELLET_PRESS, "IA:PelletPress");
	public static final MultiblockFuelLine SINTERING = new MultiblockFuelLine(FuelLineStructure.SINTERING, "IA:SinteringFurnace");
	public static final MultiblockFuelLine ASSEMBLY_STATION = new MultiblockFuelLine(FuelLineStructure.ASSEMBLY_STATION, "IA:ModularAssemblyStation");
	public static final MultiblockFuelLine ACHESON = new MultiblockFuelLine(FuelLineStructure.ACHESON, "IA:AchesonFurnace");
	public static final MultiblockFuelLine[] ALL = {RECONVERSION, PELLET_PRESS, SINTERING, ASSEMBLY_STATION, ACHESON};

	public final FuelLineStructure structure;
	final String uniqueName;

	MultiblockFuelLine(FuelLineStructure structure, String uniqueName)
	{
		this.structure = structure;
		this.uniqueName = uniqueName;
	}

	/** The formed block of this machine. */
	public Block block()
	{
		return IAContent.blockFuelLine[structure.kind()];
	}

	/** The block (as an item) that a structure code stands for. Empty for air. */
	public static ItemStack stackFor(char c)
	{
		switch(c)
		{
			case 's': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_SCAFFOLDING_0.getMeta());
			case 'f': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_FENCE.getMeta());
			case 'R': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.RS_ENGINEERING.getMeta());
			case 'H': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.HEAVY_ENGINEERING.getMeta());
			case 'l': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.LIGHT_ENGINEERING.getMeta());
			case 'G': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.GENERATOR.getMeta());
			case 'r': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.RADIATOR.getMeta());
			case 'b': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			case 'm': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.LEAD.getMeta());
			case 'A': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.ALUMINUM.getMeta());
			case 'C': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.COPPER.getMeta());
			case 'L': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.LEAD.getMeta());
			case 'N': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.NICKEL.getMeta());
			case 'T': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			case 'I': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.IRON.getMeta());
			case 'c': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.COIL_LV.getMeta());
			case 'S': return new ItemStack(IEContent.blockStorage, 1, BlockTypes_MetalsIE.STEEL.getMeta());
			case 'g': return new ItemStack(IEContent.blockStorageSlabs, 1, BlockTypes_MetalsIE.STEEL.getMeta());
			case 'F': return new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.FURNACE_HEATER.getMeta());
			case 'p': return new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.FLUID_PIPE.getMeta());
			case 'u': return new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.FLUID_PUMP.getMeta());
			case 'v': return new ItemStack(IEContent.blockConveyor, 1, 0);
			case 'P': return new ItemStack(IAContent.blockEngineering[0]);
			case 'K': return new ItemStack(IAContent.blockEngineering[2]);
			case 'Y': return new ItemStack(IAContent.blockLeadedGlass);
			default: return ItemStack.EMPTY;
		}
	}

	public static ItemStack stackFor(FuelLineStructure structure, char code)
	{
		if(structure == FuelLineStructure.ACHESON)
			switch(code)
			{
				case 'S': return stackFor('T');
				case 'T': return stackFor('S');
				case 'U': return stackFor('H');
				case 'Q': return new ItemStack(IAContent.blockEngineering[4]);
				case 'L': return new ItemStack(IARawMaterials.reinforcedChromiteBricks);
				case 'm': return new ItemStack(IARawMaterials.reinforcedChromiteBrickSlab);
				case 'K': return new ItemStack(IEContent.blockStoneDecoration, 1, 3);
				default: break;
			}
		return stackFor(code);
	}

	/** The block state a structure code stands for, or null for air. */
	public static IBlockState stateFor(char c)
	{
		return stateFor(null, c);
	}

	private static IBlockState stateFor(FuelLineStructure structure, char c)
	{
		ItemStack stack = stackFor(structure, c);
		if(stack.isEmpty())
			return null;
		return Block.getBlockFromItem(stack.getItem()).getStateFromMeta(stack.getMetadata());
	}

	/** Clockwise quarter turns from the reference orientation (facing NORTH). */
	public static int turns(EnumFacing facing)
	{
		return (facing.getHorizontalIndex() + 2) & 3;
	}

	public static BlockPos toWorld(BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz)
	{
		int[] w = rotate(dx, dz, turns(facing), mirror);
		return trigger.add(w[0], dy, w[1]);
	}

	@Override
	public String getUniqueName()
	{
		return uniqueName;
	}

	@Override
	public boolean isBlockTrigger(IBlockState state)
	{
		return state.getBlock() == IEContent.blockMetalDecoration0 && state.getBlock().getMetaFromState(state) == BlockTypes_MetalDecoration0.RS_ENGINEERING.getMeta();
	}

	@Override
	public boolean createStructure(World world, BlockPos pos, EnumFacing side, EntityPlayer player)
	{
		if(side.getAxis() == EnumFacing.Axis.Y)
			side = player.getHorizontalFacing().getOpposite();
		EnumFacing facing = side.rotateY();
		// the trigger stands on a corner: every turn and both mirrors are tried
		boolean mirror = false, ok = false;
		for(int turn = 0; turn < 4 && !ok; turn++, facing = facing.rotateY())
			for(int m = 0; m < 2 && !ok; m++)
			{
				mirror = m == 1;
				ok = structureCheck(world, pos, facing, mirror);
			}
		if(!ok)
			return false;
		facing = facing.rotateYCCW();
		if(world.isRemote)
			return true;

		ItemStack hammer = player.getHeldItemMainhand().getItem().getToolClasses(player.getHeldItemMainhand()).contains(Lib.TOOL_HAMMER) ? player.getHeldItemMainhand() : player.getHeldItemOffhand();
		if(MultiblockHandler.fireMultiblockFormationEventPost(player, this, pos, hammer).isCanceled())
			return false;

		Block formedBlock = block();
		for(int dy = structure.minDy; dy <= structure.maxDy; dy++)
			for(int dz = MIN_DZ; dz <= structure.maxDz; dz++)
				for(int dx = structure.minDx; dx <= MAX_DX; dx++)
				{
					if(!structure.isPart(dx, dy, dz))
						continue;
					BlockPos partPos = toWorld(pos, facing, mirror, dx, dy, dz);
					// keep the replaced block exactly (slab half, conveyor direction) to put it back on disassembly
					IBlockState original = world.getBlockState(partPos);
					TileEntity originalTile = world.getTileEntity(partPos);
					NBTTagCompound originalNbt = originalTile != null ? originalTile.writeToNBT(new NBTTagCompound()) : null;
					world.removeTileEntity(partPos);
					IBlockState formed = formedBlock.getDefaultState();
					world.setBlockState(partPos, formed);
					TileEntity te = world.getTileEntity(partPos);
					if(te instanceof TileFuelLine)
					{
						TileFuelLine part = (TileFuelLine)te;
						part.setKind(structure.kind());
						part.setPart(dx, dy, dz, facing, mirror);
						part.setOriginal(original, originalNbt);
						world.notifyBlockUpdate(partPos, formed, formed, 3);
					}
				}
		return true;
	}

	boolean structureCheck(World world, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		for(int dy = structure.minDy; dy <= structure.maxDy; dy++)
			for(int dz = MIN_DZ; dz <= structure.maxDz; dz++)
				for(int dx = structure.minDx; dx <= MAX_DX; dx++)
				{
					char c = structure.get(dx, dy, dz);
					if(c == '.')
						continue;
					IBlockState expected = stateFor(structure, c);
					IBlockState actual = world.getBlockState(toWorld(trigger, facing, mirror, dx, dy, dz));
					if(actual.getBlock() != expected.getBlock())
						return false;
					// the conveyor is taken in any direction; slabs as they are (either half)
					if(c != 'v' && !(actual.getBlock() instanceof BlockSheetmetalSlab) && actual.getBlock().getMetaFromState(actual) != expected.getBlock().getMetaFromState(expected))
						return false;
				}
		return true;
	}

	/** Puts the original blocks back, except at {@code broken}; only parts still formed are restored. */
	public void disassemble(World world, BlockPos trigger, EnumFacing facing, boolean mirror, BlockPos broken)
	{
		Block formedBlock = block();
		for(int dy = structure.minDy; dy <= structure.maxDy; dy++)
			for(int dz = MIN_DZ; dz <= structure.maxDz; dz++)
				for(int dx = structure.minDx; dx <= MAX_DX; dx++)
				{
					if(!structure.isPart(dx, dy, dz))
						continue;
					BlockPos partPos = toWorld(trigger, facing, mirror, dx, dy, dz);
					if(structure.get(dx, dy, dz) == 'u' && partPos.getX() == broken.getX() && partPos.getZ() == broken.getZ() && Math.abs(partPos.getY() - broken.getY()) == 1
							&& structure.get(dx, dy + broken.getY() - partPos.getY(), dz) == 'u')
					{
						world.setBlockToAir(partPos);          // the pump's other half goes with the broken one, which drops the pump
						continue;
					}
					if(partPos.equals(broken) || world.getBlockState(partPos).getBlock() != formedBlock)
						continue;
					TileEntity te = world.getTileEntity(partPos);
					IBlockState original = te instanceof TileFuelLine ? ((TileFuelLine)te).getOriginalState() : null;
					NBTTagCompound originalNbt = te instanceof TileFuelLine ? ((TileFuelLine)te).getOriginalNbt() : null;
					if(original == null)
						original = stateFor(structure, structure.get(dx, dy, dz));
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

	ItemStack[][][] manualStructure;

	/** structure[h][l][w]: h = layer from the bottom, l = row (dz), w = column (dx). */
	@Override
	public ItemStack[][][] getStructureManual()
	{
		if(manualStructure == null)
		{
			manualStructure = new ItemStack[structure.maxDy - structure.minDy + 1][structure.maxDz - MIN_DZ + 1][MAX_DX - structure.minDx + 1];
			for(int dy = structure.minDy; dy <= structure.maxDy; dy++)
				for(int dz = MIN_DZ; dz <= structure.maxDz; dz++)
					for(int dx = structure.minDx; dx <= MAX_DX; dx++)
						manualStructure[dy - structure.minDy][dz - MIN_DZ][MAX_DX - dx] = stackFor(structure, structure.get(dx, dy, dz));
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

	IngredientStack[] materials;

	@Override
	public IngredientStack[] getTotalMaterials()
	{
		if(materials == null)
		{
			Map<Character, Integer> counts = new LinkedHashMap<>();
			for(char c : (structure == FuelLineStructure.ACHESON ? "sSlTRULGmKbpuQA" : "sPRHlGrcKbAmCLNTISgFpuvfY").toCharArray())
				counts.put(c, c == 'u' ? structure.count(c) / 2 : structure.count(c));          // one pump fills two blocks
			counts.values().removeIf(v -> v <= 0);
			materials = new IngredientStack[counts.size()];
			int i = 0;
			for(Map.Entry<Character, Integer> e : counts.entrySet())
			{
				ItemStack s = stackFor(structure, e.getKey()).copy();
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
		return structure == FuelLineStructure.RECONVERSION || structure == FuelLineStructure.ACHESON;
	}

	/** The formed machine in IE's manual and the projector's preview, as our 3D item model. */
	@Override
	@SideOnly(Side.CLIENT)
	public void renderFormedStructure()
	{
		ItemStack item = new ItemStack(structure == FuelLineStructure.ACHESON ? IAContent.itemAchesonFurnace : IAContent.itemReconversionUnit);
		immersiveatomic.client.FormedPreview.render(item, MASTER_DX - structure.minDx, structure.masterDy - structure.minDy, MASTER_DZ - MIN_DZ, MAX_DX - structure.minDx + 1);
	}
}
