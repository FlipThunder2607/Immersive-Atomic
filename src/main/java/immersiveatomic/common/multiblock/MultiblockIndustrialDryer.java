package immersiveatomic.common.multiblock;

import blusunrize.immersiveengineering.ImmersiveEngineering;
import blusunrize.immersiveengineering.api.tool.ConveyorHandler;
import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsAll;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration0;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDecoration1;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice0;
import blusunrize.immersiveengineering.common.blocks.metal.BlockTypes_MetalDevice1;
import immersiveatomic.common.IAContent;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Hammer formation of the Industrial Dryer (see {@link IndustrialDryerStructure}). */
public class MultiblockIndustrialDryer extends MachineMultiblock
{
	public static final MultiblockIndustrialDryer instance = new MultiblockIndustrialDryer();

	private MultiblockIndustrialDryer()
	{
		super("IA:IndustrialDryer", IndustrialDryerStructure.SHAPE);
	}

	@Override
	protected Block block()
	{
		return IAContent.blockIndustrialDryer;
	}

	@Override
	protected Item item()
	{
		return IAContent.itemIndustrialDryer;
	}

	@Override
	public ItemStack stackFor(char c)
	{
		switch(c)
		{
			case 's': return new ItemStack(IEContent.blockMetalDecoration1, 1, BlockTypes_MetalDecoration1.STEEL_SCAFFOLDING_0.getMeta());
			case 'L': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.LIGHT_ENGINEERING.getMeta());
			case 'H': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.HEAVY_ENGINEERING.getMeta());
			case 'R': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.RS_ENGINEERING.getMeta());
			case 'G': return new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.GENERATOR.getMeta());
			case 'F': return new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.FURNACE_HEATER.getMeta());
			case 'P': return new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.FLUID_PUMP.getMeta());
			case 'p': return new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.FLUID_PIPE.getMeta());
			case 'I': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.IRON.getMeta());
			case 'S': return new ItemStack(IEContent.blockSheetmetal, 1, BlockTypes_MetalsAll.STEEL.getMeta());
			// With the conveyor type in its NBT, like IE's own multiblocks: without it the item (manual, projector) has no model
			case 'c': return ConveyorHandler.getConveyorStack(ImmersiveEngineering.MODID + ":conveyor");
			case 'X': return new ItemStack(IAContent.blockEngineering[3]);
			default: return ItemStack.EMPTY;
		}
	}

	@Override
	public float getManualScale()
	{
		return 9;
	}
}
