package immersiveatomic.common.multiblock;

import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsAll;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration0;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration1;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice1;
import immersiveatomic.common.IAContent;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Hammer formation of the Deconversion Unit (see {@link DeconversionUnitStructure}). */
public class MultiblockDeconversionUnit extends MachineMultiblock
{
	public static final MultiblockDeconversionUnit instance = new MultiblockDeconversionUnit();

	private MultiblockDeconversionUnit()
	{
		super("IA:DeconversionUnit", DeconversionUnitStructure.SHAPE);
	}

	@Override
	protected Block block()
	{
		return IAContent.blockDeconversionUnit;
	}

	@Override
	protected Item item()
	{
		return IAContent.itemDeconversionUnit;
	}

	@Override
	public ItemStack stackFor(char c)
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
			case 'X': return new ItemStack(IAContent.blockEngineering[3]);
			case 'p': return new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.FLUID_PIPE.getMeta());
			case 'P': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.LEAD.getMeta());
			case 'q': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.LEAD.getMeta());
			case 'c': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.COPPER.getMeta());
			case 't': return new ItemStack(IEContent.blockStorageSlabs, 1, blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsIE.STEEL.getMeta());
			case 'h': return new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.FURNACE_HEATER.getMeta());
			case 'f': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_FENCE.getMeta());
			case 'Q': return new ItemStack(IAContent.blockEngineering[4]);
			case 'B': return new ItemStack(IEContent.blockMetalDevice0, 1, blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice0.BARREL.getMeta());
			case 'C': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.COPPER.getMeta());
			default: return ItemStack.EMPTY;
		}
	}

	@Override
	protected int slabTypeFor(char c)
	{
		return c == 'b' || c == 'i' || c == 'q' || c == 'c' || c == 't' ? 0 : -1;
	}

	@Override
	public float getManualScale()
	{
		return 10;
	}
}
