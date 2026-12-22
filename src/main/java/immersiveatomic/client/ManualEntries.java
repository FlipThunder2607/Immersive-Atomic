package immersiveatomic.client;

import blusunrize.immersiveengineering.api.ManualHelper;
import blusunrize.immersiveengineering.api.ManualPageMultiblock;
import blusunrize.lib.manual.IManualPage;
import blusunrize.lib.manual.ManualInstance;
import blusunrize.lib.manual.ManualPages;
import immersiveatomic.common.INAssembly;
import immersiveatomic.common.INContent;
import immersiveatomic.common.INFuel;
import immersiveatomic.common.INRelease;
import immersiveatomic.common.INRawMaterials;
import immersiveatomic.common.OilWear;
import immersiveatomic.common.block.TileAchesonFurnace;
import immersiveatomic.common.block.TileChemicalProcessor;
import immersiveatomic.common.block.TileChemicalSeparator;
import immersiveatomic.common.block.TileElectrolyzer;
import immersiveatomic.common.block.TileFilterPress;
import immersiveatomic.common.block.TileMetalExtractor;
import immersiveatomic.common.block.TilePrecipitationUnit;
import immersiveatomic.common.item.ItemElectrode;
import immersiveatomic.common.multiblock.MultiblockChemicalProcessor;
import immersiveatomic.common.multiblock.MultiblockChemicalSeparator;
import immersiveatomic.common.multiblock.MultiblockFilterPress;
import immersiveatomic.common.multiblock.MultiblockIndustrialDryer;
import immersiveatomic.common.multiblock.MultiblockMetalExtractor;
import immersiveatomic.common.multiblock.MultiblockPrecipitationUnit;
import immersiveatomic.common.multiblock.MultiblockSulfuricAcidUnit;
import immersiveatomic.common.multiblock.MultiblockHFKiln;
import immersiveatomic.common.multiblock.MultiblockElectrolyzer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Our categories in IE's Engineer's Manual (16/11/2026, the user's layout, with Immersive Intelligence's manual as the
 * level of detail): IE's manual has two levels, categories and entries, so each stage of the mod is a category of its own
 * (as II does), and each stage opens with its related items (picture and text). Resources holds what fits no line; the
 * general machines serve every line. IE builds the manual in its client postInit, so this runs in ours.
 * Texts: ie.manual.category.&lt;category&gt;.name and ie.manual.entry.&lt;entry&gt;[.name|.subtext|N] in the lang files.
 * Machine pages (22/12/2026, the user): how it works, assembly, ports, LEDs, mechanics, and at the very end the tables of
 * consumption (live figures) and recipes (written in the lang files: change them with the recipe). Check
 * the pages fit with ferramentas/manual_simulador.py before building.
 */
public class ManualEntries
{
	public static final String RESOURCES = "in_resources", MACHINES = "in_machines", PURIFICATION = "in_purification",
			ENRICHMENT = "in_enrichment", FUEL = "in_fuel", REACTOR = "in_reactor", POWER = "in_power", CONTROL = "in_control";
	/** Items per page of a related items list (IE's item display keeps them big up to this many). */
	static final int PER_PAGE = 8;

	static ManualInstance manual;

	public static void register()
	{
		manual = ManualHelper.getManual();
		resources();
		machines();
		purification();
		enrichment();
		fuel();
		reactor();
		power();
		if(INRelease.PREVIEW)
			control();
	}

