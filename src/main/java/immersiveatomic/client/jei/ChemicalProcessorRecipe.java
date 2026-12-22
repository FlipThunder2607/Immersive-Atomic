package immersiveatomic.client.jei;

import java.util.Arrays;
import java.util.Collections;

import immersiveatomic.common.INContent;
import immersiveatomic.common.block.TileChemicalProcessor;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * One batch of the unit, with the amounts the tile uses (TileChemicalProcessor): all water, or with the most recycled
 * effluent (chemical or depleted) and the reagent it saves; a plant chemical's batch with its two liquids.
 */
public class ChemicalProcessorRecipe implements IRecipeWrapper
{
	/** Half the batch recycled liquor; that liquor is the depleted effluent, not the chemical one. */
	final boolean recycled, depleted;

	public ChemicalProcessorRecipe(boolean recycled)
	{
		this(recycled, false);
	}

	public ChemicalProcessorRecipe(boolean recycled, boolean depleted)
	{
		this(recycled, depleted, TileChemicalProcessor.MAT_URANIUM);
	}

	/** TileChemicalProcessor.MAT_*: the uranium's pages, and one page (all water) for zircon and for borax. */
	final int material;

	public ChemicalProcessorRecipe(boolean recycled, boolean depleted, int material)
	{
		this.recycled = recycled;
		this.depleted = depleted;
		this.material = material;
	}

	@Override
	public void drawInfo(net.minecraft.client.Minecraft mc, int w, int h, int mx, int my)
	{
		if(recycled || TileChemicalProcessor.secondOf(material) != null)
			ChemicalProcessorCategory.recycledTank(mc);
		JeiGraphite.info(mc, ChemicalProcessorCategory.W, TileChemicalProcessor.BATCH_TICKS, TileChemicalProcessor.REACT_ENERGY);
	}

	@Override
	public void getIngredients(IIngredients ingredients)
	{
		if(TileChemicalProcessor.isPlant(material))
		{
			java.util.List<ItemStack> solids = new java.util.ArrayList<>();
			if(material == TileChemicalProcessor.MAT_PHOSPHATE)
				solids.add(new ItemStack(net.minecraft.init.Items.DYE, TileChemicalProcessor.solidsFor(material), 15));
			else if(material == TileChemicalProcessor.MAT_HYDROGENATION)
				for(ItemStack s : OreDictionary.getOres("dustNickel"))
					solids.add(net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(s, TileChemicalProcessor.solidsFor(material)));
			ingredients.setInputLists(VanillaTypes.ITEM, Arrays.asList(solids, Collections.<ItemStack>emptyList()));
			net.minecraftforge.fluids.Fluid second = TileChemicalProcessor.secondOf(material);
			ingredients.setInputLists(VanillaTypes.FLUID, Arrays.asList(
					Collections.singletonList(new FluidStack(TileChemicalProcessor.liquidOf(material), TileChemicalProcessor.firstAmount(material))),
					second == null ? Collections.<FluidStack>emptyList() : Collections.singletonList(new FluidStack(second, TileChemicalProcessor.secondAmount(material)))));
			ingredients.setOutput(VanillaTypes.FLUID, new FluidStack(TileChemicalProcessor.outputOf(material), TileChemicalProcessor.outputAmount(material)));
			return;
		}
		int share = recycled ? TileChemicalProcessor.MAX_RECYCLED : 0;
		FluidStack liquor = recycled ? new FluidStack(depleted ? INContent.fluidDepletedEffluent : INContent.fluidEffluent, share) : null;
		java.util.List<ItemStack> uranium = new java.util.ArrayList<>();
		String dust = material == TileChemicalProcessor.MAT_ZIRCONIUM ? "dustZircon" : material == TileChemicalProcessor.MAT_BORON ? "dustBorax"
				: material == TileChemicalProcessor.MAT_SILICA ? "dustQuartz" : "dustUranium";
		for(ItemStack s : OreDictionary.getOres(dust))
		{
			ItemStack c = s.copy();
			c.setCount(TileChemicalProcessor.BATCH_SOLIDS);
			uranium.add(c);
		}
		if(material == TileChemicalProcessor.MAT_URANIUM)
			uranium.add(new ItemStack(INContent.itemFluorinationAsh, TileChemicalProcessor.BATCH_SOLIDS));
		boolean acid = material == TileChemicalProcessor.MAT_SILICA;     // quartz in hydrofluoric acid: no reagent
		ingredients.setInputLists(VanillaTypes.ITEM, Arrays.asList(uranium, acid ? Collections.<ItemStack>emptyList()
				: Collections.singletonList(new ItemStack(INContent.itemReagent, TileChemicalProcessor.reagentFor(share, liquor)))));
		if(recycled)
			ingredients.setInputLists(VanillaTypes.FLUID, Arrays.asList(Collections.singletonList(new FluidStack(FluidRegistry.WATER, TileChemicalProcessor.BATCH_WATER - share)),
					Collections.singletonList(liquor)));
		else
			ingredients.setInput(VanillaTypes.FLUID, new FluidStack(TileChemicalProcessor.liquidOf(material), TileChemicalProcessor.BATCH_WATER));
		ingredients.setOutput(VanillaTypes.FLUID, new FluidStack(TileChemicalProcessor.outputOf(material), TileChemicalProcessor.BATCH_WATER));
	}
}
