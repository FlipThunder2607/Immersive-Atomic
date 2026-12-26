package immersiveatomic.client.jei;

import immersiveatomic.common.block.TileChemicalProcessor;

import java.util.Collections;

import immersiveatomic.client.GuiChemicalProcessor;
import immersiveatomic.client.GuiChemicalSeparator;
import immersiveatomic.client.GuiFilterPress;
import immersiveatomic.client.GuiIndustrialDryer;
import immersiveatomic.client.GuiStandard;
import immersiveatomic.client.GuiSulfuricAcidUnit;
import immersiveatomic.client.GuiMetalExtractor;
import immersiveatomic.client.GuiPrecipitationUnit;
import immersiveatomic.common.IAContent;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

/** Found by JEI only (nothing else loads this class): recipe pages, machines, arrows of the interfaces, item notes. */
@JEIPlugin
public class IAJeiPlugin implements IModPlugin
{
	@Override
	public void registerCategories(IRecipeCategoryRegistration registry)
	{
		registry.addRecipeCategories(new ChemicalProcessorCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new FilterPressCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new ChemicalSeparatorCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new MetalExtractorCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new PrecipitationUnitCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new IndustrialDryerCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new InstrumentationWorkbenchCategory(registry.getJeiHelpers().getGuiHelper()));
		if(immersiveatomic.common.IARelease.PREVIEW)
			registry.addRecipeCategories(new AssemblyStationCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new SulfuricAcidUnitCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new HFKilnCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new DeconversionUnitCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new AchesonFurnaceCategory(registry.getJeiHelpers().getGuiHelper()));
		if(immersiveatomic.common.IARelease.PREVIEW)
			registry.addRecipeCategories(new ReconversionUnitCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new ReductionUnitCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new HydrofluorinatorCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new DownsCellCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new DistillerCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new NeutralizerCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new FluorinationUnitCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new EnrichmentUnitCategory(registry.getJeiHelpers().getGuiHelper()));
		registry.addRecipeCategories(new ElectrolyzerCategory(registry.getJeiHelpers().getGuiHelper()));
	}

	/** Liquids with recipe pages now (our machines, IE's Mixer), not the "coming later" note. */
	static boolean hasRecipes(Fluid f)
	{
		return f == IAContent.fluidSolvent || f == IAContent.fluidStrippingSolution || f == IAContent.fluidPurifiedSolution || f == IAContent.fluidEffluent
				|| f == IAContent.fluidSludge || f == IAContent.fluidDepletedEffluent
				|| f == IAContent.fluidSulfuricAcid || f == IAContent.fluidSteam || f == IAContent.fluidHydrofluoricAcid
				|| f == IAContent.fluidHydrogen || f == IAContent.fluidOxygen || f == immersiveatomic.common.IAPlantFluids.heavyWater || f == immersiveatomic.common.IAPlantFluids.liquidSodium || f == immersiveatomic.common.IAPlantFluids.chlorine || f == immersiveatomic.common.IAPlantFluids.dephenolizedCreosote || f == IAContent.fluidUF6
				|| f == IAContent.fluidUF6Low || f == IAContent.fluidUF6Medium || f == IAContent.fluidUF6High || f == IAContent.fluidUF6VeryHigh || f == IAContent.fluidUF6Depleted;
	}

	/**
	 * Our items and fluids in the creative tab's order. JEI numbers each item the first time it sees it and sorts a mod's by that number; this runs
	 * before its own list, so the numbers are the catalogue's. JEI has no API for it: should a version differ, its own order stays.
	 */
	private static void order(IModRegistry registry)
	{
		try
		{
			mezz.jei.startup.IModIdHelper mods = mezz.jei.startup.ForgeModIdHelper.getInstance();
			mezz.jei.ingredients.IngredientListElementFactory.createList(registry.getIngredientRegistry(), VanillaTypes.ITEM, immersiveatomic.common.IACatalog.stacks(), mods);
			java.util.List<FluidStack> fluids = new java.util.ArrayList<>();
			for(Fluid f : immersiveatomic.common.IACatalog.fluidOrder())
				fluids.add(new FluidStack(f, 1000));
			mezz.jei.ingredients.IngredientListElementFactory.createList(registry.getIngredientRegistry(), VanillaTypes.FLUID, fluids, mods);
		}
		catch(LinkageError | RuntimeException e)
		{
			immersiveatomic.ImmersiveAtomic.logger.warn("JEI keeps its own order for our items: " + e);
		}
	}

