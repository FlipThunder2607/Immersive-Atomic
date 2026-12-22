package immersiveatomic.common;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;

/**
 * A recipe of the Acheson Furnace: one item of material and one coke dust make the output, with hydrofluoric acid (mB) in and
 * slag out per item, if any. The list is open to CraftTweaker.
 */
public class AchesonRecipe
{
	public static final List<AchesonRecipe> RECIPES = new ArrayList<>();

	public final IngredientStack input;
	public final ItemStack output;
	public final int acid, slag;
	/** The bed glows as graphite (the electrodes' tone); otherwise as coke, as in the boron carbide batches. */
	public final boolean graphite;

	public AchesonRecipe(ItemStack output, IngredientStack input, int acid, int slag, boolean graphite)
	{
		this.output = output;
		this.input = input;
		this.acid = acid;
		this.slag = slag;
		this.graphite = graphite;
	}

	static void register()
	{
		RECIPES.add(new AchesonRecipe(new ItemStack(IAContent.itemNuclearGraphite), new IngredientStack("ingotHOPGraphite"), 60, 1, true));
		RECIPES.add(new AchesonRecipe(new ItemStack(IARawMaterials.itemBoronCarbide), new IngredientStack("dustBoricAcid"), 0, 0, false));
	}

	/** The recipe a material is for, or null. */
	public static AchesonRecipe of(ItemStack stack)
	{
		if(!stack.isEmpty())
			for(AchesonRecipe r : RECIPES)
				if(r.input.matchesItemStackIgnoringSize(stack))
					return r;
		return null;
	}
}
