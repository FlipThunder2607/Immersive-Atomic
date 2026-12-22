package immersiveatomic.common.compat.crafttweaker;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.util.compat.crafttweaker.CraftTweakerHelper;
import crafttweaker.CraftTweakerAPI;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import crafttweaker.api.item.IItemStack;
import crafttweaker.api.minecraft.CraftTweakerMC;
import immersiveatomic.common.InstrumentationWorkbenchRecipe;
import java.util.List;
import net.minecraft.item.ItemStack;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

/** Found by CraftTweaker through its annotation; never loaded without it. */
@ZenRegister
@ZenClass("mods.immersiveatomic.InstrumentationWorkbench")
public class InstrumentationWorkbench
{
	/** Adds an item to a blueprint's family, made from one to six materials. */
	@ZenMethod
	public static void addRecipe(IItemStack output, IItemStack blueprint, IIngredient[] inputs)
	{
		ItemStack out = CraftTweakerHelper.toStack(output);
		List<InstrumentationWorkbenchRecipe> family = InstrumentationWorkbenchRecipe.BY_BLUEPRINT.get(CraftTweakerHelper.toStack(blueprint).getItem());
		if(out.isEmpty() || family == null || inputs == null || inputs.length < 1 || inputs.length > InstrumentationWorkbenchRecipe.MAX_INPUTS)
		{
			CraftTweakerAPI.logError("Instrumentation Workbench: needs an output, one of the workbench's blueprints and 1 to " + InstrumentationWorkbenchRecipe.MAX_INPUTS + " inputs");
			return;
		}
		IngredientStack[] in = new IngredientStack[inputs.length];
		for(int i = 0; i < in.length; i++)
			if((in[i] = CraftTweakerHelper.toIEIngredientStack(inputs[i])) == null)
			{
				CraftTweakerAPI.logError("Instrumentation Workbench: input " + (i + 1) + " has to be an item or an ore name");
				return;
			}
		ScriptAction.apply("Adding Instrumentation Workbench recipe for " + output,
				() -> family.add(new InstrumentationWorkbenchRecipe(CraftTweakerHelper.toStack(blueprint).getItem(), out, in)));
	}

	@ZenMethod
	public static void removeRecipe(IItemStack output)
	{
		ScriptAction.apply("Removing Instrumentation Workbench recipes for " + output, () -> {
			boolean found = false;
			for(List<InstrumentationWorkbenchRecipe> family : InstrumentationWorkbenchRecipe.BY_BLUEPRINT.values())
				found |= family.removeIf(r -> output.matches(CraftTweakerMC.getIItemStack(r.output)));
			if(!found)
				CraftTweakerAPI.logError("Instrumentation Workbench: no recipe makes " + output);
		});
	}
}