	// ---------- Resources: what every line uses and fits none ----------
	static void resources()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("in_res_blocks0"));
		items(p, "in_res_blocks1", cat(INContent.itemEngineering, INContent.itemLeadedGlass));
		items(p, "in_res_blocks2", INContent.itemAgglomerate, INContent.itemAgglomerateBlock, INContent.itemAgglomerateTile, INContent.itemAgglomerateBricks,
				INContent.itemPlaster, INContent.itemPlasterTile, INContent.itemPlasterBricks);
		items(p, "in_res_blocks3", INRawMaterials.chromiteBrickItems());
		entry("in_res_blocks", RESOURCES, p);
		p = new ArrayList<>();
		p.add(text("in_res_materials0"));
		items(p, "in_res_materials1", cat(new Item[]{INContent.itemFluoriteOre, INContent.itemFluorite, INContent.itemFluoriteDust}, INRawMaterials.oreItems()));
		items(p, "in_res_materials2", INRawMaterials.ingotItems());
		items(p, "in_res_materials3", INRawMaterials.plateItems());
		items(p, "in_res_materials4", cat(INRawMaterials.dustItems(), INContent.itemQuicklime, INContent.itemGypsum));
		items(p, "in_res_materials5", INAssembly.itemSilica, INAssembly.itemSilicon, INAssembly.itemSiliconWafer, INAssembly.itemMoldWafer, INAssembly.itemFerriteIngot);
		entry("in_res_materials", RESOURCES, p);
		add("in_supplies", RESOURCES,
				text("in_supplies0"), text("in_supplies1"),
				new ManualPages.Crafting(manual, "in_supplies2", new ItemStack(INContent.itemPrecipitatingAgent)),
				text("in_supplies3"), table("in_supplies4"));
		add("in_hazards", RESOURCES,
				text("in_hazards0"), text("in_hazards1"));
	}

	// ---------- General machines: the ones that serve every line ----------
	static void machines()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(new ManualPages.ItemDisplay(manual, "in_workbench0", new ItemStack(INAssembly.itemINWorkbench)));
		p.add(text("in_workbench1"));
		items(p, "in_workbench2", INAssembly.itemComponents);
		items(p, "in_workbench3", cat(new Item[]{INAssembly.itemEmptyReel, INAssembly.itemComponentTape}, INAssembly.itemJigs));
		items(p, "in_workbench4", INAssembly.itemModules);
		items(p, "in_workbench5", INAssembly.blueprintGroup());
		entry("in_workbench", MACHINES, p);
		if(INRelease.PREVIEW)
			add("in_assembly_station", MACHINES,
				text("in_assembly_station0"),
				new ManualPageMultiblock(manual, "in_assembly_station1", immersiveatomic.common.multiblock.MultiblockFuelLine.ALL[immersiveatomic.common.multiblock.FuelLineStructure.ASSEMBLY_STATION.kind()]),
				text("in_assembly_station2"), text("in_assembly_station3"), text("in_assembly_station4"));
		add("in_acheson", MACHINES,
				text("in_acheson0"),
				new ManualPageMultiblock(manual, "in_acheson1", immersiveatomic.common.multiblock.MultiblockFuelLine.ACHESON),
				text("in_acheson2"), text("in_acheson3"), text("in_acheson4"),
				table("in_acheson5", () -> new Object[]{seconds(TileAchesonFurnace.CYCLE_TICKS), TileAchesonFurnace.ENERGY_PER_TICK, OilWear.perCycle(TileAchesonFurnace.CYCLE_TICKS * TileAchesonFurnace.ENERGY_PER_TICK),
						seconds(TileAchesonFurnace.HEAT_TICKS), TileAchesonFurnace.IDLE_PER_TICK}),
				table("in_acheson6"));
		add("in_sulfuric_acid_unit", MACHINES,
				text("in_sulfuric_acid_unit0"),
				new ManualPageMultiblock(manual, "in_sulfuric_acid_unit1", MultiblockSulfuricAcidUnit.instance),
				text("in_sulfuric_acid_unit2"), text("in_sulfuric_acid_unit3"), text("in_sulfuric_acid_unit4"));
		add("in_hf_kiln", MACHINES,
				text("in_hf_kiln0"),
				new ManualPageMultiblock(manual, "in_hf_kiln1", MultiblockHFKiln.instance),
				text("in_hf_kiln2"), text("in_hf_kiln3"), text("in_hf_kiln4"));
		add("in_electrolyzer", MACHINES,
				text("in_electrolyzer0"),
				new ManualPageMultiblock(manual, "in_electrolyzer1", MultiblockElectrolyzer.instance),
				text("in_electrolyzer2"), text("in_electrolyzer3"), text("in_electrolyzer4"),
				table("in_electrolyzer5", () -> new Object[]{seconds(TileElectrolyzer.CYCLE_TICKS), TileElectrolyzer.ENERGY_PER_TICK, OilWear.perCycle(TileElectrolyzer.ENERGY_PER_TICK * TileElectrolyzer.CYCLE_TICKS),
						TileElectrolyzer.ENERGY_PER_TICK_STEAM, OilWear.perCycle(TileElectrolyzer.ENERGY_PER_TICK_STEAM * TileElectrolyzer.CYCLE_TICKS), TileElectrolyzer.IDLE_PER_TICK}),
				table("in_electrolyzer6"));
		add("in_metal_extractor", MACHINES,
				text("in_metal_extractor0"),
				new ManualPageMultiblock(manual, "in_metal_extractor1", MultiblockMetalExtractor.instance),
				text("in_metal_extractor2"), text("in_metal_extractor3"), text("in_metal_extractor4"),
				table("in_metal_extractor5", () -> new Object[]{seconds(TileMetalExtractor.batchTicks()), recovery(INContent.itemElectrodeSteel), oil(INContent.itemElectrodeSteel),
						recovery(INContent.itemElectrodeLeadSilver), oil(INContent.itemElectrodeLeadSilver), recovery(INContent.itemElectrodeElectrum), oil(INContent.itemElectrodeElectrum), TileMetalExtractor.PANEL_ENERGY}),
				table("in_metal_extractor6", () -> new Object[]{deposits(INContent.itemElectrodeSteel), deposits(INContent.itemElectrodeLeadSilver), deposits(INContent.itemElectrodeElectrum)}));
	}

	// ---------- Line 1: ore to yellowcake ----------
	static void purification()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("in_purification_items0"));
		items(p, "in_purification_items1", INContent.itemReagent, INContent.itemFilter, INContent.itemPrecipitatingAgent, INContent.itemWetConcentrate,
				INContent.itemYellowcake, INContent.itemConcentrateDrum);
		items(p, "in_purification_items2", buckets(INContent.fluidSlurry, INContent.fluidCrudeSolution, INContent.fluidSolvent, INContent.fluidStrippingSolution,
				INContent.fluidPurifiedSolution, INContent.fluidEffluent, INContent.fluidSludge, INContent.fluidDepletedEffluent));
		items(p, "in_purification_items3", cat(new Item[]{INContent.itemResidue, INContent.itemNeutralizedResidue, INContent.itemCake, INContent.itemMixedDeposit},
				INRawMaterials.precipitateItems()));
		entry("in_purification_items", PURIFICATION, p);
		add("in_chemical_processor", PURIFICATION,
				text("in_chemical_processor0"),
				new ManualPageMultiblock(manual, "in_chemical_processor1", MultiblockChemicalProcessor.instance),
				text("in_chemical_processor2"), text("in_chemical_processor3"), text("in_chemical_processor4"),
				table("in_chemical_processor5", () -> new Object[]{seconds(TileChemicalProcessor.BATCH_TICKS), TileChemicalProcessor.REACT_ENERGY, TileChemicalProcessor.PUMP_ENERGY, TileChemicalProcessor.IDLE_PER_TICK}),
				table("in_chemical_processor6"),
				table("in_chemical_processor7"),
				table("in_chemical_processor8"),
				table("in_chemical_processor9"));
		add("in_filter_press", PURIFICATION,
				text("in_filter_press0"),
				new ManualPageMultiblock(manual, "in_filter_press1", MultiblockFilterPress.instance),
				text("in_filter_press2"), text("in_filter_press3"), text("in_filter_press4"), text("in_filter_press5"),
				table("in_filter_press6", () -> new Object[]{seconds(TileFilterPress.batchTicks(true)), perTick(TileFilterPress.batchEnergy(true), TileFilterPress.batchTicks(true)),
						seconds(TileFilterPress.batchTicks(false)), perTick(TileFilterPress.batchEnergy(false), TileFilterPress.batchTicks(false)),
						TileFilterPress.OIL_PER_CLOSE, TileFilterPress.WATER_PER_CLOSE, TileFilterPress.WASH_WATER, TileFilterPress.WASH_EVERY, TileFilterPress.IDLE_PER_TICK}),
				table("in_filter_press7"));
		add("in_chemical_separator", PURIFICATION,
				text("in_chemical_separator0"),
				new ManualPageMultiblock(manual, "in_chemical_separator1", MultiblockChemicalSeparator.instance),
				text("in_chemical_separator2"), text("in_chemical_separator3"), text("in_chemical_separator4"),
				table("in_chemical_separator5", () -> new Object[]{seconds(TileChemicalSeparator.batchTicks(TileChemicalSeparator.MAT_URANIUM)),
						perTick(TileChemicalSeparator.batchEnergy(TileChemicalSeparator.MAT_URANIUM), TileChemicalSeparator.batchTicks(TileChemicalSeparator.MAT_URANIUM)), TileChemicalProcessor.IDLE_PER_TICK,
						TileChemicalSeparator.solventLoss(TileChemicalSeparator.MAT_URANIUM), TileChemicalSeparator.solventLoss(TileChemicalSeparator.MAT_ZIRCONIUM)}),
				table("in_chemical_separator6"),
				table("in_chemical_separator7"));
		add("in_precipitation_unit", PURIFICATION,
				text("in_precipitation_unit0"),
				new ManualPageMultiblock(manual, "in_precipitation_unit1", MultiblockPrecipitationUnit.instance),
				text("in_precipitation_unit2"), text("in_precipitation_unit3"), text("in_precipitation_unit4"),
				table("in_precipitation_unit5", () -> new Object[]{seconds(TilePrecipitationUnit.PRECIPITATE_TICKS), TilePrecipitationUnit.PRECIPITATE_ENERGY,
						seconds(TilePrecipitationUnit.DEWATER_TICKS), TilePrecipitationUnit.DEWATER_ENERGY, TilePrecipitationUnit.IDLE_ENERGY}),
				table("in_precipitation_unit6"),
				table("in_precipitation_unit7"));
		add("in_industrial_dryer", PURIFICATION,
				text("in_industrial_dryer0"),
				new ManualPageMultiblock(manual, "in_industrial_dryer1", MultiblockIndustrialDryer.instance),
				text("in_industrial_dryer2"), text("in_industrial_dryer3"), text("in_industrial_dryer4"));
		add("in_byproducts", PURIFICATION,
				text("in_byproducts0"), text("in_byproducts1"), text("in_byproducts2"),
				new ManualPages.Crafting(manual, "in_byproducts3", new ItemStack(INContent.itemNeutralizedResidue), new ItemStack(INContent.itemAgglomerate)),
				table("in_byproducts4"));
	}

	// ---------- Line 2: yellowcake to enriched hexafluoride ----------
	static void enrichment()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("in_enrichment_items0"));
		items(p, "in_enrichment_items1", buckets(INContent.fluidSulfuricAcid, INContent.fluidHydrofluoricAcid, INContent.fluidHydrogen, INContent.fluidOxygen,
				INContent.fluidSteam));
		items(p, "in_enrichment_items2", buckets(INContent.fluidUF6, INContent.fluidUF6Low, INContent.fluidUF6Medium, INContent.fluidUF6High, INContent.fluidUF6Depleted));
		items(p, "in_enrichment_items3", INContent.itemFluorinationAsh, INContent.itemDepletedUraniumOxide, INContent.itemDepletedUraniumIngot);
		entry("in_enrichment_items", ENRICHMENT, p);
		add("in_conversion_unit", ENRICHMENT,
				text("in_conversion_unit0"),
				new ManualPageMultiblock(manual, "in_conversion_unit1", immersiveatomic.common.multiblock.MultiblockConversionUnit.instance),
				text("in_conversion_unit2"), text("in_conversion_unit3"), text("in_conversion_unit4"));
		add("in_enrichment_unit", ENRICHMENT,
				text("in_enrichment_unit0"),
				new ManualPageMultiblock(manual, "in_enrichment_unit1", immersiveatomic.common.multiblock.MultiblockEnrichmentUnit.instance),
				new ManualPageMultiblock(manual, "in_enrichment_unit2", immersiveatomic.common.multiblock.MultiblockEnrichmentUnit4.instance),
				new ManualPageMultiblock(manual, "in_enrichment_unit3", immersiveatomic.common.multiblock.MultiblockEnrichmentUnit6.instance),
				text("in_enrichment_unit4"), text("in_enrichment_unit5"), text("in_enrichment_unit6"));
		add("in_deconversion_unit", ENRICHMENT,
				text("in_deconversion_unit0"),
				new ManualPageMultiblock(manual, "in_deconversion_unit1", immersiveatomic.common.multiblock.MultiblockDeconversionUnit.instance),
				text("in_deconversion_unit2"), text("in_deconversion_unit3"), text("in_deconversion_unit4"));
	}

	// ---------- Line 3: the fuel (machines to come) ----------
	static void fuel()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("in_fuel_items0"));
		items(p, "in_fuel_items1", INFuel.items());
		entry("in_fuel_items", FUEL, p);
		add("in_reconversion_unit", FUEL,
				text("in_reconversion_unit0"),
				new ManualPageMultiblock(manual, "in_reconversion_unit1", immersiveatomic.common.multiblock.MultiblockFuelLine.ALL[immersiveatomic.common.multiblock.FuelLineStructure.RECONVERSION.kind()]),
				text("in_reconversion_unit2"), text("in_reconversion_unit3"), text("in_reconversion_unit4"));
		add("in_fuel_dev", FUEL, text("in_fuel_dev0"), text("in_fuel_dev1"));
	}

	// ---------- Line 4: the reactor (in development) ----------
	static void reactor()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("in_reactor_items0"));
		items(p, "in_reactor_items1", INFuel.itemFuelElement, INFuel.itemHafniumControlRod);
		entry("in_reactor_items", REACTOR, p);
		add("in_reactor_dev", REACTOR, text("in_reactor_dev0"), text("in_reactor_dev1"));
	}

	// ---------- Line 5: power generation (in development) ----------
	static void power()
	{
		add("in_power_items", POWER, text("in_power_items0"));
		add("in_power_dev", POWER, text("in_power_dev0"));
	}

	// ---------- Control and automation: the computers ----------
	static void control()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("in_control_items0"));
		items(p, "in_control_items1", INContent.itemComputerParts);
		items(p, "in_control_items2", INContent.itemComputerDevices);
		items(p, "in_control_items3", INContent.itemConduit, INContent.itemDataCoil, INContent.itemLinkConnector, INContent.itemLinkRelay);
		entry("in_control_items", CONTROL, p);
		p = new ArrayList<>();
		p.add(text("in_console_modules0"));
		List<Item> commands = new ArrayList<>(), indicators = new ArrayList<>(), text = new ArrayList<>();
		for(Item m : INContent.itemPanelModules)
		{
			int kind = ((immersiveatomic.common.item.ItemPanelModule)m).kind;
			(kind == 0 ? commands : kind == 1 ? indicators : text).add(m);
		}
		items(p, "in_console_modules1", commands.toArray(new Item[0]));
		items(p, "in_console_modules2", indicators.toArray(new Item[0]));
		items(p, "in_console_modules3", text.toArray(new Item[0]));
		entry("in_console_modules", CONTROL, p);
		for(immersiveatomic.common.multiblock.MultiblockComputer m : immersiveatomic.common.multiblock.MultiblockComputer.ALL)
			add("in_" + m.structure.name, CONTROL, new ManualPageMultiblock(manual, "in_" + m.structure.name + "0", m));
	}

	// ---------- helpers ----------
	static IManualPage text(String key)
	{
		return new ManualPages.Text(manual, key);
	}

	static IManualPage table(String key)
	{
		return table(key, () -> new Object[0]);
	}

	/** The machine's figures or recipes, at the end of its entry; the figures fill the %1$s, %2$s... of its rows. */
	static IManualPage table(String key, java.util.function.Supplier<Object[]> figures)
	{
		return new ManualTable(manual, key, figures);
	}

	static String seconds(int ticks)
	{
		return ticks % 20 == 0 ? String.valueOf(ticks / 20) : String.format("%.1f", ticks / 20F);
	}

	static int perTick(int energy, int ticks)
	{
		return Math.round(energy / (float)ticks);
	}

	static int recovery(ItemElectrode plate)
	{
		return Math.round(TileMetalExtractor.RECOVER_ENERGY * plate.energy);
	}

	static int oil(ItemElectrode plate)
	{
		return OilWear.perCycle(TileMetalExtractor.batchEnergy(plate));
	}

	static int deposits(ItemElectrode plate)
	{
		return Math.round(plate.yield * TileMetalExtractor.DEPOSITS_PER_BATCH);
	}

	static void entry(String name, String category, List<IManualPage> pages)
	{
		add(name, category, pages.toArray(new IManualPage[0]));
	}

	/** IE's addEntry, with each page's continuation pages (<key>.more1, .more2...: a text too long for its page, split by
	 * ferramentas/manual_paginas.py, since IE's manual does not break a text into pages) right after it. */
	static void add(String name, String category, IManualPage... pages)
	{
		List<IManualPage> all = new ArrayList<>();
		for(IManualPage page : pages)
		{
			all.add(page);
			String key = keyOf(page);
			if(key != null)
				for(int i = 1; net.minecraft.client.resources.I18n.hasKey("ie.manual.entry." + key + ".more" + i); i++)
					all.add(text(key + ".more" + i));
		}
		ManualHelper.addEntry(name, category, all.toArray(new IManualPage[0]));
	}

	static java.lang.reflect.Field textField;

	/** The text key of one of IE's pages (ManualPages.text, protected). */
	static String keyOf(IManualPage page)
	{
		if(!(page instanceof ManualPages))
			return null;
		try
		{
			if(textField == null)
			{
				textField = ManualPages.class.getDeclaredField("text");
				textField.setAccessible(true);
			}
			return (String)textField.get(page);
		}
		catch(ReflectiveOperationException e)
		{
			return null;
		}
	}

	/** A list of related items: PER_PAGE to a page, the text under the first page only. */
	static void items(List<IManualPage> pages, String key, Item... items)
	{
		List<ItemStack> stacks = new ArrayList<>();
		for(Item i : items)
			if(i != null && !INRelease.hidden(i))
				stacks.add(new ItemStack(i));
		items(pages, key, stacks);
	}

	static void items(List<IManualPage> pages, String key, List<ItemStack> stacks)
	{
		for(int i = 0; i < stacks.size(); i += PER_PAGE)
			pages.add(new ManualPages.ItemDisplay(manual, i == 0 ? key : null,
					stacks.subList(i, Math.min(stacks.size(), i + PER_PAGE)).toArray(new ItemStack[0])));
	}

	/** The buckets of some of our fluids, for the related items pages. */
	static List<ItemStack> buckets(Fluid... fluids)
	{
		List<ItemStack> l = new ArrayList<>();
		for(Fluid f : fluids)
			if(f != null)
			{
				ItemStack b = FluidUtil.getFilledBucket(new FluidStack(f, Fluid.BUCKET_VOLUME));
				if(!b.isEmpty())
					l.add(b);
			}
		return l;
	}

	static Item[] cat(Item[] a, Item... b)
	{
		List<Item> l = new ArrayList<>(Arrays.asList(a));
		l.addAll(Arrays.asList(b));
		return l.toArray(new Item[0]);
	}
}
