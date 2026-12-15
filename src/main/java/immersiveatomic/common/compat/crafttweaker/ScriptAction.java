package immersiveatomic.common.compat.crafttweaker;

import crafttweaker.CraftTweakerAPI;
import crafttweaker.IAction;

/** One change made by a script, with the line CraftTweaker writes in its log. */
class ScriptAction implements IAction
{
	private final String description;
	private final Runnable change;

	private ScriptAction(String description, Runnable change)
	{
		this.description = description;
		this.change = change;
	}

	/** Scripts run at the end of the recipe registry event, after our recipes are in: the change is made at once. */
	static void apply(String description, Runnable change)
	{
		CraftTweakerAPI.apply(new ScriptAction(description, change));
	}

	@Override
	public void apply()
	{
		change.run();
	}

	@Override
	public String describe()
	{
		return description;
	}
}
