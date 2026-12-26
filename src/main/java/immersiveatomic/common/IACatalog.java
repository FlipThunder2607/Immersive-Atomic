package immersiveatomic.common;

import immersiveatomic.ImmersiveAtomic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static immersiveatomic.common.IAAssembly.*;
import static immersiveatomic.common.IAContent.*;
import static immersiveatomic.common.IAFuel.*;
import static immersiveatomic.common.IAPlantFluids.*;
import static immersiveatomic.common.IARawMaterials.*;

/**
 * The one order of the mod's items, by topic and subtopic (24/12/2026): the creative tab lists them so, and IAJeiPlugin gives JEI the same order
 * (left alone it follows the ids, where whatever is new comes last). A new item gets its place here; RecipeCheck names in the log any without one.
 */
public final class IACatalog
{
	private IACatalog()
	{
	}

	private static final class Order<T> extends LinkedHashSet<T>
	{
		@SafeVarargs
		final Order<T> put(T... more)
		{
			for(T t : more)
				if(t != null)
					add(t);
			return this;
		}
	}

	public static Collection<Item> items()
	{
		Order<Item> o = new Order<>();

		// ---------- building ----------
		o.put(itemEngineering).put(itemLeadedGlass, itemInstrumentationWorkbench);
		o.put(itemAgglomerate, itemAgglomerateBlock, itemAgglomerateTile, itemAgglomerateBricks, itemAgglomerateStairs, itemAgglomerateSlab);
		o.put(itemPlaster, itemPlasterTile, itemPlasterBricks, itemPlasterStairs, itemPlasterSlab);
		o.put(chromiteBrickItems());

		// ---------- minerals: the ores, and what comes out of them ----------
		o.put(itemFluoriteOre).put(oreItems());
		o.put(itemFluorite, itemFluoriteDust, itemZirconDust, itemBoraxDust, itemTinDust, itemTungstenDust, itemTitaniumDust, itemChromiteDust, itemSalt);

		// ---------- metals: ingots, nuggets, plates, blocks ----------
		o.put(ingotItems()).put(itemNuclearGraphite, itemFerriteIngot);
		o.put(nuggetItems());
		o.put(plateItems());
		o.put(metalBlockItems());

		// ---------- chemicals: what the machines are fed, and what they make ----------
		o.put(itemReagent, itemPrecipitatingAgent, itemQuicklime, itemCalciumChloride);
		o.put(itemGypsum, itemBoricAcid, itemBoronCarbide, itemSilica).put(precipitateItems());

		// ---------- uranium: concentrates, powders, what is left over ----------
		o.put(itemWetConcentrate, itemYellowcake, itemConcentrateDrum);
		o.put(itemUraniumDioxide, itemGreenSalt, itemDepletedUraniumOxide);
		o.put(itemResidue, itemNeutralizedResidue, itemCake, itemMixedDeposit, itemFluorinationAsh);

		// ---------- fuel: powder and drums, pellets, rods ----------
		o.put(itemEnrichedUraniumDioxide, itemPowderDrum, itemEnrichedPowderDrum);
		o.put(itemGreenPellet, itemSinteredPellet);
		o.put(itemZircaloyTube, itemFuelRod, itemFuelElement, itemHafniumControlRod);

		// ---------- the castor ----------
		o.put(IACrops.items());

		// ---------- radiation: the instruments ----------
		o.put(itemRadiationDetector, itemPortableCounter, itemDosimeterPen, itemTestSource);

		// ---------- machine parts: what wears out, molds, mechanisms ----------
		o.put(itemFilter, itemElectrodeSteel, itemElectrodeLeadSilver, itemElectrodeElectrum, itemUHPElectrode);
		o.put(itemMoldTube, itemMoldWafer, itemPelletDie);
		o.put(itemRemoteManipulator, itemPrecisionBearing);

		// ---------- assembly: blueprints, the station's modules and jigs ----------
		o.put(itemBlueprints);
		o.put(partsGroup());

		// ---------- electronics: silicon, components, the computers' parts and media ----------
		o.put(itemSilicon, itemSiliconWafer);
		o.put(electronicsGroup());
		o.put(itemComputerParts);

		// ---------- computers: network, devices, panel modules ----------
		o.put(itemLinkConnector, itemLinkRelay, itemConduit, itemDataCoil);
		o.put(itemComputerDevices);
		o.put(itemPanelModules);
		return o;
	}

