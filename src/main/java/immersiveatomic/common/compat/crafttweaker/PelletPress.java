package immersiveatomic.common.compat.crafttweaker;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.util.compat.crafttweaker.CraftTweakerHelper;
import crafttweaker.CraftTweakerAPI;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import crafttweaker.api.item.IItemStack;
import crafttweaker.api.minecraft.CraftTweakerMC;
import immersiveatomic.common.PelletPressRecipe;
import immersiveatomic.common.PressLot;
import net.minecraft.item.ItemStack;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

/** Found by CraftTweaker through its annotation; never loaded without it. */
@ZenRegister
@ZenClass("mods.immersiveatomic.PelletPress")
public class PelletPress
{
	/** One input makes the output with this die in the machine; ticks: the time of one input in the precise mode with the modules. */
	@ZenMethod
	public static void addRecipe(IItemStack output, IIngredient input, IItemStack die, int ticks)
	{
		ItemStack out = CraftTweakerHelper.toStack(output), tool = CraftTweakerHelper.toStack(die);
		IngredientStack in = CraftTweakerHelper.toIEIngredientStack(input);
		if(out.isEmpty() || out.getCount() > PressLot.BOAT || tool.isEmpty() || in == null || in.inputSize != 1 || ticks < 1 || ticks > 72000)
		{
			CraftTweakerAPI.logError("Pellet Press: needs an output of 1 to " + PressLot.BOAT + ", one item of input, a die and 1 to 72000 ticks");
			return;
		}
		ScriptAction.apply("Adding Pellet Press recipe for " + output, () -> PelletPressRecipe.RECIPES.add(new PelletPressRecipe(out, in, tool, ticks)));
	}

	@ZenMethod
	public static void removeRecipe(IItemStack output)
	{
		ScriptAction.apply("Removing Pellet Press recipes for " + output, () -> {
			if(!PelletPressRecipe.RECIPES.removeIf(r -> output.matches(CraftTweakerMC.getIItemStack(r.output))))
				CraftTweakerAPI.logError("Pellet Press: no recipe makes " + output);
		});
	}

	@ZenMethod
	public static void removeAll()
	{
		ScriptAction.apply("Removing all Pellet Press recipes", PelletPressRecipe.RECIPES::clear);
	}
}
