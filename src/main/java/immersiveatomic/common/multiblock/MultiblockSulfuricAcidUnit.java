package immersiveatomic.common.multiblock;

import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsAll;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration0;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration1;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice0;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice1;
import blusunrize.immersiveengineering.common.blocks.stone.BlockTypes_StoneDecoration;
import immersiveatomic.common.IAContent;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Hammer formation of the Sulfuric Acid Unit (see {@link SulfuricAcidUnitStructure}). */
public class MultiblockSulfuricAcidUnit extends MachineMultiblock
{
	public static final MultiblockSulfuricAcidUnit instance = new MultiblockSulfuricAcidUnit();

	private MultiblockSulfuricAcidUnit()
	{
		super("IA:SulfuricAcidUnit", SulfuricAcidUnitStructure.SHAPE);
	}

	@Override
	protected Block block()
	{
		return IAContent.blockSulfuricAcidUnit;
	}

	@Override
	protected Item item()
	{
		return IAContent.itemSulfuricAcidUnit;
	}

	@Override
	public ItemStack stackFor(char c)
	{
		switch(c)
		{
			case 's': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_SCAFFOLDING_0.getMeta());
			case 'S': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			case 'I': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.IRON.getMeta());
			case 'a': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.ALUMINUM.getMeta());
			case 'c': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.COPPER.getMeta());
			case 'b': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			case 'i': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.IRON.getMeta());
			case 'f': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_FENCE.getMeta());
			case 'H': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.HEAVY_ENGINEERING.getMeta());
			case 'l': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.LIGHT_ENGINEERING.getMeta());
			case 'R': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.RS_ENGINEERING.getMeta());
			case 'G': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.GENERATOR.getMeta());
			case 'r': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.RADIATOR.getMeta());
			case 'K': return new ItemStack(IEContent.blockStoneDecoration, 1, BlockTypes_StoneDecoration.BLASTBRICK_REINFORCED.getMeta());
			case 'k': return new ItemStack(IEContent.blockStoneDecorationSlabs, 1, BlockTypes_StoneDecoration.BLASTBRICK_REINFORCED.getMeta());
			case 'e': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.ALUMINUM.getMeta());
			case 'B': return new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.BARREL.getMeta());
			case 'p': return new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.FLUID_PIPE.getMeta());
			case 'Q': return new ItemStack(IAContent.blockEngineering[4]);
			case 'T': return new ItemStack(IEContent.blockStorage, 1, blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsIE.STEEL.getMeta());
			default: return ItemStack.EMPTY;
		}
	}

	@Override
	protected int slabTypeFor(char c)
	{
		return c == 'b' || c == 'i' || c == 'e' || c == 'k' ? 0 : -1;
	}

	@Override
	public float getManualScale()
	{
		return 10;
	}
}
