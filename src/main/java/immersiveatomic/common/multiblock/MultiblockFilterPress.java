package immersiveatomic.common.multiblock;

import blusunrize.immersiveengineering.ImmersiveEngineering;
import blusunrize.immersiveengineering.api.tool.ConveyorHandler;
import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsAll;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration0;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration1;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice0;
import immersiveatomic.common.IAContent;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Hammer formation of the Filtration Unit (see {@link FilterPressStructure}). */
public class MultiblockFilterPress extends MachineMultiblock
{
	public static final MultiblockFilterPress instance = new MultiblockFilterPress();

	private MultiblockFilterPress()
	{
		super("IA:FilterPress", FilterPressStructure.SHAPE);
	}

	@Override
	protected Block block()
	{
		return IAContent.blockFilterPress;
	}

	@Override
	protected Item item()
	{
		return IAContent.itemFilterPress;
	}

	@Override
	public ItemStack stackFor(char c)
	{
		switch(c)
		{
			case 'l': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.LIGHT_ENGINEERING.getMeta());
			case 's': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_SCAFFOLDING_0.getMeta());
			case 'H': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.HEAVY_ENGINEERING.getMeta());
			case 'a': return new ItemStack(IEContent.blockMetalDecorationSlabs1, 1, BlockTypes_MetalDecoration1.STEEL_SCAFFOLDING_0.getMeta());
			case 'S': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			case 'b': return new ItemStack(IEContent.blockSheetmetalSlabs, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			case 'I': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.IRON.getMeta());
			case 'T': return new ItemStack(IEContent.blockStorage, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			// With the conveyor type in its NBT, like IE's own multiblocks: without it the item (manual, projector) has no model
			case 'C': return ConveyorHandler.getConveyorStack(ImmersiveEngineering.MODID + ":conveyor");
			case 'B': return new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.BARREL.getMeta());
			case 'P': return new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.FLUID_PUMP.getMeta());
			case 'G': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.GENERATOR.getMeta());
			case 'F': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_FENCE.getMeta());
			case 'R': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.RS_ENGINEERING.getMeta());
			case 'Q': return new ItemStack(IAContent.blockEngineering[4]);
			case 'X': return new ItemStack(IAContent.blockEngineering[3]);
			case 'p': return new ItemStack(IEContent.blockMetalDevice1, 1, blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice1.FLUID_PIPE.getMeta());
			default: return ItemStack.EMPTY;
		}
	}

	@Override
	protected int slabTypeFor(char c)
	{
		return c == 'b' || c == 'a' ? 0 : -1;
	}

	@Override
	public float getManualScale()
	{
		return 7;
	}
}
