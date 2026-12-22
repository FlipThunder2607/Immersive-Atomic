package immersiveatomic.client.jei;

import java.util.Arrays;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.OilWear;
import immersiveatomic.common.block.TileMetalExtractor;
import immersiveatomic.common.item.ItemElectrode;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/**
 * One batch of the Metal Extractor with six plates of one material, with the amounts the tile uses
 * (TileMetalExtractor, ItemElectrode): one page per material.
 */
public class MetalExtractorRecipe implements IRecipeWrapper
{
	final ItemElectrode plate;

	public MetalExtractorRecipe(ItemElectrode plate)
	{
		this.plate = plate;
	}

	/** Deposits of a batch with six of these plates (TileMetalExtractor.finishPlates). */
	public int deposits()
	{
		return Math.round(plate.yield * TileMetalExtractor.DEPOSITS_PER_BATCH);
	}

	@Override
	public void getIngredients(IIngredients ingredients)
	{
		// The plates are worn, not used up: listed so they show the machine among their uses
		ingredients.setInput(VanillaTypes.ITEM, new ItemStack(plate, TileMetalExtractor.PLATES));
		ingredients.setInputs(VanillaTypes.FLUID, Arrays.asList(new FluidStack(IAContent.fluidEffluent, TileMetalExtractor.BATCH),
				new FluidStack(IAPlantFluids.insulatingOil, OilWear.perCycle(OilWear.scaled(TileMetalExtractor.batchEnergy(plate), TileMetalExtractor.OIL_WEAR)))));
		ingredients.setOutput(VanillaTypes.FLUID, new FluidStack(IAContent.fluidDepletedEffluent, TileMetalExtractor.BATCH));
		ingredients.setOutput(VanillaTypes.ITEM, new ItemStack(IAContent.itemMixedDeposit, deposits()));
	}

	/** The plaque: one batch's time and IF per tick, for its plates (MetalExtractorCategory). */
	@Override
	public void drawInfo(net.minecraft.client.Minecraft mc, int width, int height, int mouseX, int mouseY)
	{
		JeiGraphite.info(mc, MetalExtractorCategory.W, TileMetalExtractor.batchTicks(), Math.round(TileMetalExtractor.batchEnergy(plate) / (float)TileMetalExtractor.batchTicks()));
	}
}
