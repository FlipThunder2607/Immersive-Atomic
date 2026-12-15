package immersiveatomic.common;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import immersiveatomic.common.item.ItemGraded;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;

/**
 * A recipe of the Pellet Press: with its die in, each item of material makes the output (the fast mode loses a quarter of it). A
 * graded output keeps the material's grade. The list is open to CraftTweaker.
 */
public class PelletPressRecipe
{
	public static final List<PelletPressRecipe> RECIPES = new ArrayList<>();

	public final ItemStack output, die;
	public final IngredientStack input;
	/** What one item of material takes in the precise mode with the modules, before the config's modifier. */
	public final int ticks;

	public PelletPressRecipe(ItemStack output, IngredientStack input, ItemStack die, int ticks)
	{
		this.output = output;
		this.input = input;
		this.die = die;
		this.ticks = ticks;
	}

	static void register()
	{
		// a drum's 16 powder: 64 pellets in 6 minutes
		RECIPES.add(new PelletPressRecipe(new ItemStack(INFuel.itemGreenPellet, 4), new IngredientStack(new ItemStack(INFuel.itemEnrichedUraniumDioxide)), new ItemStack(INFuel.itemPelletDie), 48));
		// 8 silicon: 64 wafers in 1 minute
		RECIPES.add(new PelletPressRecipe(new ItemStack(INAssembly.itemSiliconWafer, INAssembly.WAFERS_PER_SILICON), new IngredientStack("itemSilicon"), new ItemStack(INAssembly.itemMoldWafer), 96));
	}

	/** The recipe of this material with this die (an empty one: with any), or null. */
	public static PelletPressRecipe of(ItemStack material, ItemStack die)
	{
		if(!material.isEmpty())
			for(PelletPressRecipe r : RECIPES)
				if((die.isEmpty() || r.die.isItemEqual(die)) && r.accepts(material))
					return r;
		return null;
	}

	/** The first recipe of a die, or null. */
	public static PelletPressRecipe ofDie(ItemStack stack)
	{
		if(!stack.isEmpty())
			for(PelletPressRecipe r : RECIPES)
				if(r.die.isItemEqual(stack))
					return r;
		return null;
	}

	/** A graded material is taken at every grade. */
	private boolean accepts(ItemStack material)
	{
		return material.getItem() instanceof ItemGraded && input.stack != null && !input.stack.isEmpty() ? input.stack.getItem() == material.getItem() : input.matchesItemStackIgnoringSize(material);
	}

	/** One of the output, with the material's grade. */
	public ItemStack result(ItemStack material)
	{
		ItemStack out = output.copy();
		out.setCount(1);
		return out.getItem() instanceof ItemGraded && material.getItem() instanceof ItemGraded ? ItemGraded.withGrade(out.getItem(), ItemGraded.grade(material), 1) : out;
	}
}
