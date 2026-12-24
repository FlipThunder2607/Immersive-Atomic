package immersiveatomic.common;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.IEContent;
import java.util.ArrayList;
import java.util.List;
import immersiveatomic.common.item.ItemUHPElectrode;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.oredict.OreDictionary;

/**
 * A recipe of the Acheson Furnace: one item of material and its supply (one coke dust in most) make the output, with a fluid (mB)
 * in, hydrofluoric acid in most, and slag out per item, if any. The list is open to CraftTweaker.
 */
public class AchesonRecipe
{
	public static final List<AchesonRecipe> RECIPES = new ArrayList<>();

	public final IngredientStack input, supply;
	public final ItemStack output;
	/** What the furnace's tank gives, and how much; null for none. */
	public final Fluid fluid;
	public final int acid, slag;
	/** The bed glows as graphite (the electrodes' tone); otherwise as coke, as in the boron carbide batches. */
	public final boolean graphite;

	public AchesonRecipe(ItemStack output, IngredientStack input, int acid, int slag, boolean graphite)
	{
		this(output, input, new IngredientStack("dustCoke", 1), acid > 0 ? IAContent.fluidHydrofluoricAcid : null, acid, slag, graphite);
	}

	public AchesonRecipe(ItemStack output, IngredientStack input, IngredientStack supply, Fluid fluid, int acid, int slag, boolean graphite)
	{
		this.supply = supply;
		this.fluid = fluid;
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
		// the UHP electrode: IE's, whole, soaked with a binder that turns to carbon; a worn one is made whole again for half the graphite
		RECIPES.add(uhp(new ItemStack(IEContent.itemGraphiteElectrode), 2));
		ItemStack worn = new ItemStack(IAContent.itemUHPElectrode);
		worn.setItemDamage(worn.getMaxDamage() * 3 / 4);          // as JEI shows it
		RECIPES.add(uhp(worn, 1));
	}

	/** mB of creosote an electrode takes. */
	public static final int BINDER = 250;

	private static AchesonRecipe uhp(ItemStack from, int graphite)
	{
		return new AchesonRecipe(new ItemStack(IAContent.itemUHPElectrode), new IngredientStack(from), new IngredientStack("ingotNuclearGraphite", graphite), IAPlantFluids.dephenolizedCreosote, BINDER, 0, true);
	}

	/** Whether it is for this material; one that renews an electrode is for any that is worn. */
	boolean takes(ItemStack stack)
	{
		ItemStack of = input.stack;
		if(of.getItem() instanceof ItemUHPElectrode)
			return stack.getItem() == of.getItem() && stack.isItemDamaged();
		// Forge compares the metadata alone, and an electrode keeps its wear in its NBT: a worn one would pass for a whole one
		return input.matchesItemStackIgnoringSize(stack) && (of.isEmpty() || of.getMetadata() == OreDictionary.WILDCARD_VALUE || of.getItemDamage() == stack.getItemDamage());
	}

	/** Whether an item goes with some material: coke dust, nuclear graphite. */
	public static boolean isSupply(ItemStack stack)
	{
		return !stack.isEmpty() && RECIPES.stream().anyMatch(r -> r.supply.matchesItemStackIgnoringSize(stack));
	}

	/** The least of a fluid that is of use to some recipe; 0 when none takes it. */
	public static int least(Fluid fluid)
	{
		return RECIPES.stream().filter(r -> r.acid > 0 && IAContent.isFluid(fluid, r.fluid)).mapToInt(r -> r.acid).min().orElse(0);
	}

	/** The recipe a material is for, or null. */
	public static AchesonRecipe of(ItemStack stack)
	{
		if(!stack.isEmpty())
			for(AchesonRecipe r : RECIPES)
				if(r.takes(stack))
					return r;
		return null;
	}
}
