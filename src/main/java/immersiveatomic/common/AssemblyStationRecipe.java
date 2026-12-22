package immersiveatomic.common;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import immersiveatomic.common.item.ItemComponentTape;
import immersiveatomic.common.item.ItemIABlueprint;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;

/**
 * What the Modular Assembly Station makes (22/11/2026, first version for testing). With the jig of electronics it makes what the IN
 * Workbench makes, cheaper: the bench's recipes with two thirds of the materials (rounded up), except the jigs and the empty reel,
 * which only the bench makes (decision of 16/11). Components come ONLY from component tapes, in their own slots (the user, 22/11):
 * the tapes of one component add up; the emptiest is used first; an assembly never starts without all it takes. With the fuel jig it
 * makes the fuel assembly's items. Items only the station makes (core memory, media, the console's modules, the fuel rod and
 * element) have no recipe yet: the station lists them, greyed. All amounts and times are provisional.
 */
public class AssemblyStationRecipe
{
	/** Jig index (IAAssembly.JIGS) -> the modules it takes, in their places (IAAssembly.MODULES indices). */
	public static final int[][] JIG_MODULES = {
			{2, 4, 8, 1, 0},    // fuel: press, feeder, non-destructive inspection, welder, arm
			{0, 3, 8, 1, 2},    // reactor: arm, machining, non-destructive inspection, welder, press
			{0, 5, 4, 6, 7},    // electronics: arm, pick-and-place, feeder, oven, optical inspection
			{0, 3, 7, 1, 8}};   // turbine: arm, machining, optical inspection, welder, non-destructive inspection
	/** Module index -> its family: 0 handling (orange), 1 heat (red), 2 forming and machining (blue), 3 inspection (green). */
	public static final int[] MODULE_FAMILY = {0, 1, 2, 2, 0, 0, 1, 3, 3};
	/** Base numbers; the config scales them through TileAssemblyStation.configure (MachineSettings). */
	public static final int BASE_CYCLE_TICKS = 100, BASE_ENERGY_PER_TICK = 64;
	public static int CYCLE_TICKS = BASE_CYCLE_TICKS, ENERGY_PER_TICK = BASE_ENERGY_PER_TICK;

	public final Item blueprint;
	/** Empty for an item without a recipe yet. */
	public final ItemStack output;
	public final IngredientStack[] inputs;
	public final boolean defined;
	/** A loaded tape's recipe (the user, 22/11/2026: the tapes blueprint fills the tape in the station): the component it carries,
	 * made straight onto an empty tape (taken from the tape slots), 128 at once; -1 for the other recipes. */
	public int tapeComponent = -1;

	AssemblyStationRecipe(Item blueprint, ItemStack output, IngredientStack[] inputs, boolean defined)
	{
		this.blueprint = blueprint;
		this.output = output;
		this.inputs = inputs;
		this.defined = defined;
	}

	static final Map<Item, List<AssemblyStationRecipe>> CACHE = new HashMap<>();

	/** The jig a blueprint needs (IAAssembly.JIGS index), or -1 when the station does not take it. */
	public static int jigFor(Item blueprint)
	{
		if(!(blueprint instanceof ItemIABlueprint))
			return -1;
		String f = ((ItemIABlueprint)blueprint).family;
		if("jigs".equals(f))
			return -1;
		return "fuel_assembly".equals(f) ? 0 : 2;
	}

	public static int jigIndex(ItemStack stack)
	{
		if(stack.isEmpty())
			return -1;
		for(int i = 0; i < IAAssembly.itemJigs.length; i++)
			if(IAAssembly.itemJigs[i] == stack.getItem())
				return i;
		return -1;
	}

	public static int moduleIndex(ItemStack stack)
	{
		if(stack.isEmpty())
			return -1;
		for(int i = 0; i < IAAssembly.itemModules.length; i++)
			if(IAAssembly.itemModules[i] == stack.getItem())
				return i;
		return -1;
	}

