package immersiveatomic.common.multiblock;

import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsAll;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration0;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration1;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice0;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice1;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileEnrichmentUnit;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Hammer formation of the Enrichment Unit (see {@link EnrichmentUnitStructure}), one of these per module count. The hammer
 * on the cabinet's redstone engineering forms the machine with every module already there; on a converter of a module
 * built beside a formed machine it adds that module, without taking the machine apart.
 */
public class MultiblockEnrichmentUnit extends MachineMultiblock
{
	private static final MultiblockEnrichmentUnit[] SIZES = new MultiblockEnrichmentUnit[EnrichmentUnitStructure.MAX_MODULES];

	static
	{
		for(int n = 1; n <= SIZES.length; n++)
			SIZES[n - 1] = new MultiblockEnrichmentUnit(n);
	}

	/** One module: the one IE knows, which answers the hammer for every size. */
	public static final MultiblockEnrichmentUnit instance = of(1);

	/** What to build beside the machine to add a module; only the manual shows it, and never formed. */
	public static final MultiblockEnrichmentUnit MODULE = new MultiblockEnrichmentUnit(1, EnrichmentUnitStructure.module())
	{
		@Override
		@SideOnly(Side.CLIENT)
		public boolean canRenderFormedStructure()
		{
			return false;
		}
	};

	private final int modules;

	private MultiblockEnrichmentUnit(int modules)
	{
		this(modules, EnrichmentUnitStructure.shape(modules));
	}

	private MultiblockEnrichmentUnit(int modules, MachineStructure structure)
	{
		super("IA:EnrichmentUnit", structure);
		this.modules = modules;
	}

	public static MultiblockEnrichmentUnit of(int modules)
	{
		return SIZES[modules - 1];
	}

	@Override
	protected Block block()
	{
		return IAContent.blockEnrichmentUnit;
	}

	@Override
	protected Item item()
	{
		return IAContent.itemEnrichmentUnit;
	}

	// ---------- forming and growing ----------
	@Override
	public boolean isBlockTrigger(IBlockState state)
	{
		return super.isBlockTrigger(state) || matches(state, stateFor(EnrichmentUnitStructure.CONVERTER));
	}

	@Override
	public boolean createStructure(World world, BlockPos pos, EnumFacing side, EntityPlayer player)
	{
		if(!super.isBlockTrigger(world.getBlockState(pos)))
			return grow(world, pos, player);
		for(int n = SIZES.length; n > 0; n--)   // the biggest first: each fits inside the next
			if(of(n).createThisSize(world, pos, side, player))
				return true;
		return false;
	}

	private boolean createThisSize(World world, BlockPos pos, EnumFacing side, EntityPlayer player)
	{
		return super.createStructure(world, pos, side, player);
	}

	/** The same converter of a module already formed stands one module's length (or two, or three) towards the machine's head. */
	private static boolean grow(World world, BlockPos pos, EntityPlayer player)
	{
		for(EnumFacing towards : EnumFacing.HORIZONTALS)
			for(int k = 1; k < SIZES.length; k++)
			{
				TileEntity te = world.getTileEntity(pos.offset(towards, k * EnrichmentUnitStructure.MODULE_LENGTH));
				if(te instanceof TileEnrichmentUnit && grow(world, pos, player, (TileEnrichmentUnit)te, k))
					return true;
			}
		return false;
	}

	private static boolean grow(World world, BlockPos pos, EntityPlayer player, TileEnrichmentUnit part, int k)
	{
		BlockPos trigger = part.getTriggerPos();
		EnumFacing facing = part.getFacing();
		boolean mirror = part.isMirrored();
		int[] at = part.offset();
		int dz = at[2] + k * EnrichmentUnitStructure.MODULE_LENGTH, had = part.modules();
		MultiblockEnrichmentUnit now = of(had);
		if(dz <= now.structure.maxDz || !now.toWorld(trigger, facing, mirror, at[0], at[1], dz).equals(pos))
			return false;
		for(int n = SIZES.length; n > had && dz <= of(n).structure.maxDz; n--)
		{
			MultiblockEnrichmentUnit next = of(n);
			if(!next.structureCheck(world, trigger, facing, mirror, now.structure.maxDz + 1))
				continue;
			if(world.isRemote)
				return true;
			if(!next.allowed(player, pos))
				return false;
			next.form(world, trigger, facing, mirror, now.structure.maxDz + 1);
			now.resize(world, trigger, facing, mirror, n);
			return true;
		}
		return false;
	}

	/** Tells every part of this size that the machine now has {@code modules}: each draws the bigger model's slice. */
	private void resize(World world, BlockPos trigger, EnumFacing facing, boolean mirror, int modules)
	{
		for(int dy = structure.minDy; dy <= structure.maxDy; dy++)
			for(int dz = structure.minDz; dz <= structure.maxDz; dz++)
				for(int dx = structure.minDx; dx <= structure.maxDx; dx++)
				{
					TileEntity te = structure.isPart(dx, dy, dz) ? world.getTileEntity(toWorld(trigger, facing, mirror, dx, dy, dz)) : null;
					if(te instanceof TileEnrichmentUnit)
						((TileEnrichmentUnit)te).setModules(modules);
				}
	}

	@Override
	protected void placed(TileMachinePart part)
	{
		((TileEnrichmentUnit)part).setModules(modules);
	}

	/** The block (as an item) that a structure code stands for. Empty for air. */
	@Override
	public ItemStack stackFor(char c)
	{
		switch(c)
		{
			case 's': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_SCAFFOLDING_0.getMeta());
			case 'f': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_FENCE.getMeta());
			case 'l': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.LIGHT_ENGINEERING.getMeta());
			case 'H': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.HEAVY_ENGINEERING.getMeta());
			case 'R': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.RS_ENGINEERING.getMeta());
			case 'G': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.GENERATOR.getMeta());
			case 'P': return new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.FLUID_PUMP.getMeta());
			case 'p': return new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.FLUID_PIPE.getMeta());
			case 'S': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			case 'N': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.NICKEL.getMeta());
			case 'A': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.ALUMINUM.getMeta());
			case 'u': return new ItemStack(IEContent.blockStorageSlabs, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			case 'Q': return new ItemStack(IAContent.blockEngineering[4]);
			default: return ItemStack.EMPTY;
		}
	}

	@Override
	protected int slabTypeFor(char c)
	{
		return c == 'u' ? 1 : -1;
	}

	@Override
	public float getManualScale()
	{
		return 7;
	}
}
