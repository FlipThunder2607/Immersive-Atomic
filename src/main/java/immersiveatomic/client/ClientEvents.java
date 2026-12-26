package immersiveatomic.client;

import java.util.Map;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.BlockChemicalProcessor;
import immersiveatomic.common.block.BlockEnrichmentUnit;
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

	/** Before the sound system starts. Another mod may have asked for more. */
	@SubscribeEvent
	public static void onSoundSetup(net.minecraftforge.client.event.sound.SoundSetupEvent event)
	{
		int channels = Math.max(paulscode.sound.SoundSystemConfig.getNumberNormalChannels(), immersiveatomic.common.IAConfig.performance.soundChannels);
		paulscode.sound.SoundSystemConfig.setNumberNormalChannels(channels);
		org.apache.logging.log4j.LogManager.getLogger(ImmersiveAtomic.MODID).info("Sound channels: {}", channels);
	}

	/** A machine's short sound too far to be heard would still take a channel (the loops ask TileSounds themselves). */
	@SubscribeEvent
	public static void onPlaySound(net.minecraftforge.client.event.sound.PlaySoundEvent event)
	{
		net.minecraft.client.audio.ISound sound = event.getSound();
		net.minecraft.entity.Entity eye = Minecraft.getMinecraft().getRenderViewEntity();
		if(eye == null || sound instanceof net.minecraft.client.audio.ITickableSound || !ImmersiveAtomic.MODID.equals(sound.getSoundLocation().getNamespace())
				|| sound.getAttenuationType() != net.minecraft.client.audio.ISound.AttenuationType.LINEAR)
			return;
		float reach = TileSounds.reach(sound.getSoundLocation());
		if(eye.getDistanceSq(sound.getXPosF(), sound.getYPosF(), sound.getZPosF()) >= reach * reach)
			event.setResultSound(null);
	}

	@SubscribeEvent
	public static void onClientTick(net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent event)
	{
		if(event.phase == net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END)
			TileSounds.tick();
	}

	/** The client's side of ItemUHPElectrode.openTo. */
	@SubscribeEvent
	public static void onGuiOpen(net.minecraftforge.client.event.GuiOpenEvent event)
	{
		if(event.getGui() instanceof net.minecraft.client.gui.inventory.GuiContainer)
			immersiveatomic.common.item.ItemUHPElectrode.openTo(((net.minecraft.client.gui.inventory.GuiContainer)event.getGui()).inventorySlots);
	}

	@SubscribeEvent
	public static void onModelRegistry(ModelRegistryEvent event)
	{
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new AfterCTM());
		// The placed fluids use Forge's fluid model, one variant per fluid in blockstates/fluid.json
		for(net.minecraft.block.Block b : IAContent.fluidBlocks)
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
		ModelLoader.setCustomModelResourceLocation(IAContent.itemChemicalProcessor, 0, new ModelResourceLocation(IAContent.itemChemicalProcessor.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemFilterPress, 0, new ModelResourceLocation(IAContent.itemFilterPress.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemChemicalSeparator, 0, new ModelResourceLocation(IAContent.itemChemicalSeparator.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemMetalExtractor, 0, new ModelResourceLocation(IAContent.itemMetalExtractor.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemPrecipitationUnit, 0, new ModelResourceLocation(IAContent.itemPrecipitationUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemIndustrialDryer, 0, new ModelResourceLocation(IAContent.itemIndustrialDryer.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemSulfuricAcidUnit, 0, new ModelResourceLocation(IAContent.itemSulfuricAcidUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemHFKiln, 0, new ModelResourceLocation(IAContent.itemHFKiln.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemElectrolyzer, 0, new ModelResourceLocation(IAContent.itemElectrolyzer.getRegistryName(), "inventory"));
		for(Item item : IAContent.itemComputerMachines)
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemReductionUnit, 0, new ModelResourceLocation(IAContent.itemReductionUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemHydrofluorinator, 0, new ModelResourceLocation(IAContent.itemHydrofluorinator.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemDownsCell, 0, new ModelResourceLocation(IAContent.itemDownsCell.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemDistiller, 0, new ModelResourceLocation(IAContent.itemDistiller.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemNeutralizer, 0, new ModelResourceLocation(IAContent.itemNeutralizer.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemFluorinationUnit, 0, new ModelResourceLocation(IAContent.itemFluorinationUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemEnrichmentUnit, 0, new ModelResourceLocation(IAContent.itemEnrichmentUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemDeconversionUnit, 0, new ModelResourceLocation(IAContent.itemDeconversionUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemAssemblyStation, 0, new ModelResourceLocation(IAContent.itemAssemblyStation.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemReconversionUnit, 0, new ModelResourceLocation(IAContent.itemReconversionUnit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemAchesonFurnace, 0, new ModelResourceLocation(IAContent.itemAchesonFurnace.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemNuclearGraphite, 0, new ModelResourceLocation(IAContent.itemNuclearGraphite.getRegistryName(), "inventory"));
		// The formed machines' whole models, for FormedPreview
		java.util.List<Item> previews = new java.util.ArrayList<>(java.util.Arrays.asList(IAContent.itemChemicalProcessor, IAContent.itemFilterPress, IAContent.itemChemicalSeparator, IAContent.itemMetalExtractor, IAContent.itemPrecipitationUnit,
				IAContent.itemIndustrialDryer, IAContent.itemSulfuricAcidUnit, IAContent.itemHFKiln, IAContent.itemElectrolyzer, IAContent.itemNeutralizer, IAContent.itemDownsCell, IAContent.itemDistiller, IAContent.itemReductionUnit, IAContent.itemHydrofluorinator, IAContent.itemFluorinationUnit, IAContent.itemEnrichmentUnit, IAContent.itemDeconversionUnit, IAContent.itemAssemblyStation, IAContent.itemReconversionUnit, IAContent.itemAchesonFurnace));
		previews.addAll(java.util.Arrays.asList(IAContent.itemComputerMachines));
		// the Chemical Processing Unit's ends, drawn where no other machine is joined on (JoinedMachineModel)
		for(String end : new String[]{"left", "right"})
			for(net.minecraft.util.EnumFacing f : net.minecraft.util.EnumFacing.HORIZONTALS)
				for(boolean mirrored : new boolean[]{false, true})
					net.minecraft.client.renderer.block.model.ModelBakery.registerItemVariants(IAContent.itemChemicalProcessor, processorEnd(end, f, mirrored));
		for(Item item : previews)
			net.minecraft.client.renderer.block.model.ModelBakery.registerItemVariants(item, new ModelResourceLocation(item.getRegistryName(), "preview"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemReagent, 0, new ModelResourceLocation(IAContent.itemReagent.getRegistryName(), "inventory"));
		for(Item item : new Item[]{IAContent.itemResidue, IAContent.itemNeutralizedResidue, IAContent.itemMixedDeposit, IAContent.itemElectrodeSteel,
				IAContent.itemElectrodeLeadSilver, IAContent.itemElectrodeElectrum, IAContent.itemUHPElectrode, IAContent.itemQuicklime, IAContent.itemCalciumChloride, IAContent.itemCake, IAContent.itemPrecipitatingAgent,
				IAContent.itemWetConcentrate, IAContent.itemYellowcake, IAContent.itemAgglomerate, IAContent.itemConcentrateDrum,
				IAContent.itemAgglomerateBlock, IAContent.itemAgglomerateTile, IAContent.itemAgglomerateBricks, IAContent.itemAgglomerateStairs, IAContent.itemAgglomerateSlab,
				IAContent.itemRadiationDetector, IAContent.itemPortableCounter, IAContent.itemDosimeterPen, IAContent.itemTestSource,
				IAContent.itemLeadedGlass, IAContent.itemRemoteManipulator, IAContent.itemPrecisionBearing, IAContent.itemFluorite, IAContent.itemFluoriteDust, IAContent.itemGypsum, IAContent.itemUraniumDioxide, IAContent.itemGreenSalt, IAContent.itemFluorinationAsh, IAContent.itemDepletedUraniumOxide, IAContent.itemDepletedUraniumIngot, IAContent.itemPlaster, IAContent.itemPlasterTile, IAContent.itemPlasterBricks, IAContent.itemPlasterSlab, IAContent.itemPlasterStairs,
				IAContent.itemFluoriteOre})
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		for(Item item : immersiveatomic.common.IACrops.items())
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		// The filled powder drum: one 3D model, the label by its grade
		Item drum = immersiveatomic.common.IAFuel.itemEnrichedPowderDrum;
		ModelResourceLocation[] drums = new ModelResourceLocation[4];
		for(int grade = 0; grade < drums.length; grade++)
			drums[grade] = new ModelResourceLocation(drum.getRegistryName(), "inventory_" + grade);
		net.minecraft.client.renderer.block.model.ModelBakery.registerItemVariants(drum, drums);
		ModelLoader.setCustomMeshDefinition(drum, stack -> drums[immersiveatomic.common.item.ItemGraded.grade(stack)]);
		for(Item item : immersiveatomic.common.IARawMaterials.modelItems())
			if(item != drum)
				ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		for(Item item : IAContent.itemEngineering)
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		for(Item item : IAContent.itemComputerParts)
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		// The computers' single-block devices and the panel modules (items only)
		ModelLoader.setCustomModelResourceLocation(IAContent.itemConduit, 0, new ModelResourceLocation(IAContent.itemConduit.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(IAContent.itemDataCoil, 0, new ModelResourceLocation(IAContent.itemDataCoil.getRegistryName(), "inventory"));
		for(Item item : IAContent.itemComputerDevices)
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		for(Item item : IAContent.itemPanelModules)
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		// The item shows the connector's 3D model, like IE's connectors
		for(Item item : new Item[]{IAContent.itemLinkConnector, IAContent.itemLinkRelay})
			ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		// The Enrichment Unit's model by its module count: blockstates/enrichment_unit.json, enrichment_unit_2.json...
		ModelLoader.setCustomStateMapper(IAContent.blockEnrichmentUnit, new StateMapperBase()
		{
			@Override
			protected ModelResourceLocation getModelResourceLocation(IBlockState state)
			{
				int n = state.getValue(BlockEnrichmentUnit.MODULES);
				java.util.Map<net.minecraft.block.properties.IProperty<?>, Comparable<?>> rest = new java.util.LinkedHashMap<>(state.getProperties());
				rest.remove(BlockEnrichmentUnit.MODULES);
				return new ModelResourceLocation(ImmersiveAtomic.MODID + ":enrichment_unit" + (n == 1 ? "" : "_" + n), getPropertyString(rest));
			}
		});
		// Like IE's engineering: with CTM the placed blocks join into one surface (blockstates/engineering_ctm.json)
		if(Loader.isModLoaded("ctm"))
			for(Block block : IAContent.blockEngineering)
				ModelLoader.setCustomStateMapper(block, new StateMapperBase()
				{
					@Override
					protected ModelResourceLocation getModelResourceLocation(IBlockState state)
					{
						return new ModelResourceLocation(ImmersiveAtomic.MODID + ":engineering_ctm", "block=" + state.getBlock().getRegistryName().getPath());
					}
				});
		// New, used and spent looks come from the "wear" property (models/item/filter.json)
		IAContent.itemFilter.addWearProperty();
		ModelLoader.setCustomModelResourceLocation(IAContent.itemFilter, 0, new ModelResourceLocation(IAContent.itemFilter.getRegistryName(), "inventory"));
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
		// the Instrumentation Workbench: the chosen item drawn on the blueprint, the materials on the stone, the tape on its holder
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileInstrumentationWorkbench.class, new RenderInstrumentationWorkbench());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileSulfuricAcidUnit.class, new RenderSulfuricAcidUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileReductionUnit.class, new RenderReductionUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileHydrofluorinator.class, new RenderHydrofluorinator());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileDownsCell.class, new RenderDownsCell());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileDistiller.class, new RenderDistiller());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileNeutralizer.class, new RenderNeutralizer());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileFluorinationUnit.class, new RenderFluorinationUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileEnrichmentUnit.class, new RenderEnrichmentUnit());
		ClientRegistry.bindTileEntitySpecialRenderer(TileIndustrialDryer.class, new RenderIndustrialDryer());
		ClientRegistry.bindTileEntitySpecialRenderer(immersiveatomic.common.block.TileRadiationDetector.class, new RenderRadiationDetector());
	}

	static ModelResourceLocation processorEnd(String end, net.minecraft.util.EnumFacing facing, boolean mirrored)
	{
		return new ModelResourceLocation(IAContent.itemChemicalProcessor.getRegistryName(), "end_" + end + "_" + facing.getName() + (mirrored ? "_mirrored" : ""));
	}

	/** Textures are stitched by now (the item variant of the blockstate names them all). */
	@SubscribeEvent
	public static void onModelBake(ModelBakeEvent event)
	{
		ModelLists.clear();
		PlayerDetectors.bake();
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
		RenderFilterPress.GLOW.bake();
		RenderChemicalSeparator.GLOW.bake();
		RenderDeconversionUnit.bake();
		RenderAchesonFurnace.bake();
		RenderElectrolyzer.GLOW.bake();
		RenderSulfuricAcidUnit.bake();
		RenderReductionUnit.bake();
		RenderHydrofluorinator.bake();
		RenderNeutralizer.bake();
		RenderDownsCell.bake();
		RenderDistiller.bake();
		RenderFluorinationUnit.bake();
		RenderEnrichmentUnit.GLOW.bake();
		RenderEnrichmentUnit.COPPER.bake();
		RenderIndustrialDryer.bake();
		// The conduits: the tray of each state with its wires baked in
		ConduitBakedModel.clearCache();
		for(ModelResourceLocation location : new java.util.HashSet<>(event.getModelManager().getBlockModelShapes().getBlockStateMapper().getVariants(IAContent.blockConduit).values()))
		{
			IBakedModel tray = event.getModelRegistry().getObject(location);
			if(tray != null && !(tray instanceof ConduitBakedModel))
				event.getModelRegistry().putObject(location, new ConduitBakedModel(tray));
		}
		// Every part of a formed machine draws its own slice of the machine's model
		java.util.List<Block> sliced = new java.util.ArrayList<>(java.util.Arrays.asList(IAContent.blockChemicalProcessor, IAContent.blockFilterPress, IAContent.blockChemicalSeparator, IAContent.blockMetalExtractor,
				IAContent.blockPrecipitationUnit, IAContent.blockIndustrialDryer, IAContent.blockSulfuricAcidUnit, IAContent.blockHFKiln, IAContent.blockElectrolyzer, IAContent.blockNeutralizer, IAContent.blockDownsCell, IAContent.blockDistiller, IAContent.blockReductionUnit, IAContent.blockHydrofluorinator, IAContent.blockFluorinationUnit, IAContent.blockEnrichmentUnit, IAContent.blockDeconversionUnit));
		sliced.addAll(java.util.Arrays.asList(IAContent.blockComputerMachines));
		sliced.addAll(java.util.Arrays.asList(IAContent.blockFuelLine));
		for(Block b : sliced)
			for(Map.Entry<IBlockState, ModelResourceLocation> e : event.getModelManager().getBlockModelShapes().getBlockStateMapper().getVariants(b).entrySet())
			{
				IBakedModel whole = event.getModelRegistry().getObject(e.getValue());
				if(b == IAContent.blockChemicalProcessor && whole != null && !(whole instanceof SlicedMachineModel))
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
				if(b instanceof immersiveatomic.common.block.BlockRowMachine && whole != null && !(whole instanceof SlicedMachineModel))
					event.getModelRegistry().putObject(e.getValue(), new RowMachineModel(whole, (MachinePartBlock)b, e.getKey().getValue(BlockChemicalProcessor.FACING), e.getKey().getValue(BlockChemicalProcessor.MIRRORED)));
				else if(whole != null && !(whole instanceof SlicedMachineModel))
					event.getModelRegistry().putObject(e.getValue(), new SlicedMachineModel(whole, b == IAContent.blockEnrichmentUnit ? BlockEnrichmentUnit.partsOf(e.getKey().getValue(BlockEnrichmentUnit.MODULES)) : (MachinePartBlock)b,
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
		for(String t : new String[]{"radiation_detector_worn", "portable_counter", "chemical_separator_led_emissive", "chemical_processor_led_emissive", "acheson_leito_grafite_emissive", "acheson_leito_coque_emissive", "acheson_electrode_hot", "reconversion_24_metal_decoration1_steel_scaffolding_open", "reconversion_gauge_lit", "reconversion_10_kiln_coil_glow", "reconversion_led_green", "reconversion_led_amber", "reconversion_led_red", "reconversion_54_balanca_envase", "reconversion_55_niquel_chapa", "red_led_emissive", "yellow_led_emissive", "enrichment_led_green_emissive", "conversion_coil_heat", "common_lamp_red", "common_lamp_orange", "common_lamp_green", "computers/cabo_energia", "computers/cabo_dados", "furnace_heater_active", "furnace_heater_active_emissive", "kiln_coil_glow", "kiln_coil_glow_emissive", "kiln_coil_off", "mixer_gauge_glass_emissive", "burner_flame", "burner_firebox_glow", "converter_catalyst_hot", "converter_gas", "transparent", "arc_furnace_lamp_emissive", "electrolyzer_battery_emissive", "filter_press_led_red_emissive", "metal_extractor_led_emissive", "chemical_processor_led_red_emissive"})
			event.getMap().registerSprite(new net.minecraft.util.ResourceLocation(ImmersiveAtomic.MODID, "blocks/" + t));
		for(Fluid f : IAContent.fluids)
			for(Fluid g : new Fluid[]{f, FluidRegistry.getFluid(f.getName())})
				if(g != null)
				{
					event.getMap().registerSprite(g.getStill());
					event.getMap().registerSprite(g.getFlowing());
				}
	}

	/**
	 * CTM wraps every model that has one of its connected textures (the Dryer's IE heaters) and maps each face again as a rectangle: all the
	 * machine's bevels and octagons came out with a skewed texture. Our OBJ models are taken out of its wrapper. It does this last of all, so
	 * this listener is registered after its own (CTM registers in preInit, before the ModelRegistryEvent).
	 */
	public static class AfterCTM
	{
		@SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
		public void onModelBake(ModelBakeEvent event)
		{
			for(ModelResourceLocation key : new java.util.ArrayList<>(event.getModelRegistry().getKeys()))
				if(key.getNamespace().equals(ImmersiveAtomic.MODID))
				{
					IBakedModel model = event.getModelRegistry().getObject(key), inner = model == null ? null : FormedPreview.parent(model);
					if(inner instanceof SlicedMachineModel || inner instanceof net.minecraftforge.client.model.obj.OBJModel.OBJBakedModel)
						event.getModelRegistry().putObject(key, inner);
				}
		}
	}
}
