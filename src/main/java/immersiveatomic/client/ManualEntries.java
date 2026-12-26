package immersiveatomic.client;

import blusunrize.immersiveengineering.api.ManualHelper;
import blusunrize.immersiveengineering.api.ManualPageMultiblock;
import blusunrize.lib.manual.IManualPage;
import blusunrize.lib.manual.ManualInstance;
import blusunrize.lib.manual.ManualPages;
import immersiveatomic.common.IAAssembly;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAFuel;
import immersiveatomic.common.IARelease;
import immersiveatomic.common.IARawMaterials;
import immersiveatomic.common.OilWear;
import immersiveatomic.common.block.TileAchesonFurnace;
import immersiveatomic.common.block.TileChemicalProcessor;
import immersiveatomic.common.block.TileChemicalSeparator;
import immersiveatomic.common.block.TileDeconversionUnit;
import immersiveatomic.common.block.TileElectrolyzer;
import immersiveatomic.common.block.TileHFKiln;
import immersiveatomic.common.block.TileFilterPress;
import immersiveatomic.common.block.TileMetalExtractor;
import immersiveatomic.common.block.TileEnrichmentUnit;
import immersiveatomic.common.block.TileReductionUnit;
import immersiveatomic.common.block.TileFluorinationUnit;
import immersiveatomic.common.block.TileHydrofluorinator;
import immersiveatomic.common.block.TileIndustrialDryer;
import immersiveatomic.common.block.TileDistiller;
import immersiveatomic.common.block.TileDownsCell;
import immersiveatomic.common.block.TileNeutralizer;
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
	public static final String RESOURCES = "ia_resources", MACHINES = "ia_machines", PURIFICATION = "ia_purification",
			ENRICHMENT = "ia_enrichment", FUEL = "ia_fuel", REACTOR = "ia_reactor", POWER = "ia_power", CONTROL = "ia_control";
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
		if(IARelease.PREVIEW)
			control();
	}

	// ---------- Resources: what every line uses and fits none ----------
	static void resources()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("ia_res_blocks0"));
		items(p, "ia_res_blocks1", cat(IAContent.itemEngineering, IAContent.itemLeadedGlass));
		items(p, "ia_res_blocks2", IAContent.itemAgglomerate, IAContent.itemAgglomerateBlock, IAContent.itemAgglomerateTile, IAContent.itemAgglomerateBricks,
				IAContent.itemPlaster, IAContent.itemPlasterTile, IAContent.itemPlasterBricks);
		items(p, "ia_res_blocks3", IARawMaterials.chromiteBrickItems());
		entry("ia_res_blocks", RESOURCES, p);
		p = new ArrayList<>();
		p.add(text("ia_res_materials0"));
		p.add(text("ia_res_materials6"));
		items(p, "ia_res_materials1", cat(new Item[]{IAContent.itemFluoriteOre, IAContent.itemFluorite, IAContent.itemFluoriteDust}, IARawMaterials.oreItems()));
		items(p, "ia_res_materials2", IARawMaterials.ingotItems());
		items(p, "ia_res_materials3", IARawMaterials.plateItems());
		items(p, "ia_res_materials4", cat(IARawMaterials.dustItems(), IAContent.itemQuicklime, IAContent.itemCalciumChloride, IAContent.itemGypsum));
		items(p, "ia_res_materials5", IAAssembly.itemSilica, IAAssembly.itemSilicon, IAAssembly.itemSiliconWafer, IAAssembly.itemMoldWafer, IAAssembly.itemFerriteIngot);
		entry("ia_res_materials", RESOURCES, p);
		add("ia_supplies", RESOURCES,
				text("ia_supplies0"), text("ia_supplies1"),
				new ManualPages.Crafting(manual, "ia_supplies2", new ItemStack(IAContent.itemPrecipitatingAgent)),
				text("ia_supplies3"), table("ia_supplies4"));
		add("ia_hazards", RESOURCES,
				text("ia_hazards0"), text("ia_hazards1"));
		add("ia_radiation", RESOURCES,
				text("ia_radiation0"),
				new ManualPages.Crafting(manual, "ia_radiation1", new ItemStack(IAContent.itemRadiationDetector)), text("ia_radiation2"),
				new ManualPages.Crafting(manual, "ia_radiation3", new ItemStack(IAContent.itemPortableCounter)),
				new ManualPages.Crafting(manual, "ia_radiation4", new ItemStack(IAContent.itemDosimeterPen)),
				text("ia_radiation5"), table("ia_radiation6"));
	}

	// ---------- General machines: the ones that serve every line ----------
	static void machines()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(new ManualPages.ItemDisplay(manual, "ia_workbench0", new ItemStack(IAAssembly.itemInstrumentationWorkbench)));
		p.add(text("ia_workbench1"));
		items(p, "ia_workbench2", IAAssembly.itemComponents);
		items(p, "ia_workbench3", cat(new Item[]{IAAssembly.itemEmptyReel, IAAssembly.itemComponentTape}, IAAssembly.itemJigs));
		items(p, "ia_workbench4", IAAssembly.itemModules);
		items(p, "ia_workbench5", IAAssembly.blueprintGroup());
		entry("ia_workbench", MACHINES, p);
		if(IARelease.PREVIEW)
			add("ia_assembly_station", MACHINES,
				text("ia_assembly_station0"),
				new ManualPageMultiblock(manual, "ia_assembly_station1", immersiveatomic.common.multiblock.MultiblockFuelLine.ALL[immersiveatomic.common.multiblock.FuelLineStructure.ASSEMBLY_STATION.kind()]),
				text("ia_assembly_station2"), text("ia_assembly_station3"), text("ia_assembly_station4"));
		add("ia_acheson", MACHINES,
				text("ia_acheson0"),
				new ManualPageMultiblock(manual, "ia_acheson1", immersiveatomic.common.multiblock.MultiblockFuelLine.ACHESON),
				text("ia_acheson2"), text("ia_acheson3"), text("ia_acheson4"),
				text("ia_acheson5"),
				table("ia_acheson6", () -> new Object[]{seconds(TileAchesonFurnace.CYCLE_TICKS), TileAchesonFurnace.ENERGY_PER_TICK, OilWear.perCycle(OilWear.scaled(TileAchesonFurnace.CYCLE_TICKS * TileAchesonFurnace.ENERGY_PER_TICK, TileAchesonFurnace.OIL_WEAR)),
						seconds(TileAchesonFurnace.HEAT_TICKS), TileAchesonFurnace.IDLE_PER_TICK, seconds(TileAchesonFurnace.HEAT_TICKS * TileAchesonFurnace.COOLING)}),
				table("ia_acheson7"), table("ia_acheson8", () -> new Object[]{immersiveatomic.common.AchesonRecipe.BINDER, immersiveatomic.common.item.ItemUHPElectrode.LIFE}));
		add("ia_sulfuric_acid_unit", MACHINES,
				text("ia_sulfuric_acid_unit0"),
				new ManualPageMultiblock(manual, "ia_sulfuric_acid_unit1", MultiblockSulfuricAcidUnit.instance),
				text("ia_sulfuric_acid_unit2"), text("ia_sulfuric_acid_unit3"), text("ia_sulfuric_acid_unit4"));
		add("ia_hf_kiln", MACHINES,
				text("ia_hf_kiln0"),
				new ManualPageMultiblock(manual, "ia_hf_kiln1", MultiblockHFKiln.instance),
				text("ia_hf_kiln2"), text("ia_hf_kiln3"), text("ia_hf_kiln4"),
				table("ia_hf_kiln5", () -> new Object[]{seconds(TileHFKiln.CYCLE_TICKS), TileHFKiln.ENERGY_PER_TICK, seconds(TileHFKiln.HEAT_TICKS), seconds(TileHFKiln.COOL_TICKS), TileHFKiln.IDLE_PER_TICK, TileHFKiln.HOLD_ENERGY}),
				table("ia_hf_kiln6", () -> new Object[]{TileHFKiln.ACID_PER_CYCLE, TileHFKiln.HF_PER_CYCLE, TileHFKiln.DILUTE_PER_RECOVERY, TileHFKiln.ACID_PER_RECOVERY, TileHFKiln.HF_PER_RECOVERY}));
		add("ia_neutralizer", MACHINES,
				text("ia_neutralizer0"),
				new ManualPageMultiblock(manual, "ia_neutralizer1", immersiveatomic.common.multiblock.MultiblockNeutralizer.instance),
				text("ia_neutralizer2"), text("ia_neutralizer3"),
				table("ia_neutralizer4", () -> new Object[]{seconds(TileNeutralizer.CYCLE_TICKS), TileNeutralizer.ENERGY, TileNeutralizer.IDLE_ENERGY}),
				table("ia_neutralizer5", () -> new Object[]{TileNeutralizer.RESIDUE_PER_CYCLE, TileNeutralizer.SLUDGE_PER_CYCLE, TileNeutralizer.WATER_PER_CYCLE}));
		add("ia_distiller", MACHINES,
				text("ia_distiller0"),
				new ManualPageMultiblock(manual, "ia_distiller1", immersiveatomic.common.multiblock.MultiblockDistiller.instance),
				text("ia_distiller2"), text("ia_distiller3"), text("ia_distiller6"),
				table("ia_distiller4", () -> new Object[]{seconds(TileDistiller.WATER_TICKS), TileDistiller.ENERGY, TileDistiller.STEAM_ENERGY, seconds(TileDistiller.OIL_TICKS), seconds(TileDistiller.HEAT_TICKS), seconds(TileDistiller.COOL_TICKS), TileDistiller.IDLE_ENERGY, TileDistiller.HOLD_ENERGY}),
				table("ia_distiller5", () -> new Object[]{TileDistiller.WATER_PER_BATCH, TileDistiller.STEAM_PER_TICK * TileDistiller.WATER_TICKS, TileDistiller.DISTILLED_PER_BATCH, TileDistiller.SALT_EVERY,
						TileDistiller.OIL_PER_BATCH, TileDistiller.STEAM_PER_BATCH, TileDistiller.INSULATING_PER_BATCH}));
		add("ia_downs_cell", MACHINES,
				text("ia_downs_cell0"),
				new ManualPageMultiblock(manual, "ia_downs_cell1", immersiveatomic.common.multiblock.MultiblockDownsCell.instance),
				text("ia_downs_cell2"), text("ia_downs_cell3"), text("ia_downs_cell6"),
				table("ia_downs_cell4", () -> new Object[]{seconds(TileDownsCell.BATCH_TICKS), TileDownsCell.ENERGY, seconds(TileDownsCell.MELT_TICKS), seconds(TileDownsCell.COOL_TICKS), TileDownsCell.IDLE_ENERGY,
						TileDownsCell.FLUX_ENERGY, seconds(TileDownsCell.FLUX_MELT_TICKS), TileDownsCell.HOLD_ENERGY}),
				table("ia_downs_cell5", () -> new Object[]{TileDownsCell.SALT_PER_BATCH, TileDownsCell.SODIUM_PER_BATCH, TileDownsCell.CHLORINE_PER_BATCH, TileDownsCell.FLUX_BATCHES}));
		add("ia_electrolyzer", MACHINES,
				text("ia_electrolyzer0"),
				new ManualPageMultiblock(manual, "ia_electrolyzer1", MultiblockElectrolyzer.instance),
				text("ia_electrolyzer2"), text("ia_electrolyzer3"), text("ia_electrolyzer4"),
				table("ia_electrolyzer5", () -> new Object[]{seconds(TileElectrolyzer.CYCLE_TICKS), TileElectrolyzer.ENERGY_PER_TICK, OilWear.perCycle(OilWear.scaled(TileElectrolyzer.ENERGY_PER_TICK * TileElectrolyzer.CYCLE_TICKS, TileElectrolyzer.OIL_WEAR)),
						TileElectrolyzer.ENERGY_PER_TICK_STEAM, OilWear.perCycle(OilWear.scaled(TileElectrolyzer.ENERGY_PER_TICK_STEAM * TileElectrolyzer.CYCLE_TICKS, TileElectrolyzer.OIL_WEAR)), TileElectrolyzer.IDLE_PER_TICK}),
				table("ia_electrolyzer6"));
		add("ia_metal_extractor", MACHINES,
				text("ia_metal_extractor0"),
				new ManualPageMultiblock(manual, "ia_metal_extractor1", MultiblockMetalExtractor.instance),
				text("ia_metal_extractor2"), text("ia_metal_extractor3"), text("ia_metal_extractor4"),
				table("ia_metal_extractor5", () -> new Object[]{seconds(TileMetalExtractor.batchTicks()), recovery(IAContent.itemElectrodeSteel), oil(IAContent.itemElectrodeSteel),
						recovery(IAContent.itemElectrodeLeadSilver), oil(IAContent.itemElectrodeLeadSilver), recovery(IAContent.itemElectrodeElectrum), oil(IAContent.itemElectrodeElectrum), TileMetalExtractor.PANEL_ENERGY}),
				table("ia_metal_extractor6", () -> new Object[]{deposits(IAContent.itemElectrodeSteel), deposits(IAContent.itemElectrodeLeadSilver), deposits(IAContent.itemElectrodeElectrum)}));
	}

	// ---------- Line 1: ore to yellowcake ----------
	static void purification()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("ia_purification_items0"));
		items(p, "ia_purification_items1", IAContent.itemReagent, IAContent.itemFilter, IAContent.itemPrecipitatingAgent, IAContent.itemWetConcentrate,
				IAContent.itemYellowcake, IAContent.itemConcentrateDrum);
		items(p, "ia_purification_items2", buckets(IAContent.fluidSlurry, IAContent.fluidCrudeSolution, IAContent.fluidSolvent, IAContent.fluidStrippingSolution,
				IAContent.fluidPurifiedSolution, IAContent.fluidEffluent, IAContent.fluidSludge, IAContent.fluidDepletedEffluent));
		items(p, "ia_purification_items3", cat(new Item[]{IAContent.itemResidue, IAContent.itemNeutralizedResidue, IAContent.itemCake, IAContent.itemMixedDeposit},
				IARawMaterials.precipitateItems()));
		entry("ia_purification_items", PURIFICATION, p);
		add("ia_chemical_processor", PURIFICATION,
				text("ia_chemical_processor0"),
				new ManualPageMultiblock(manual, "ia_chemical_processor1", MultiblockChemicalProcessor.instance),
				text("ia_chemical_processor2"), text("ia_chemical_processor3"), text("ia_chemical_processor4"),
				table("ia_chemical_processor5", () -> new Object[]{seconds(TileChemicalProcessor.BATCH_TICKS), TileChemicalProcessor.REACT_ENERGY, TileChemicalProcessor.PUMP_ENERGY, TileChemicalProcessor.IDLE_PER_TICK}),
				table("ia_chemical_processor6"),
				table("ia_chemical_processor7"),
				table("ia_chemical_processor8"),
				table("ia_chemical_processor9"));
		add("ia_filter_press", PURIFICATION,
				text("ia_filter_press0"),
				new ManualPageMultiblock(manual, "ia_filter_press1", MultiblockFilterPress.instance),
				text("ia_filter_press2"), text("ia_filter_press3"), text("ia_filter_press4"), text("ia_filter_press5"),
				table("ia_filter_press6", () -> new Object[]{seconds(TileFilterPress.batchTicks(true)), perTick(TileFilterPress.batchEnergy(true), TileFilterPress.batchTicks(true)),
						seconds(TileFilterPress.batchTicks(false)), perTick(TileFilterPress.batchEnergy(false), TileFilterPress.batchTicks(false)),
						TileFilterPress.OIL_PER_CLOSE, TileFilterPress.WATER_PER_CLOSE, TileFilterPress.WASH_WATER, TileFilterPress.WASH_EVERY, TileFilterPress.IDLE_PER_TICK}),
				table("ia_filter_press7"));
		add("ia_chemical_separator", PURIFICATION,
				text("ia_chemical_separator0"),
				new ManualPageMultiblock(manual, "ia_chemical_separator1", MultiblockChemicalSeparator.instance),
				text("ia_chemical_separator2"), text("ia_chemical_separator3"), text("ia_chemical_separator4"),
				table("ia_chemical_separator5", () -> new Object[]{seconds(TileChemicalSeparator.batchTicks(TileChemicalSeparator.MAT_URANIUM)),
						perTick(TileChemicalSeparator.batchEnergy(TileChemicalSeparator.MAT_URANIUM), TileChemicalSeparator.batchTicks(TileChemicalSeparator.MAT_URANIUM)), TileChemicalSeparator.IDLE_PER_TICK,
						TileChemicalSeparator.solventLoss(TileChemicalSeparator.MAT_URANIUM), TileChemicalSeparator.solventLoss(TileChemicalSeparator.MAT_ZIRCONIUM)}),
				table("ia_chemical_separator6"),
				table("ia_chemical_separator7"));
		add("ia_precipitation_unit", PURIFICATION,
				text("ia_precipitation_unit0"),
				new ManualPageMultiblock(manual, "ia_precipitation_unit1", MultiblockPrecipitationUnit.instance),
				text("ia_precipitation_unit2"), text("ia_precipitation_unit3"), text("ia_precipitation_unit4"), text("ia_precipitation_unit8"),
				table("ia_precipitation_unit5", () -> new Object[]{seconds(TilePrecipitationUnit.PRECIPITATE_TICKS), TilePrecipitationUnit.PRECIPITATE_ENERGY,
						seconds(TilePrecipitationUnit.DEWATER_TICKS), TilePrecipitationUnit.DEWATER_ENERGY, TilePrecipitationUnit.IDLE_ENERGY,
						seconds(TilePrecipitationUnit.precipitateTicks(TilePrecipitationUnit.BED_FULL)), TilePrecipitationUnit.BED_AGENT}),
				table("ia_precipitation_unit6"),
				table("ia_precipitation_unit7"));
		add("ia_industrial_dryer", PURIFICATION,
				text("ia_industrial_dryer0"),
				new ManualPageMultiblock(manual, "ia_industrial_dryer1", MultiblockIndustrialDryer.instance),
				text("ia_industrial_dryer2"), text("ia_industrial_dryer3"), text("ia_industrial_dryer7"), text("ia_industrial_dryer4"),
				table("ia_industrial_dryer5", () -> new Object[]{seconds(TileIndustrialDryer.batchTicks()), seconds(TileIndustrialDryer.HEAT_TICKS), TileIndustrialDryer.MOTOR_ENERGY + TileIndustrialDryer.HEAT_ENERGY,
						TileIndustrialDryer.MOTOR_ENERGY + TileIndustrialDryer.HOLD_ENERGY, TileIndustrialDryer.MOTOR_ENERGY, TileIndustrialDryer.STEAM_PER_TICK, TileIndustrialDryer.IDLE_ENERGY, TileIndustrialDryer.HOLD_ENERGY}),
				table("ia_industrial_dryer6", () -> new Object[]{TileIndustrialDryer.WET_PER_BATCH, TileIndustrialDryer.YELLOWCAKE_PER_BATCH, TileIndustrialDryer.WATER_PER_BATCH, TileIndustrialDryer.SOLUTION_PER_BATCH,
						TileIndustrialDryer.FINES_EVERY}));
		add("ia_byproducts", PURIFICATION,
				text("ia_byproducts0"), text("ia_byproducts1"), text("ia_byproducts2"),
				new ManualPages.Crafting(manual, "ia_byproducts3", new ItemStack(IAContent.itemNeutralizedResidue), new ItemStack(IAContent.itemAgglomerate)),
				table("ia_byproducts4"));
	}

	// ---------- Line 2: yellowcake to enriched hexafluoride ----------
	static void enrichment()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("ia_enrichment_items0"));
		items(p, "ia_enrichment_items1", buckets(IAContent.fluidSulfuricAcid, IAContent.fluidHydrofluoricAcid, IAContent.fluidHydrogen, IAContent.fluidOxygen,
				IAContent.fluidSteam));
		items(p, "ia_enrichment_items2", buckets(IAContent.fluidUF6, IAContent.fluidUF6Low, IAContent.fluidUF6Medium, IAContent.fluidUF6High, IAContent.fluidUF6VeryHigh, IAContent.fluidUF6Depleted));
		items(p, "ia_enrichment_items3", IAContent.itemUraniumDioxide, IAContent.itemGreenSalt, IAContent.itemFluorinationAsh, IAContent.itemDepletedUraniumOxide, IAContent.itemDepletedUraniumIngot);
		entry("ia_enrichment_items", ENRICHMENT, p);
		add("ia_reduction_unit", ENRICHMENT,
				text("ia_reduction_unit0"),
				new ManualPageMultiblock(manual, "ia_reduction_unit1", immersiveatomic.common.multiblock.MultiblockReductionUnit.instance),
				text("ia_reduction_unit2"), text("ia_reduction_unit3"), text("ia_reduction_unit4"), text("ia_reduction_unit5"),
				table("ia_reduction_unit6", () -> new Object[]{seconds(TileReductionUnit.BED_TICKS), TileReductionUnit.ENERGY, seconds(TileReductionUnit.CYCLE_TICKS),
						TileReductionUnit.ENERGY, TileReductionUnit.HOLD_ENERGY, TileReductionUnit.IDLE_ENERGY}),
				table("ia_reduction_unit7", () -> new Object[]{TileReductionUnit.HYDROGEN_PER_CYCLE, TileReductionUnit.WATER_PER_CYCLE}));
		add("ia_hydrofluorinator", ENRICHMENT,
				text("ia_hydrofluorinator0"),
				new ManualPageMultiblock(manual, "ia_hydrofluorinator1", immersiveatomic.common.multiblock.MultiblockHydrofluorinator.instance),
				text("ia_hydrofluorinator2"), text("ia_hydrofluorinator3"), text("ia_hydrofluorinator4"),
				table("ia_hydrofluorinator5", () -> new Object[]{seconds(TileHydrofluorinator.HEAT_TICKS), TileHydrofluorinator.ENERGY, seconds(TileHydrofluorinator.CYCLE_TICKS),
						TileHydrofluorinator.ENERGY, TileHydrofluorinator.IDLE_ENERGY, TileHydrofluorinator.HOLD_ENERGY}),
				table("ia_hydrofluorinator6", () -> new Object[]{TileHydrofluorinator.ACID_PER_CYCLE, TileHydrofluorinator.DILUTE_PER_CYCLE}));
		add("ia_fluorination_unit", ENRICHMENT,
				text("ia_fluorination_unit0"),
				new ManualPageMultiblock(manual, "ia_fluorination_unit1", immersiveatomic.common.multiblock.MultiblockFluorinationUnit.instance),
				text("ia_fluorination_unit2"), text("ia_fluorination_unit3"), text("ia_fluorination_unit4"), text("ia_fluorination_unit5"),
				table("ia_fluorination_unit6", () -> new Object[]{seconds(TileFluorinationUnit.CHARGE_FULL / TileFluorinationUnit.ELECTRODES), TileFluorinationUnit.ENERGY, seconds(TileFluorinationUnit.CYCLE_TICKS),
						TileFluorinationUnit.ENERGY, OilWear.perCycle(OilWear.scaled(TileFluorinationUnit.ENERGY * TileFluorinationUnit.CYCLE_TICKS, TileFluorinationUnit.OIL_WEAR)), TileFluorinationUnit.IDLE_ENERGY, TileFluorinationUnit.HOLD_ENERGY}),
				table("ia_fluorination_unit7", () -> new Object[]{TileFluorinationUnit.ACID_PER_CYCLE, TileFluorinationUnit.HEXAFLUORIDE_PER_CYCLE, TileFluorinationUnit.HYDROGEN_PER_CYCLE,
						TileFluorinationUnit.CYCLES_PER_ASH}));
		add("ia_enrichment_unit", ENRICHMENT,
				text("ia_enrichment_unit0"),
				new ManualPageMultiblock(manual, "ia_enrichment_unit1", immersiveatomic.common.multiblock.MultiblockEnrichmentUnit.instance),
				text("ia_enrichment_unit2"), text("ia_enrichment_unit3"), text("ia_enrichment_unit4"),
				new ManualPageMultiblock(manual, "ia_enrichment_unit10", immersiveatomic.common.multiblock.MultiblockEnrichmentUnit.MODULE),
				text("ia_enrichment_unit5"), text("ia_enrichment_unit6"),
				table("ia_enrichment_unit7", () -> new Object[]{seconds(TileEnrichmentUnit.SPIN_UP_TICKS), TileEnrichmentUnit.SPIN_UP_ENERGY,
						seconds(TileEnrichmentUnit.CYCLE_TICKS), TileEnrichmentUnit.ENERGY, TileEnrichmentUnit.HOLD_ENERGY, TileEnrichmentUnit.IDLE_ENERGY}),
				table("ia_enrichment_unit8"),
				table("ia_enrichment_unit9"));
		add("ia_deconversion_unit", ENRICHMENT,
				text("ia_deconversion_unit0"),
				new ManualPageMultiblock(manual, "ia_deconversion_unit1", immersiveatomic.common.multiblock.MultiblockDeconversionUnit.instance),
				text("ia_deconversion_unit2"), text("ia_deconversion_unit3"), text("ia_deconversion_unit4"),
				table("ia_deconversion_unit5", () -> new Object[]{seconds(TileDeconversionUnit.CYCLE_TICKS), TileDeconversionUnit.ENERGY_PER_TICK, seconds(TileDeconversionUnit.CLOGGED_TICKS), TileDeconversionUnit.IDLE_PER_TICK}),
				table("ia_deconversion_unit6", () -> new Object[]{TileDeconversionUnit.UF6_PER_CYCLE, TileDeconversionUnit.STEAM_PER_CYCLE, TileDeconversionUnit.OXIDE_PER_CYCLE, TileDeconversionUnit.HF_PER_CYCLE,
						TileDeconversionUnit.DUST_FULL, TileDeconversionUnit.STEAM_PER_CLEANING, TileDeconversionUnit.OXIDE_PER_CLEANING}));
	}

	// ---------- Line 3: the fuel (machines to come) ----------
	static void fuel()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("ia_fuel_items0"));
		items(p, "ia_fuel_items1", IAFuel.items());
		entry("ia_fuel_items", FUEL, p);
		if(IARelease.PREVIEW)
			add("ia_reconversion_unit", FUEL,
				text("ia_reconversion_unit0"),
				new ManualPageMultiblock(manual, "ia_reconversion_unit1", immersiveatomic.common.multiblock.MultiblockFuelLine.ALL[immersiveatomic.common.multiblock.FuelLineStructure.RECONVERSION.kind()]),
				text("ia_reconversion_unit2"), text("ia_reconversion_unit3"), text("ia_reconversion_unit4"));
		add("ia_fuel_dev", FUEL, text("ia_fuel_dev0"), text("ia_fuel_dev1"));
	}

	// ---------- Line 4: the reactor (in development) ----------
	static void reactor()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("ia_reactor_items0"));
		items(p, "ia_reactor_items1", IAFuel.itemFuelElement, IAFuel.itemHafniumControlRod);
		entry("ia_reactor_items", REACTOR, p);
		add("ia_reactor_dev", REACTOR, text("ia_reactor_dev0"), text("ia_reactor_dev1"));
	}

	// ---------- Line 5: power generation (in development) ----------
	static void power()
	{
		add("ia_power_items", POWER, text("ia_power_items0"));
		add("ia_power_dev", POWER, text("ia_power_dev0"));
	}

	// ---------- Control and automation: the computers ----------
	static void control()
	{
		List<IManualPage> p = new ArrayList<>();
		p.add(text("ia_control_items0"));
		items(p, "ia_control_items1", IAContent.itemComputerParts);
		items(p, "ia_control_items2", IAContent.itemComputerDevices);
		items(p, "ia_control_items3", IAContent.itemConduit, IAContent.itemDataCoil, IAContent.itemLinkConnector, IAContent.itemLinkRelay);
		entry("ia_control_items", CONTROL, p);
		p = new ArrayList<>();
		p.add(text("ia_console_modules0"));
		List<Item> commands = new ArrayList<>(), indicators = new ArrayList<>(), text = new ArrayList<>();
		for(Item m : IAContent.itemPanelModules)
		{
			int kind = ((immersiveatomic.common.item.ItemPanelModule)m).kind;
			(kind == 0 ? commands : kind == 1 ? indicators : text).add(m);
		}
		items(p, "ia_console_modules1", commands.toArray(new Item[0]));
		items(p, "ia_console_modules2", indicators.toArray(new Item[0]));
		items(p, "ia_console_modules3", text.toArray(new Item[0]));
		entry("ia_console_modules", CONTROL, p);
		for(immersiveatomic.common.multiblock.MultiblockComputer m : immersiveatomic.common.multiblock.MultiblockComputer.ALL)
			add("ia_" + m.structure.name, CONTROL, new ManualPageMultiblock(manual, "ia_" + m.structure.name + "0", m));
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
		return OilWear.perCycle(OilWear.scaled(TileMetalExtractor.batchEnergy(plate), TileMetalExtractor.OIL_WEAR));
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
			if(i != null && !IARelease.hidden(i))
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