	/** A blueprint's list on the station's screen: its recipes, then what it will make later. */
	public static List<AssemblyStationRecipe> of(Item blueprint)
	{
		if(jigFor(blueprint) < 0)
			return Collections.emptyList();
		List<AssemblyStationRecipe> cached = CACHE.get(blueprint);
		if(cached != null)
			return cached;
		// built outside computeIfAbsent: the tapes' list reads the components' list (a nested computeIfAbsent breaks a HashMap)
		Item b = blueprint;
		{
			List<AssemblyStationRecipe> l = new ArrayList<>();
			for(InstrumentationWorkbenchRecipe r : InstrumentationWorkbenchRecipe.of(b))
			{
				if(r.output.getItem() == IAAssembly.itemEmptyReel)
					continue;
				IngredientStack[] in = new IngredientStack[r.inputs.length];
				for(int i = 0; i < in.length; i++)
				{
					IngredientStack o = r.inputs[i];
					in[i] = o.oreName != null ? new IngredientStack(o.oreName, cheaper(o.inputSize))
							: new IngredientStack(InstrumentationWorkbenchRecipe.copy(o.getExampleStack(), cheaper(o.inputSize)));
				}
				l.add(new AssemblyStationRecipe(b, r.output.copy(), in, true));
			}
			if("component_tapes".equals(((ItemIABlueprint)b).family))
				for(int c = 0; c < IAAssembly.itemComponents.length; c++)
				{
					AssemblyStationRecipe one = componentRecipe(c);
					if(one == null)
						continue;
					int batches = (ItemComponentTape.CAPACITY + one.output.getCount() - 1) / one.output.getCount();
					IngredientStack[] in = new IngredientStack[one.inputs.length + 1];
					in[0] = new IngredientStack(new ItemStack(IAAssembly.itemComponentTape));     // the empty tape it fills (shown first)
					for(int i = 1; i < in.length; i++)
					{
						IngredientStack o = one.inputs[i - 1];
						in[i] = o.oreName != null ? new IngredientStack(o.oreName, o.inputSize * batches)
								: new IngredientStack(InstrumentationWorkbenchRecipe.copy(o.getExampleStack(), o.inputSize * batches));
					}
					AssemblyStationRecipe tape = new AssemblyStationRecipe(b, ItemComponentTape.of(IAAssembly.itemComponentTape, c, ItemComponentTape.CAPACITY), in, true);
					tape.tapeComponent = c;
					l.add(tape);
				}
			for(ItemStack s : ((ItemIABlueprint)b).stationItems())
				l.add(new AssemblyStationRecipe(b, s.copy(), new IngredientStack[0], false));
			CACHE.put(blueprint, l);
			return l;
		}
	}

	static int cheaper(int n)
	{
		return Math.max(1, (n * 2 + 2) / 3);
	}

	public static int componentOf(Item item)
	{
		for(int i = 0; i < IAAssembly.itemComponents.length; i++)
			if(IAAssembly.itemComponents[i] == item)
				return i;
		return -1;
	}

	/** How many of an input the given slots hold, component tapes counted as their component. */
	/** Whether an input is an empty component tape (what a loaded tape's recipe fills). */
	static boolean isTapeInput(IngredientStack in)
	{
		ItemStack ex = in.getExampleStack();
		return !ex.isEmpty() && ex.getItem() == IAAssembly.itemComponentTape;
	}

	public static int have(IngredientStack in, IItemHandler items, int[] slots)
	{
		int n = 0;
		if(isTapeInput(in))
		{
			for(int s : slots)
				if(isEmptyTape(items.getStackInSlot(s)))
					n += items.getStackInSlot(s).getCount();
			return n;
		}
		for(int s : slots)
		{
			ItemStack st = items.getStackInSlot(s);
			if(st.isEmpty())
				continue;
			if(st.getItem() == IAAssembly.itemComponentTape)
			{
				int c = ItemComponentTape.component(st);
				if(c >= 0 && in.matchesItemStackIgnoringSize(new ItemStack(IAAssembly.itemComponents[c])))
					n += ItemComponentTape.count(st);
			}
			else if(in.matchesItemStackIgnoringSize(st))
				n += st.getCount();
		}
		return n;
	}

