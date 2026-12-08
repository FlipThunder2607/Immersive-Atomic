package immersiveatomic.common;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.multiblock.FuelLineStructure;
import net.minecraft.item.Item;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.registries.IForgeRegistryModifiable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Content that is in the game but not finished (16/11/2026, release 0.2.0): its tooltip ends with "Work in progress"
 * (HazardTooltips). The computers' blocks with 3D models (devices, conduit, data coil, link connector and relay) and the
 * new line 2 chain's items and fluids that nothing makes or uses yet (uranium dioxide, green salt, dilute hydrofluoric
 * acid, 90% hexafluoride; the fluids through their buckets).
 * Releases also leave out what cannot be used at all ({@link #PREVIEW}): the computers, the Modular Assembly Station, the
 * Pellet Press and the Sintering Furnace cannot be formed, and their items have no recipe, creative tab or manual entry.
 * Everything stays registered, so a world made with a development build loses nothing.
 */
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID)
public final class INRelease
{
	/** A development build (version x.y.z-dev.N), which shows the unfinished machines. */
	public static final boolean PREVIEW = ImmersiveAtomic.VERSION.contains("-dev");
	private static Set<Item> hidden;
	private static Set<Item> items;
	private static Set<Fluid> fluids;

	private INRelease()
	{
	}

	public static Set<Item> unfinishedItems()
	{
		if(items == null)
		{
			items = new HashSet<>();
			if(INContent.itemComputerDevices != null)
				items.addAll(Arrays.asList(INContent.itemComputerDevices));
			items.addAll(Arrays.asList(INContent.itemConduit, INContent.itemDataCoil, INContent.itemLinkConnector, INContent.itemLinkRelay,
					INContent.itemUraniumDioxide, INContent.itemGreenSalt));
			// the modules that do nothing yet (the user, 16/11/2026): the station's modules and jigs (the station is not in
			// the game), the operator panel's modules, the computer parts without a use (the electronic and relay modules
			// already work in the Control Engineering block) and the station-only blueprints
			add(INAssembly.itemModules);
			// the Reconversion Unit's cabin works with the robotic arm and the feeder
			if(INAssembly.itemModules != null)
				items.removeAll(Arrays.asList(INAssembly.itemModules[0], INAssembly.itemModules[4]));
			items.addAll(Arrays.asList(INFuel.itemGreenPellet, INFuel.itemSinteredPellet, INFuel.itemFuelRod, INFuel.itemFuelElement, INFuel.itemHafniumControlRod));
			add(INAssembly.itemJigs);
			add(INContent.itemPanelModules);
			if(INContent.itemComputerParts != null)
				for(int i = 2; i < INContent.itemComputerParts.length; i++)
					items.add(INContent.itemComputerParts[i]);
			if(INAssembly.itemBlueprints != null)
				for(int i = INAssembly.BENCH_BLUEPRINTS; i < INAssembly.itemBlueprints.length; i++)
					items.add(INAssembly.itemBlueprints[i]);
			items.remove(null);
		}
		return items;
	}

	/** Whether the machine of the fuel line's structures can be formed in this build. */
	public static boolean forms(FuelLineStructure s)
	{
		return PREVIEW || s == FuelLineStructure.RECONVERSION || s == FuelLineStructure.ACHESON;
	}

	/** Left out of the creative tab, JEI and the manual in this build. */
	public static boolean hidden(Item item)
	{
		return hiddenItems().contains(item);
	}

	public static Set<Item> hiddenItems()
	{
		if(PREVIEW)
			return java.util.Collections.emptySet();
		if(hidden == null)
		{
			hidden = new HashSet<>(Arrays.asList(INContent.itemComputerDevices));
			hidden.addAll(Arrays.asList(INContent.itemComputerMachines));
			hidden.addAll(Arrays.asList(INContent.itemPanelModules));
			hidden.addAll(Arrays.asList(INContent.itemConduit, INContent.itemDataCoil, INContent.itemLinkConnector, INContent.itemLinkRelay, INContent.itemAssemblyStation));
			hidden.addAll(Arrays.asList(INContent.itemComputerParts).subList(2, INContent.itemComputerParts.length));
			hidden.addAll(Arrays.asList(INAssembly.itemBlueprints).subList(INAssembly.BENCH_BLUEPRINTS, INAssembly.itemBlueprints.length));
			hidden.remove(null);
		}
		return hidden;
	}

	/** The hidden items out of every creative tab: the search tab lists whatever has one. */
	static void clearTabs()
	{
		for(Item item : hiddenItems())
			if(item instanceof net.minecraft.item.ItemBlock)
				((net.minecraft.item.ItemBlock)item).getBlock().setCreativeTab(null);
			else
				item.setCreativeTab(null);
	}

	/** The hidden items' crafting recipes out (the JSON recipes are in before this event). */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void recipes(RegistryEvent.Register<IRecipe> event)
	{
		if(PREVIEW || !(event.getRegistry() instanceof IForgeRegistryModifiable))
			return;
		for(IRecipe r : new ArrayList<>(event.getRegistry().getValuesCollection()))
		{
			ResourceLocation name = r.getRegistryName();
			if(name != null && name.getNamespace().equals(ImmersiveAtomic.MODID) && hidden(r.getRecipeOutput().getItem()))
				((IForgeRegistryModifiable<IRecipe>)event.getRegistry()).remove(name);
		}
	}

	private static void add(Item[] list)
	{
		if(list != null)
			items.addAll(Arrays.asList(list));
	}

	public static Set<Fluid> unfinishedFluids()
	{
		if(fluids == null)
		{
			fluids = new HashSet<>();
			fluids.addAll(Arrays.asList(INContent.fluidDiluteHydrofluoricAcid, INContent.fluidUF6VeryHigh));
			fluids.remove(null);
		}
		return fluids;
	}

	public static boolean unfinished(Item item)
	{
		return unfinishedItems().contains(item);
	}

	public static boolean unfinished(Fluid fluid)
	{
		return unfinishedFluids().contains(fluid);
	}
}