	@Override
	public void register(IModRegistry registry)
	{
		order(registry);
		// JEI lists every registered item, in a creative tab or not
		for(Item item : immersiveatomic.common.IARelease.hiddenItems())
			registry.getJeiHelpers().getIngredientBlacklist().addIngredientToBlacklist(new ItemStack(item));
		registry.addRecipes(java.util.Arrays.asList(new ChemicalProcessorRecipe(false), new ChemicalProcessorRecipe(true), new ChemicalProcessorRecipe(true, true),
				new ChemicalProcessorRecipe(false, false, TileChemicalProcessor.MAT_ZIRCONIUM),
				new ChemicalProcessorRecipe(false, false, TileChemicalProcessor.MAT_BORON),
				new ChemicalProcessorRecipe(false, false, TileChemicalProcessor.MAT_SILICA),
				new ChemicalProcessorRecipe(false, false, TileChemicalProcessor.MAT_PHOSPHATE), new ChemicalProcessorRecipe(false, false, TileChemicalProcessor.MAT_SODA),
				new ChemicalProcessorRecipe(false, false, TileChemicalProcessor.MAT_TCP), new ChemicalProcessorRecipe(false, false, TileChemicalProcessor.MAT_HYDROGENATION),
				new ChemicalProcessorRecipe(false, false, TileChemicalProcessor.MAT_SAPONIFICATION), new ChemicalProcessorRecipe(false, false, TileChemicalProcessor.MAT_DEGUMMING),
				new ChemicalProcessorRecipe(false, false, TileChemicalProcessor.MAT_NEUTRALIZATION)),
				ChemicalProcessorCategory.UID);
		ItemStack machine = new ItemStack(IAContent.itemChemicalProcessor);
		registry.addRecipeCatalyst(machine, ChemicalProcessorCategory.UID);
		// Clicking the arrow of the interface shows the recipes, like IE's machines
		registry.addRecipeClickArea(GuiChemicalProcessor.class, GuiChemicalProcessor.ARROW_X, GuiChemicalProcessor.ARROW_Y, GuiChemicalProcessor.ARROW_W, GuiChemicalProcessor.ARROW_H, ChemicalProcessorCategory.UID);
		registry.addIngredientInfo(machine, VanillaTypes.ITEM, "jei.immersiveatomic.chemical_processor.info");

		registry.addRecipes(java.util.Arrays.asList(new FilterPressRecipe(FilterPressRecipe.SLURRY), new FilterPressRecipe(FilterPressRecipe.SLUDGE), new FilterPressRecipe(FilterPressRecipe.CLAY_OIL), new FilterPressRecipe(FilterPressRecipe.PHOSPHORIC)), FilterPressCategory.UID);
		ItemStack press = new ItemStack(IAContent.itemFilterPress);
		registry.addRecipeCatalyst(press, FilterPressCategory.UID);
		registry.addRecipeClickArea(GuiFilterPress.class, GuiFilterPress.ARROW_X, GuiStandard.ARROW_Y, GuiStandard.ARROW_W, GuiStandard.ARROW_H, FilterPressCategory.UID);
		registry.addIngredientInfo(press, VanillaTypes.ITEM, "jei.immersiveatomic.filter_press.info");
		registry.addRecipes(java.util.Arrays.asList(new ChemicalSeparatorRecipe(), new ChemicalSeparatorRecipe(immersiveatomic.common.block.TileChemicalSeparator.MAT_ZIRCONIUM),
				new ChemicalSeparatorRecipe(immersiveatomic.common.block.TileChemicalSeparator.MAT_CRESOL)),
				ChemicalSeparatorCategory.UID);
		ItemStack separator = new ItemStack(IAContent.itemChemicalSeparator);
		registry.addRecipeCatalyst(separator, ChemicalSeparatorCategory.UID);
		registry.addRecipeClickArea(GuiChemicalSeparator.class, GuiChemicalSeparator.ARROW_X, GuiStandard.ARROW_Y, GuiStandard.ARROW_W, GuiStandard.ARROW_H, ChemicalSeparatorCategory.UID);
		registry.addIngredientInfo(separator, VanillaTypes.ITEM, "jei.immersiveatomic.chemical_separator.info");
		registry.addRecipes(java.util.Arrays.asList(new MetalExtractorRecipe(IAContent.itemElectrodeSteel), new MetalExtractorRecipe(IAContent.itemElectrodeLeadSilver),
				new MetalExtractorRecipe(IAContent.itemElectrodeElectrum)), MetalExtractorCategory.UID);
		ItemStack extractor = new ItemStack(IAContent.itemMetalExtractor);
		registry.addRecipeCatalyst(extractor, MetalExtractorCategory.UID);
		// Clicking the vat of the interface shows the recipe
		registry.addRecipeClickArea(GuiMetalExtractor.class, GuiMetalExtractor.ARROW_X, GuiStandard.ARROW_Y, GuiStandard.ARROW_W, GuiStandard.ARROW_H, MetalExtractorCategory.UID);
		registry.addIngredientInfo(extractor, VanillaTypes.ITEM, "jei.immersiveatomic.metal_extractor.info");
		java.util.List<PrecipitationUnitRecipe> precipitationRecipes = new java.util.ArrayList<>();
		for(int m = 0; m < immersiveatomic.common.block.TilePrecipitationUnit.MATERIALS; m++)
			precipitationRecipes.add(new PrecipitationUnitRecipe(m));
		registry.addRecipes(precipitationRecipes, PrecipitationUnitCategory.UID);
		ItemStack precipitation = new ItemStack(IAContent.itemPrecipitationUnit);
		registry.addRecipeCatalyst(precipitation, PrecipitationUnitCategory.UID);
		// Clicking the agitated tank of the interface shows the recipe
		registry.addRecipeClickArea(GuiPrecipitationUnit.class, GuiPrecipitationUnit.ARROW_X, GuiStandard.ARROW_Y, GuiStandard.ARROW_W, GuiStandard.ARROW_H, PrecipitationUnitCategory.UID);
		registry.addIngredientInfo(precipitation, VanillaTypes.ITEM, "jei.immersiveatomic.precipitation_unit.info");
		registry.addRecipes(java.util.Arrays.asList(new IndustrialDryerCategory.Recipe(false), new IndustrialDryerCategory.Recipe(true)), IndustrialDryerCategory.UID);
		registry.addRecipes(InstrumentationWorkbenchCategory.recipes(), InstrumentationWorkbenchCategory.UID);
		registry.addRecipeCatalyst(new ItemStack(immersiveatomic.common.IAAssembly.itemInstrumentationWorkbench), InstrumentationWorkbenchCategory.UID);
		// the Modular Assembly Station: every item it makes, with blueprint, jig and modules
		if(immersiveatomic.common.IARelease.PREVIEW)
		{
			registry.addRecipes(AssemblyStationCategory.recipes(), AssemblyStationCategory.UID);
			registry.addRecipeCatalyst(new ItemStack(IAContent.itemAssemblyStation), AssemblyStationCategory.UID);
			registry.addIngredientInfo(new ItemStack(IAContent.itemAssemblyStation), VanillaTypes.ITEM, "jei.immersiveatomic.assembly_station.info");
		}
		ItemStack dryer = new ItemStack(IAContent.itemIndustrialDryer);
		registry.addRecipeCatalyst(dryer, IndustrialDryerCategory.UID);
		registry.addRecipeClickArea(GuiIndustrialDryer.class, GuiIndustrialDryer.ARROW_X, GuiStandard.ARROW_Y + GuiIndustrialDryer.ROW_DOWN, GuiStandard.ARROW_W, GuiStandard.ARROW_H, IndustrialDryerCategory.UID);
		registry.addIngredientInfo(dryer, VanillaTypes.ITEM, "jei.immersiveatomic.industrial_dryer.info");
		// Sulfur in any form: one cycle per dust, nine in one long cycle per block (only the forms some mod has)
		java.util.List<SulfuricAcidUnitRecipe> acid = new java.util.ArrayList<>();
		for(boolean block : new boolean[]{false, true})
			if(new SulfuricAcidUnitRecipe(block).hasSulfur())
				acid.add(new SulfuricAcidUnitRecipe(block));
		registry.addRecipes(acid, SulfuricAcidUnitCategory.UID);
		ItemStack acidUnit = new ItemStack(IAContent.itemSulfuricAcidUnit);
		registry.addRecipeCatalyst(acidUnit, SulfuricAcidUnitCategory.UID);
		// Clicking the converter of the interface shows the recipes
		registry.addRecipeClickArea(GuiSulfuricAcidUnit.class, GuiSulfuricAcidUnit.ARROW_X, GuiStandard.ARROW_Y, GuiStandard.ARROW_W, GuiStandard.ARROW_H, SulfuricAcidUnitCategory.UID);
		registry.addIngredientInfo(acidUnit, VanillaTypes.ITEM, "jei.immersiveatomic.sulfuric_acid_unit.info");
		registry.addIngredientInfo(new FluidStack(IAContent.fluidSteam, 1000), VanillaTypes.FLUID, "jei.immersiveatomic.steam.info");
		java.util.List<EnrichmentUnitCategory.Recipe> grades = new java.util.ArrayList<>();
		for(int grade = 0; grade < immersiveatomic.common.block.TileEnrichmentUnit.GRADES; grade++)
			grades.add(new EnrichmentUnitCategory.Recipe(grade));
		registry.addRecipes(grades, EnrichmentUnitCategory.UID);
		registry.addRecipeCatalyst(new ItemStack(IAContent.itemEnrichmentUnit), EnrichmentUnitCategory.UID);
		registry.addIngredientInfo(new ItemStack(IAContent.itemEnrichmentUnit), VanillaTypes.ITEM, "jei.immersiveatomic.enrichment_unit.info");
		registry.addRecipeClickArea(immersiveatomic.client.GuiEnrichmentUnit.class, immersiveatomic.client.GuiEnrichmentUnit.ARROW_X, GuiStandard.ARROW_Y + immersiveatomic.client.GuiEnrichmentUnit.ROW_DOWN, GuiStandard.ARROW_W, GuiStandard.ARROW_H, EnrichmentUnitCategory.UID);
		registry.addRecipes(Collections.singletonList(new ReductionUnitCategory.Recipe()), ReductionUnitCategory.UID);
		registry.addRecipeCatalyst(new ItemStack(IAContent.itemReductionUnit), ReductionUnitCategory.UID);
		registry.addRecipeClickArea(immersiveatomic.client.GuiReductionUnit.class, immersiveatomic.client.GuiReductionUnit.ARROW_X, GuiStandard.ARROW_Y, GuiStandard.ARROW_W, GuiStandard.ARROW_H, ReductionUnitCategory.UID);
		registry.addIngredientInfo(new ItemStack(IAContent.itemReductionUnit), VanillaTypes.ITEM, "jei.immersiveatomic.reduction_unit.info");
		registry.addRecipes(Collections.singletonList(new HydrofluorinatorCategory.Recipe()), HydrofluorinatorCategory.UID);
		registry.addRecipeCatalyst(new ItemStack(IAContent.itemHydrofluorinator), HydrofluorinatorCategory.UID);
		registry.addRecipeClickArea(immersiveatomic.client.GuiHydrofluorinator.class, immersiveatomic.client.GuiHydrofluorinator.ARROW_X, GuiStandard.ARROW_Y + immersiveatomic.client.GuiHydrofluorinator.ROW_DOWN, GuiStandard.ARROW_W, GuiStandard.ARROW_H, HydrofluorinatorCategory.UID);
		registry.addIngredientInfo(new ItemStack(IAContent.itemHydrofluorinator), VanillaTypes.ITEM, "jei.immersiveatomic.hydrofluorinator.info");
		registry.addRecipes(java.util.Arrays.asList(new DownsCellCategory.Recipe(false), new DownsCellCategory.Recipe(true)), DownsCellCategory.UID);
		registry.addRecipeCatalyst(new ItemStack(IAContent.itemDownsCell), DownsCellCategory.UID);
		registry.addRecipeClickArea(immersiveatomic.client.GuiDownsCell.class, immersiveatomic.client.GuiDownsCell.ARROW_X, GuiStandard.ARROW_Y + immersiveatomic.client.GuiDownsCell.ROW_DOWN, GuiStandard.ARROW_W, GuiStandard.ARROW_H, DownsCellCategory.UID);
		registry.addIngredientInfo(new ItemStack(IAContent.itemDownsCell), VanillaTypes.ITEM, "jei.immersiveatomic.downs_cell.info");
		registry.addRecipes(java.util.Arrays.asList(new DistillerCategory.Recipe(false, false), new DistillerCategory.Recipe(false, true), new DistillerCategory.Recipe(true, true)), DistillerCategory.UID);
		registry.addRecipeCatalyst(new ItemStack(IAContent.itemDistiller), DistillerCategory.UID);
		registry.addRecipeClickArea(immersiveatomic.client.GuiDistiller.class, immersiveatomic.client.GuiDistiller.ARROW_X, GuiStandard.ARROW_Y + immersiveatomic.client.GuiDistiller.ROW_DOWN, GuiStandard.ARROW_W, GuiStandard.ARROW_H, DistillerCategory.UID);
		registry.addIngredientInfo(new ItemStack(IAContent.itemDistiller), VanillaTypes.ITEM, "jei.immersiveatomic.distiller.info");
		registry.addIngredientInfo(new FluidStack(immersiveatomic.common.IAPlantFluids.liquidSodium, 1000), VanillaTypes.FLUID, "jei.immersiveatomic.liquid_sodium.info");
		registry.addIngredientInfo(new FluidStack(immersiveatomic.common.IAPlantFluids.chlorine, 1000), VanillaTypes.FLUID, "jei.immersiveatomic.chlorine.info");
		for(int kind = 0; kind < immersiveatomic.common.block.TileNeutralizer.RESIDUES; kind++)
			registry.addRecipes(Collections.singletonList(new NeutralizerCategory.Recipe(kind)), NeutralizerCategory.UID);
		registry.addRecipeCatalyst(new ItemStack(IAContent.itemNeutralizer), NeutralizerCategory.UID);
		registry.addRecipeClickArea(immersiveatomic.client.GuiNeutralizer.class, immersiveatomic.client.GuiNeutralizer.ARROW_X, GuiStandard.ARROW_Y, GuiStandard.ARROW_W, GuiStandard.ARROW_H, NeutralizerCategory.UID);
		registry.addIngredientInfo(new ItemStack(IAContent.itemNeutralizer), VanillaTypes.ITEM, "jei.immersiveatomic.neutralizer.info");
		registry.addRecipes(Collections.singletonList(new FluorinationUnitCategory.Recipe()), FluorinationUnitCategory.UID);
		registry.addRecipeCatalyst(new ItemStack(IAContent.itemFluorinationUnit), FluorinationUnitCategory.UID);
		registry.addRecipeClickArea(immersiveatomic.client.GuiFluorinationUnit.class, immersiveatomic.client.GuiFluorinationUnit.ARROW_X, GuiStandard.ARROW_Y + immersiveatomic.client.GuiFluorinationUnit.ROW_DOWN, GuiStandard.ARROW_W, GuiStandard.ARROW_H, FluorinationUnitCategory.UID);
		registry.addIngredientInfo(new ItemStack(IAContent.itemFluorinationUnit), VanillaTypes.ITEM, "jei.immersiveatomic.fluorination_unit.info");
		registry.addRecipes(java.util.Arrays.asList(new HFKilnCategory.Recipe(false), new HFKilnCategory.Recipe(true)), HFKilnCategory.UID);
		ItemStack kiln = new ItemStack(IAContent.itemHFKiln);
		registry.addRecipeCatalyst(kiln, HFKilnCategory.UID);
		// Clicking the drum of the interface shows the recipe
		registry.addRecipeClickArea(immersiveatomic.client.GuiHFKiln.class, immersiveatomic.client.GuiHFKiln.ARROW_X, GuiStandard.ARROW_Y + immersiveatomic.client.GuiHFKiln.ROW_DOWN, GuiStandard.ARROW_W, GuiStandard.ARROW_H, HFKilnCategory.UID);
		registry.addIngredientInfo(kiln, VanillaTypes.ITEM, "jei.immersiveatomic.hf_kiln.info");
		if(immersiveatomic.common.IARelease.PREVIEW)
		{
			registry.addRecipes(ReconversionUnitCategory.recipes(registry.getJeiHelpers().getGuiHelper()), ReconversionUnitCategory.UID);
			registry.addRecipeCatalyst(new ItemStack(IAContent.itemReconversionUnit), ReconversionUnitCategory.UID);
			// Clicking the progress bar on the screen shows the recipes
			registry.addRecipeClickArea(immersiveatomic.client.GuiReconversionUnit.class, immersiveatomic.client.GuiReconversionUnit.SX + 4,
					immersiveatomic.client.GuiReconversionUnit.SY + immersiveatomic.client.GuiReconversionUnit.BAR_Y, immersiveatomic.client.GuiReconversionUnit.BAR_W, 6, ReconversionUnitCategory.UID);
			registry.addIngredientInfo(new ItemStack(IAContent.itemReconversionUnit), VanillaTypes.ITEM, "jei.immersiveatomic.reconversion_unit.info");
		}
		registry.addRecipes(Collections.singletonList(new DeconversionUnitCategory.Recipe()), DeconversionUnitCategory.UID);
		ItemStack deconversion = new ItemStack(IAContent.itemDeconversionUnit);
		registry.addRecipeCatalyst(deconversion, DeconversionUnitCategory.UID);
		// Clicking the kiln of the interface shows the recipe
		registry.addRecipeClickArea(immersiveatomic.client.GuiDeconversionUnit.class, immersiveatomic.client.GuiDeconversionUnit.ARROW_X, immersiveatomic.client.GuiDeconversionUnit.ARROW_Y,
				immersiveatomic.client.GuiDeconversionUnit.ARROW_W, immersiveatomic.client.GuiDeconversionUnit.ARROW_H, DeconversionUnitCategory.UID);
		registry.addIngredientInfo(deconversion, VanillaTypes.ITEM, "jei.immersiveatomic.deconversion_unit.info");
		registry.addRecipes(immersiveatomic.common.AchesonRecipe.RECIPES.stream().map(AchesonFurnaceCategory.Recipe::new).collect(java.util.stream.Collectors.toList()),
				AchesonFurnaceCategory.UID);
		registry.addRecipeCatalyst(new ItemStack(IAContent.itemAchesonFurnace), AchesonFurnaceCategory.UID);
		registry.addRecipeClickArea(immersiveatomic.client.GuiAchesonFurnace.class, immersiveatomic.client.GuiAchesonFurnace.ARROW_X,
				immersiveatomic.client.GuiAchesonFurnace.ARROW_Y, immersiveatomic.client.GuiAchesonFurnace.ARROW_W,
				immersiveatomic.client.GuiAchesonFurnace.ARROW_H, AchesonFurnaceCategory.UID);
		registry.addIngredientInfo(new FluidStack(IAContent.fluidHydrofluoricAcid, 1000), VanillaTypes.FLUID, "jei.immersiveatomic.hydrofluoric_acid.info");
		registry.addIngredientInfo(new FluidStack(IAContent.fluidDiluteHydrofluoricAcid, 1000), VanillaTypes.FLUID, "jei.immersiveatomic.dilute_hydrofluoric_acid.info");
		registry.addRecipes(ElectrolyzerCategory.recipes(), ElectrolyzerCategory.UID);
		ItemStack electrolyzer = new ItemStack(IAContent.itemElectrolyzer);
		registry.addRecipeCatalyst(electrolyzer, ElectrolyzerCategory.UID);
		// Clicking the cell stacks of the interface shows the recipes
		registry.addRecipeClickArea(immersiveatomic.client.GuiElectrolyzer.class, immersiveatomic.client.GuiElectrolyzer.ARROW_X, GuiStandard.ARROW_Y, GuiStandard.ARROW_W, GuiStandard.ARROW_H, ElectrolyzerCategory.UID);
		for(Item item : new Item[]{IAContent.itemFluoriteOre, IAContent.itemFluorite, IAContent.itemFluoriteDust, IAContent.itemGypsum, IAContent.itemPlaster,
				IAContent.itemUraniumDioxide, IAContent.itemGreenSalt, IAContent.itemFluorinationAsh, IAContent.itemDepletedUraniumOxide, IAContent.itemDepletedUraniumIngot})
			registry.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM, "jei." + item.getTranslationKey().substring(5) + ".info");
		for(Item item : immersiveatomic.common.IARawMaterials.infoItems())
			registry.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM, "jei." + item.getTranslationKey().substring(5) + ".info");
		for(Item item : immersiveatomic.common.IAAssembly.infoItems())
			registry.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM, "jei." + item.getTranslationKey().substring(5) + ".info");
		registry.addIngredientInfo(new ItemStack(IAContent.itemConcentrateDrum), VanillaTypes.ITEM, "jei.immersiveatomic.concentrate_drum.info");
		registry.addIngredientInfo(new ItemStack(IAContent.itemAgglomerateBlock), VanillaTypes.ITEM, "jei.immersiveatomic.agglomerate_block.info");
		registry.addIngredientInfo(new ItemStack(IAContent.itemAgglomerateTile), VanillaTypes.ITEM, "jei.immersiveatomic.agglomerate_tile.info");
		registry.addIngredientInfo(new ItemStack(IAContent.itemAgglomerateBricks), VanillaTypes.ITEM, "jei.immersiveatomic.agglomerate_bricks.info");

		// What each of our materials is for
		registry.addIngredientInfo(new ItemStack(IAContent.itemFilter), VanillaTypes.ITEM, "jei.immersiveatomic.filter.info");
		registry.addIngredientInfo(new ItemStack(IAContent.itemReagent), VanillaTypes.ITEM, "jei.immersiveatomic.processing_reagent.info");
		registry.addIngredientInfo(new ItemStack(IAContent.itemResidue), VanillaTypes.ITEM, "jei.immersiveatomic.wet_mineral_residue.info");
		registry.addIngredientInfo(new ItemStack(IAContent.itemNeutralizedResidue), VanillaTypes.ITEM, "jei.immersiveatomic.neutralized_residue.info");
		registry.addIngredientInfo(new ItemStack(IAContent.itemMixedDeposit), VanillaTypes.ITEM, "jei.immersiveatomic.mixed_metal_deposit.info");
		for(Item plate : new Item[]{IAContent.itemElectrodeSteel, IAContent.itemElectrodeLeadSilver, IAContent.itemElectrodeElectrum})
			registry.addIngredientInfo(new ItemStack(plate), VanillaTypes.ITEM, "jei.immersiveatomic.electrode.info");
		registry.addIngredientInfo(new FluidStack(IAContent.fluidDepletedEffluent, 1000), VanillaTypes.FLUID, "jei.immersiveatomic.depleted_effluent.info");
		registry.addIngredientInfo(new FluidStack(IAContent.fluidSlurry, 1000), VanillaTypes.FLUID, "jei.immersiveatomic.uranium_slurry.info");
		registry.addIngredientInfo(new FluidStack(IAContent.fluidCrudeSolution, 1000), VanillaTypes.FLUID, "jei.immersiveatomic.crude_uranium_solution.info");
		// Next stages of the line: registered already, no machine uses them yet
		for(Item item : new Item[]{IAContent.itemQuicklime, IAContent.itemCalciumChloride, IAContent.itemCake, IAContent.itemAgglomerate, IAContent.itemPrecipitatingAgent,
				IAContent.itemWetConcentrate, IAContent.itemYellowcake})
			registry.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM, "jei." + item.getTranslationKey().substring(5) + ".info");
		// The electronic and relay modules have a recipe and a use now (the Control Engineering block); the rest wait for the computers
		for(Item item : IAContent.itemComputerParts)
			registry.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM, item == IAContent.itemComputerParts[0] || item == IAContent.itemComputerParts[1]
					? "jei." + item.getTranslationKey().substring(5) + ".info" : "jei.immersiveatomic.computer_part.info");
		for(Item item : new Item[]{IAContent.itemLeadedGlass, IAContent.itemRemoteManipulator, IAContent.itemPrecisionBearing,
				IAContent.itemRadiationDetector, IAContent.itemPortableCounter, IAContent.itemDosimeterPen, IAContent.itemTestSource})
			registry.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM, "jei." + item.getTranslationKey().substring(5) + ".info");
		for(Item item : new Item[]{IAContent.itemLinkConnector, IAContent.itemLinkRelay})
			registry.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM, "jei.immersiveatomic.computer_part.info");
		for(Item item : IAContent.itemEngineering)
			registry.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM, "jei." + item.getTranslationKey().substring(5) + ".info");
		registry.addIngredientInfo(new ItemStack(IAContent.itemNuclearGraphite), VanillaTypes.ITEM, "jei.immersiveatomic.nuclear_graphite.info");
		registry.addIngredientInfo(new ItemStack(IAContent.itemUHPElectrode), VanillaTypes.ITEM, "jei.immersiveatomic.uhp_electrode.info");
		registry.addIngredientInfo(new FluidStack(IAContent.fluidSludge, 1000), VanillaTypes.FLUID, "jei.immersiveatomic.neutralized_sludge.info");
		for(Fluid fluid : IAContent.fluids)
			if(fluid != IAContent.fluidSlurry && fluid != IAContent.fluidCrudeSolution)
				if(!hasRecipes(fluid))
					registry.addIngredientInfo(new FluidStack(fluid, 1000), VanillaTypes.FLUID, "jei.immersiveatomic.fluid_upcoming.info");
	}
}