	/** The station's recipe for one component (from the components blueprint), or null. */
	static AssemblyStationRecipe componentRecipe(int c)
	{
		for(Item b : IAAssembly.itemBlueprints)
			if(b instanceof ItemIABlueprint && "components".equals(((ItemIABlueprint)b).family))
				for(AssemblyStationRecipe r : of(b))
					if(r.defined && r.output.getItem() == IAAssembly.itemComponents[c])
						return r;
		return null;
	}

	static boolean isEmptyTape(ItemStack s)
	{
		return !s.isEmpty() && s.getItem() == IAAssembly.itemComponentTape && ItemComponentTape.component(s) < 0;
	}

	/** Whether the slots hold an empty tape (what a loaded tape's recipe fills). */
	public static boolean hasEmptyTape(IItemHandler items, int[] slots)
	{
		for(int s : slots)
			if(isEmptyTape(items.getStackInSlot(s)))
				return true;
		return false;
	}

	public boolean matches(IItemHandler items, int[] slots)
	{
		if(!defined)
			return false;
		for(IngredientStack in : inputs)
			if(have(in, items, slots) < in.inputSize)
				return false;
		return true;
	}

	/** Takes the inputs out (loose items, then the tapes, the emptiest first); returns the empty reels of the tapes it used up. */
	public int consume(IItemHandlerModifiable items, int[] slots)
	{
		int reels = 0;
		for(IngredientStack in : inputs)
		{
			int left = in.inputSize;
			if(isTapeInput(in))
			{
				for(int s : slots)                                       // the empty tape(s) filled: they leave as the product
				{
					ItemStack st = items.getStackInSlot(s);
					if(left <= 0 || !isEmptyTape(st))
						continue;
					int take = Math.min(left, st.getCount());
					ItemStack rest = st.copy();
					rest.shrink(take);
					items.setStackInSlot(s, rest.isEmpty() ? ItemStack.EMPTY : rest);
					left -= take;
				}
				continue;
			}
			for(int s : slots)
			{
				if(left <= 0)
					break;
				ItemStack st = items.getStackInSlot(s);
				if(st.isEmpty() || st.getItem() == IAAssembly.itemComponentTape || !in.matchesItemStackIgnoringSize(st))
					continue;
				int take = Math.min(left, st.getCount());
				ItemStack rest = st.copy();
				rest.shrink(take);
				items.setStackInSlot(s, rest.isEmpty() ? ItemStack.EMPTY : rest);
				left -= take;
			}
			List<Integer> tapes = new ArrayList<>();
			for(int s : slots)
				if(items.getStackInSlot(s).getItem() == IAAssembly.itemComponentTape)
					tapes.add(s);
			tapes.sort((a, b) -> ItemComponentTape.count(items.getStackInSlot(a)) - ItemComponentTape.count(items.getStackInSlot(b)));
			for(int s : tapes)
			{
				if(left <= 0)
					break;
				ItemStack st = items.getStackInSlot(s);
				int c = ItemComponentTape.component(st);
				if(c < 0 || !in.matchesItemStackIgnoringSize(new ItemStack(IAAssembly.itemComponents[c])))
					continue;
				int has = ItemComponentTape.count(st), take = Math.min(left, has);
				left -= take;
				if(has - take <= 0)
				{
					items.setStackInSlot(s, ItemStack.EMPTY);       // the tape ran out: its reel comes back
					reels++;
				}
				else
					items.setStackInSlot(s, ItemComponentTape.of(IAAssembly.itemComponentTape, c, has - take));
			}
		}
		return reels;
	}
}
