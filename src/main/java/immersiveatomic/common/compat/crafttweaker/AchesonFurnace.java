package immersiveatomic.common.compat.crafttweaker;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.util.compat.crafttweaker.CraftTweakerHelper;
import crafttweaker.CraftTweakerAPI;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import crafttweaker.api.item.IItemStack;
import crafttweaker.api.minecraft.CraftTweakerMC;
import immersiveatomic.common.AchesonRecipe;
import immersiveatomic.common.block.TileAchesonFurnace;
import net.minecraft.item.ItemStack;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

/** Found by CraftTweaker through its annotation; never loaded without it. */
@ZenRegister
@ZenClass("mods.immersiveatomic.AchesonFurnace")
public class AchesonFurnace
{
	/** One input and one coke dust make the output; acid: mB of hydrofluoric acid per item; slag: how many come out. */
	@ZenMethod
	public static void addRecipe(IItemStack output, IIngredient input, @Optional int acid, @Optional int slag)
	{
		ItemStack out = CraftTweakerHelper.toStack(output);
		IngredientStack in = CraftTweakerHelper.toIEIngredientStack(input);
		if(out.isEmpty() || in == null || in.inputSize != 1 || acid < 0 || acid > TileAchesonFurnace.ACID_CAPACITY || slag < 0 || slag > 64)
		{
			CraftTweakerAPI.logError("Acheson Furnace: needs an output, one item of input, acid from 0 to " + TileAchesonFurnace.ACID_CAPACITY + " and slag from 0 to 64");
			return;
		}
		ScriptAction.apply("Adding Acheson Furnace recipe for " + output, () -> AchesonRecipe.RECIPES.add(new AchesonRecipe(out, in, acid, slag, acid > 0)));
	}

	@ZenMethod
	public static void removeRecipe(IItemStack output)
	{
		ScriptAction.apply("Removing Acheson Furnace recipes for " + output, () -> {
			if(!AchesonRecipe.RECIPES.removeIf(r -> output.matches(CraftTweakerMC.getIItemStack(r.output))))
				CraftTweakerAPI.logError("Acheson Furnace: no recipe makes " + output);
		});
	}

	@ZenMethod
	public static void removeAll()
	{
		ScriptAction.apply("Removing all Acheson Furnace recipes", AchesonRecipe.RECIPES::clear);
	}
}
