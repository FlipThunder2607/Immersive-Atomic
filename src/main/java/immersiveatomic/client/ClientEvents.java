package immersiveatomic.client;

import java.util.Map;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.INContent;
import immersiveatomic.common.block.BlockChemicalProcessor;
import immersiveatomic.common.block.MachinePartBlock;
import immersiveatomic.common.block.TileChemicalProcessor;
import immersiveatomic.common.block.TileChemicalSeparator;
import immersiveatomic.common.block.TileFilterPress;
import immersiveatomic.common.block.TileIndustrialDryer;
import immersiveatomic.common.block.TileMetalExtractor;
import immersiveatomic.common.block.TilePrecipitationUnit;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID, value = Side.CLIENT)
public class ClientEvents
{
	/** Leaving a server: the machines go back to this game's own config (the server had sent its modifiers, MachineSettings). */
	@SubscribeEvent
	public static void onDisconnect(net.minecraftforge.fml.common.network.FMLNetworkEvent.ClientDisconnectionFromServerEvent event)
	{
		Minecraft.getMinecraft().addScheduledTask(immersiveatomic.common.MachineSettings::applyLocal);
	}

	@SubscribeEvent
	public static void onModelRegistry(ModelRegistryEvent event)
	{
		// The placed fluids use Forge's fluid model, one variant per fluid in blockstates/fluid.json
		for(net.minecraft.block.Block b : INContent.fluidBlocks)
		{
			String name = b.getRegistryName().getPath();
			ModelLoader.setCustomStateMapper(b, new net.minecraft.client.renderer.block.statemap.StateMapperBase()
			{
				@Override
				protected ModelResourceLocation getModelResourceLocation(net.minecraft.block.state.IBlockState state)
				{
					return new ModelResourceLocation(immersiveatomic.ImmersiveAtomic.MODID + ":fluid", name);
				}
			});
		}
		// The formed unit is drawn from models/block/obj/*.obj
		ModelLoaderRegistry.registerLoader(MachineObjLoader.INSTANCE);
		ModelLoader.setCustomModelResourceLocation(INContent.itemChemicalProcessor, 0, new ModelResourceLocation(INContent.itemChemicalProcessor.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemFilterPress, 0, new ModelResourceLocation(INContent.itemFilterPress.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemChemicalSeparator, 0, new ModelResourceLocation(INContent.itemChemicalSeparator.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemMetalExtractor, 0, new ModelResourceLocation(INContent.itemMetalExtractor.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemPrecipitationUnit, 0, new ModelResourceLocation(INContent.itemPrecipitationUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemIndustrialDryer, 0, new ModelResourceLocation(INContent.itemIndustrialDryer.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemSulfuricAcidUnit, 0, new ModelResourceLocation(INContent.itemSulfuricAcidUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemHFKiln, 0, new ModelResourceLocation(INContent.itemHFKiln.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemElectrolyzer, 0, new ModelResourceLocation(INContent.itemElectrolyzer.getRegistryName(), "inventory"));
		for(Item item : INContent.itemComputerMachines)
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemConversionUnit, 0, new ModelResourceLocation(INContent.itemConversionUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemEnrichmentUnit, 0, new ModelResourceLocation(INContent.itemEnrichmentUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemEnrichmentUnit4, 0, new ModelResourceLocation(INContent.itemEnrichmentUnit4.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemEnrichmentUnit6, 0, new ModelResourceLocation(INContent.itemEnrichmentUnit6.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemDeconversionUnit, 0, new ModelResourceLocation(INContent.itemDeconversionUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemAssemblyStation, 0, new ModelResourceLocation(INContent.itemAssemblyStation.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemReconversionUnit, 0, new ModelResourceLocation(INContent.itemReconversionUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemAchesonFurnace, 0, new ModelResourceLocation(INContent.itemAchesonFurnace.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemNuclearGraphite, 0, new ModelResourceLocation(INContent.itemNuclearGraphite.getRegistryName(), "inventory"));
		// The formed machines' whole models, for FormedPreview
		java.util.List<Item> previews = new java.util.ArrayList<>(java.util.Arrays.asList(INContent.itemChemicalProcessor, INContent.itemFilterPress, INContent.itemChemicalSeparator, INContent.itemMetalExtractor, INContent.itemPrecipitationUnit,
				INContent.itemIndustrialDryer, INContent.itemSulfuricAcidUnit, INContent.itemHFKiln, INContent.itemElectrolyzer, INContent.itemConversionUnit, INContent.itemEnrichmentUnit, INContent.itemEnrichmentUnit4, INContent.itemEnrichmentUnit6, INContent.itemDeconversionUnit, INContent.itemAssemblyStation, INContent.itemReconversionUnit, INContent.itemAchesonFurnace));
		previews.addAll(java.util.Arrays.asList(INContent.itemComputerMachines));
		// the Chemical Processing Unit's ends, drawn where no other machine is joined on (JoinedMachineModel)
		for(String end : new String[]{"left", "right"})
			for(net.minecraft.util.EnumFacing f : net.minecraft.util.EnumFacing.HORIZONTALS)
				for(boolean mirrored : new boolean[]{false, true})
					net.minecraft.client.renderer.block.model.ModelBakery.registerItemVariants(INContent.itemChemicalProcessor, processorEnd(end, f, mirrored));
		for(Item item : previews)
			net.minecraft.client.renderer.block.model.ModelBakery.registerItemVariants(item, new ModelResourceLocation(item.getRegistryName(), "preview"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemReagent, 0, new ModelResourceLocation(INContent.itemReagent.getRegistryName(), "inventory"));
		for(Item item : new Item[]{INContent.itemResidue, INContent.itemNeutralizedResidue, INContent.itemMixedDeposit, INContent.itemElectrodeSteel,
				INContent.itemElectrodeLeadSilver, INContent.itemElectrodeElectrum, INContent.itemQuicklime, INContent.itemCake, INContent.itemPrecipitatingAgent,
				INContent.itemWetConcentrate, INContent.itemYellowcake, INContent.itemAgglomerate, INContent.itemConcentrateDrum,
				INContent.itemAgglomerateBlock, INContent.itemAgglomerateTile, INContent.itemAgglomerateBricks, INContent.itemAgglomerateStairs, INContent.itemAgglomerateSlab,
				INContent.itemLeadedGlass, INContent.itemRemoteManipulator, INContent.itemPrecisionBearing, INContent.itemFluorite, INContent.itemFluoriteDust, INContent.itemGypsum, INContent.itemUraniumDioxide, INContent.itemGreenSalt, INContent.itemFluorinationAsh, INContent.itemDepletedUraniumOxide, INContent.itemDepletedUraniumIngot, INContent.itemPlaster, INContent.itemPlasterTile, INContent.itemPlasterBricks, INContent.itemPlasterSlab, INContent.itemPlasterStairs,
				INContent.itemFluoriteOre})
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		for(Item item : immersiveatomic.common.INCrops.items())
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		// The filled powder drum: one 3D model, the label by its grade
		Item drum = immersiveatomic.common.INFuel.itemEnrichedPowderDrum;
		ModelResourceLocation[] drums = new ModelResourceLocation[4];
		for(int grade = 0; grade < drums.length; grade++)
			drums[grade] = new ModelResourceLocation(drum.getRegistryName(), "inventory_" + grade);
		net.minecraft.client.renderer.block.model.ModelBakery.registerItemVariants(drum, drums);
		ModelLoader.setCustomMeshDefinition(drum, stack -> drums[immersiveatomic.common.item.ItemGraded.grade(stack)]);
		for(Item item : immersiveatomic.common.INRawMaterials.modelItems())
			if(item != drum)
				ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		for(Item item : INContent.itemEngineering)
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		for(Item item : INContent.itemComputerParts)
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		// The computers' single-block devices and the panel modules (items only)
		ModelLoader.setCustomModelResourceLocation(INContent.itemConduit, 0, new ModelResourceLocation(INContent.itemConduit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(INContent.itemDataCoil, 0, new ModelResourceLocation(INContent.itemDataCoil.getRegistryName(), "inventory"));
		for(Item item : INContent.itemComputerDevices)
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		for(Item item : INContent.itemPanelModules)
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		// The item shows the connector's 3D model, like IE's connectors
		for(Item item : new Item[]{INContent.itemLinkConnector, INContent.itemLinkRelay})
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		// Like IE's engineering: with CTM the placed blocks join into one surface (blockstates/engineering_ctm.json)
		if(Loader.isModLoaded("ctm"))
			for(Block block : INContent.blockEngineering)
				ModelLoader.setCustomStateMapper(block, new StateMapperBase()
				{
					@Override
					protected ModelResourceLocation getModelResourceLocation(IBlockState state)
					{
						return new ModelResourceLocation(ImmersiveAtomic.MODID + ":engineering_ctm", "block=" + state.getBlock().getRegistryName().getPath());
					}
				});
		// New, used and spent looks come from the "wear" property (models/item/filter.json)
		INContent.itemFilter.addWearProperty();
		ModelLoader.setCustomModelResourceLocation(INContent.itemFilter, 0, new ModelResourceLocation(INContent.itemFilter.getRegistryName(), "inventory"));
		// The wires in the conduits are baked into the chunk with the tray (ConduitBakedModel, wrapped in onModelBake)
		// Liquid behind the tank windows
		ClientRegistry.bindTileEntitySpecialRenderer(TileChemicalProcessor.class, new RenderChemicalProcessor());
		// Moving plates and actuators of the filter press
		ClientRegistry.bindTileEntitySpecialRenderer(TileFilterPress.class, new RenderFilterPress());
		// Liquid layers behind the settlers' sight glasses
		ClientRegistry.bindTileEntitySpecialRenderer(TileChemicalSeparator.class, new RenderChemicalSeparator());
		// HV wires from the controller to the plates' platform
		ClientRegistry.bindTileEntitySpecialRenderer(TileMetalExtractor.class, new RenderMetalExtractor());
		// The agitator turning and the batch in the agitated tank
		ClientRegistry.bindTileEntitySpecialRenderer(TilePrecipitationUnit.class, new RenderPrecipitationUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileHFKiln.class, new RenderHFKiln());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileDeconversionUnit.class, new RenderDeconversionUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileAchesonFurnace.class, new RenderAchesonFurnace());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileElectrolyzer.class, new RenderElectrolyzer());
		// what the Modular Assembly Station holds: the jig, its deposits, the modules in their places
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileAssemblyStation.class, new RenderAssemblyStation());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileReconversionUnit.class, new RenderReconversionUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TilePelletPress.class, new RenderPelletPress());
		// the IN Workbench: the chosen item drawn on the blueprint, the materials on the stone, the tape on its holder
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileINWorkbench.class, new RenderINWorkbench());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileSulfuricAcidUnit.class, new RenderSulfuricAcidUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileConversionUnit.class, new RenderConversionUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileEnrichmentUnit.class, new RenderEnrichmentUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileEnrichmentUnit4.class, new RenderEnrichmentUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileEnrichmentUnit6.class, new RenderEnrichmentUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(TileIndustrialDryer.class, new RenderIndustrialDryer());
	}

	static ModelResourceLocation processorEnd(String end, net.minecraft.util.EnumFacing facing, boolean mirrored)
	{
		return new ModelResourceLocation(INContent.itemChemicalProcessor.getRegistryName(), "end_" + end + "_" + facing.getName() + (mirrored ? "_mirrored" : ""));
	}

	/** Textures are stitched by now (the item variant of the blockstate names them all). */
	@SubscribeEvent
	public static void onModelBake(ModelBakeEvent event)
	{
		ModelLists.clear();
		RenderFilterPress.bake();
		RenderChemicalProcessor.bake();
		RenderChemicalSeparator.bake();
		RenderChemicalProcessor.GLOW.bake();
		RenderPrecipitationUnit.GLOW.bake();
		RenderMetalExtractor.bake();
		RenderPrecipitationUnit.bake();
		RenderAssemblyStation.bake();
		RenderReconversionUnit.bake();
		RenderPelletPress.bake();
		RenderHFKiln.bake();
		RenderHFKiln.GLOW.bake();
		RenderFilterPress.GLOW.bake();
		RenderChemicalSeparator.GLOW.bake();
		RenderIndustrialDryer.GLOW.bake();
		RenderDeconversionUnit.bake();
		RenderAchesonFurnace.bake();
		RenderDeconversionUnit.GLOW.bake();
		RenderDeconversionUnit.GLASS.bake();
		RenderElectrolyzer.GLOW.bake();
		RenderSulfuricAcidUnit.GLOW.bake();
		RenderSulfuricAcidUnit.FIRE.bake();
		RenderSulfuricAcidUnit.BEDS.bake();
		RenderSulfuricAcidUnit.GLASS.bake();
		RenderConversionUnit.GLOW.bake();
		RenderConversionUnit.GLASS.bake();
		RenderConversionUnit.LEDS.bake();
		RenderConversionUnit.COILS.bake();
		RenderEnrichmentUnit.bake();
		RenderIndustrialDryer.bake();
		// The conduits: the tray of each state with its wires baked in
		ConduitBakedModel.clearCache();
		for(ModelResourceLocation location : new java.util.HashSet<>(event.getModelManager().getBlockModelShapes().getBlockStateMapper().getVariants(INContent.blockConduit).values()))
		{
			IBakedModel tray = event.getModelRegistry().getObject(location);
			if(tray != null && !(tray instanceof ConduitBakedModel))
				event.getModelRegistry().putObject(location, new ConduitBakedModel(tray));
		}
		// Every part of a formed machine draws its own slice of the machine's model
		java.util.List<Block> sliced = new java.util.ArrayList<>(java.util.Arrays.asList(INContent.blockChemicalProcessor, INContent.blockFilterPress, INContent.blockChemicalSeparator,
				INContent.blockPrecipitationUnit, INContent.blockIndustrialDryer, INContent.blockSulfuricAcidUnit, INContent.blockHFKiln, INContent.blockElectrolyzer, INContent.blockConversionUnit, INContent.blockEnrichmentUnit, INContent.blockEnrichmentUnit4, INContent.blockEnrichmentUnit6, INContent.blockDeconversionUnit));
		sliced.addAll(java.util.Arrays.asList(INContent.blockComputerMachines));
		sliced.addAll(java.util.Arrays.asList(INContent.blockFuelLine));
		for(Block b : sliced)
			for(Map.Entry<IBlockState, ModelResourceLocation> e : event.getModelManager().getBlockModelShapes().getBlockStateMapper().getVariants(b).entrySet())
			{
				IBakedModel whole = event.getModelRegistry().getObject(e.getValue());
				if(b == INContent.blockChemicalProcessor && whole != null && !(whole instanceof SlicedMachineModel))
				{
					net.minecraft.util.EnumFacing f = e.getKey().getValue(BlockChemicalProcessor.FACING);
					boolean m = e.getKey().getValue(BlockChemicalProcessor.MIRRORED);
					IBakedModel left = event.getModelRegistry().getObject(processorEnd("left", f, m)), right = event.getModelRegistry().getObject(processorEnd("right", f, m));
					if(left != null && right != null)
					{
						event.getModelRegistry().putObject(e.getValue(), new JoinedMachineModel(whole, left, right, (MachinePartBlock)b, f, m));
						continue;
					}
				}
				if(whole != null && !(whole instanceof SlicedMachineModel))
					event.getModelRegistry().putObject(e.getValue(), new SlicedMachineModel(whole, (MachinePartBlock)b,
							e.getKey().getValue(BlockChemicalProcessor.FACING), e.getKey().getValue(BlockChemicalProcessor.MIRRORED)));
			}
	}

	/**
	 * Our fluids have no world block, so nothing else asks for their textures (bucket, tanks, pipes draw them). A fluid
	 * shared by name (steam, sulfuric acid) may be another mod's, also without a block: its textures are asked for too.
	 */
	@SubscribeEvent
	public static void onTextureStitch(TextureStitchEvent.Pre event)
	{
		if(event.getMap() != Minecraft.getMinecraft().getTextureMapBlocks())
			return;
		for(int grade = 0; grade < 4; grade++)
			event.getMap().registerSprite(new net.minecraft.util.ResourceLocation(ImmersiveAtomic.MODID, "blocks/reconversion_powder_" + grade));
		for(int grade = 0; grade < 4; grade++)
			event.getMap().registerSprite(new net.minecraft.util.ResourceLocation(ImmersiveAtomic.MODID, "blocks/reconversion_powder_fluid_" + grade));
		// Textures only the machines' renderers use (the lit and emissive layers of the glowing parts)
		for(String t : new String[]{"chemical_separator_led_emissive", "chemical_processor_led_emissive", "acheson_leito_grafite_emissive", "acheson_leito_coque_emissive", "acheson_electrode_hot", "converter_bed_lit", "reconversion_24_metal_decoration1_steel_scaffolding_open", "reconversion_gauge_lit", "reconversion_10_kiln_coil_glow", "reconversion_led_green", "reconversion_led_amber", "reconversion_led_red", "reconversion_54_balanca_envase", "reconversion_55_niquel_chapa", "red_led_emissive", "enrichment_led_green_emissive", "conversion_coil_heat", "common_lamp_red", "common_lamp_orange", "common_lamp_green", "conversion_glass", "conversion_window_reactor", "conversion_window_hotcell", "conversion_window_hidro", "conversion_window_cell", "conversion_window_fire", "computers/cabo_energia", "computers/cabo_dados", "furnace_heater_active", "furnace_heater_active_emissive", "kiln_coil_glow", "kiln_coil_glow_emissive", "kiln_coil_off", "mixer_gauge_glass_emissive", "burner_sight_glass", "burner_firebox_glow", "burner_flame", "transparent", "arc_furnace_lamp_emissive", "electrolyzer_battery_emissive", "filter_press_led_red_emissive", "metal_extractor_led_emissive", "chemical_processor_led_red_emissive"})
			event.getMap().registerSprite(new net.minecraft.util.ResourceLocation(ImmersiveAtomic.MODID, "blocks/" + t));
		for(Fluid f : INContent.fluids)
			for(Fluid g : new Fluid[]{f, FluidRegistry.getFluid(f.getName())})
				if(g != null)
				{
					event.getMap().registerSprite(g.getStill());
					event.getMap().registerSprite(g.getFlowing());
				}
	}
}