	/** The formed machines' icons, only in JEI: line 1, the general line, line 2, line 3, computers. */
	private static Collection<Item> machines()
	{
		Order<Item> o = new Order<>();
		o.put(itemChemicalProcessor, itemFilterPress, itemChemicalSeparator, itemMetalExtractor, itemPrecipitationUnit, itemIndustrialDryer);
		o.put(itemSulfuricAcidUnit, itemHFKiln, itemElectrolyzer, itemNeutralizer, itemDistiller, itemDownsCell, itemAchesonFurnace);
		o.put(itemReductionUnit, itemHydrofluorinator, itemFluorinationUnit, itemEnrichmentUnit, itemDeconversionUnit);
		o.put(itemReconversionUnit, itemAssemblyStation);
		o.put(itemComputerMachines);
		return o;
	}

	public static Collection<Fluid> fluidOrder()
	{
		Order<Fluid> o = new Order<>();
		// uranium: the solutions, the effluents, the hexafluorides
		o.put(fluidSlurry, fluidCrudeSolution, fluidSolvent, fluidStrippingSolution, fluidPurifiedSolution, fluidPrecipitationLiquor);
		o.put(fluidEffluent, fluidDepletedEffluent, fluidSludge);
		o.put(fluidUF6, fluidUF6Low, fluidUF6Medium, fluidUF6High, fluidUF6VeryHigh, fluidUF6Depleted);
		// the other metals' solutions
		o.put(fluidZirconiumSolution, fluidZirconiumSolutionPurified, fluidHafniumSolution, fluidBoricAcidSolution);
		// chemicals: acids, the salt's, the rest
		o.put(fluidSulfuricAcid, fluidHydrofluoricAcid, fluidDiluteHydrofluoricAcid, fluidFluorosilicicAcid, phosphoricAcid, phosphoricSlurry);
		o.put(liquidSodium, chlorine, causticSoda);
		// gases, steam and water
		o.put(fluidHydrogen, fluidOxygen, compressedAir, fluidSteam, superheatedSteam, distilledWater, warmWater, heavyWater);
		// oils, each after what it is made of
		o.put(castorOil, hydrogenatedCastorOil, thickenerSoap, lubricatingOil, degummedOil, neutralOil, clayOilSlurry, bleachedOil, insulatingOil);
		o.put(dephenolizedCreosote, cresol, tricresylPhosphate, hydraulicOil);
		return o.put(fluids);                 // any forgotten above
	}

	/** Ours, not an icon, and with no place in the list: they come last. */
	static List<Item> forgotten()
	{
		Set<Item> known = new LinkedHashSet<>(items());
		List<Item> out = new ArrayList<>();
		for(Item i : ForgeRegistries.ITEMS)
			if(ImmersiveAtomic.MODID.equals(i.getRegistryName().getNamespace()) && !(i instanceof ItemMachineIcon) && !known.contains(i))
				out.add(i);
		return out;
	}

	/** The creative tab. */
	static void fill(NonNullList<ItemStack> list)
	{
		Collection<Item> all = items();
		all.addAll(forgotten());
		for(Item i : all)
			if(!IARelease.hidden(i))
				i.getSubItems(TAB, list);
	}

	/** One stack of each item, in order, the machines first: for JEI. */
	public static List<ItemStack> stacks()
	{
		List<ItemStack> out = new ArrayList<>();
		for(Collection<Item> part : Arrays.asList(machines(), items()))
			for(Item i : part)
				out.add(new ItemStack(i));
		return out;
	}
}
