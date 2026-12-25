package immersiveatomic.common;

import static immersiveatomic.common.IAContent.*;

import immersiveatomic.common.block.BlockAgglomerateSlab;
import immersiveatomic.common.block.BlockAgglomerateStairs;
import immersiveatomic.common.block.BlockConcentrateDrum;
import immersiveatomic.common.block.BlockLeadedGlass;
import immersiveatomic.common.block.TileConcentrateDrum;
import immersiveatomic.common.item.ItemConcentrateDrum;
import java.util.HashMap;
import java.util.Map;

import blusunrize.immersiveengineering.api.MultiblockHandler;
import blusunrize.immersiveengineering.api.crafting.ArcFurnaceRecipe;
import blusunrize.immersiveengineering.api.crafting.CokeOvenRecipe;
import blusunrize.immersiveengineering.api.crafting.BottlingMachineRecipe;
import blusunrize.immersiveengineering.api.crafting.CrusherRecipe;
import blusunrize.immersiveengineering.api.crafting.MixerRecipe;
import blusunrize.immersiveengineering.api.energy.wires.WireApi;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.BlockChemicalProcessor;
import immersiveatomic.common.block.BlockChemicalSeparator;
import immersiveatomic.common.block.BlockEngineering;
import immersiveatomic.common.block.BlockLinkConnector;
import immersiveatomic.common.block.BlockFilterPress;
import immersiveatomic.common.block.BlockMetalExtractor;
import immersiveatomic.common.block.BlockIndustrialDryer;
import immersiveatomic.common.block.BlockSulfuricAcidUnit;
import immersiveatomic.common.block.BlockHFKiln;
import immersiveatomic.common.block.BlockDeconversionUnit;
import immersiveatomic.common.block.BlockPrecipitationUnit;
import immersiveatomic.common.block.TileChemicalProcessor;
import immersiveatomic.common.block.TileChemicalSeparator;
import immersiveatomic.common.block.TileFilterPress;
import immersiveatomic.common.block.TileLinkConnector;
import immersiveatomic.common.block.TileMetalExtractor;
import immersiveatomic.common.block.TileIndustrialDryer;
import immersiveatomic.common.block.TileSulfuricAcidUnit;
import immersiveatomic.common.block.TileHFKiln;
import immersiveatomic.common.block.TileDeconversionUnit;
import immersiveatomic.common.block.TilePrecipitationUnit;
import immersiveatomic.common.item.ItemElectrode;
import immersiveatomic.common.item.ItemFilter;
import immersiveatomic.common.item.ItemLinkCable;
import immersiveatomic.common.wire.LinkWireType;
import immersiveatomic.common.multiblock.MultiblockChemicalProcessor;
import immersiveatomic.common.multiblock.MultiblockChemicalSeparator;
import immersiveatomic.common.multiblock.MultiblockFilterPress;
import immersiveatomic.common.multiblock.MultiblockMetalExtractor;
import immersiveatomic.common.multiblock.MultiblockIndustrialDryer;
import immersiveatomic.common.multiblock.MultiblockSulfuricAcidUnit;
import immersiveatomic.common.multiblock.MultiblockHFKiln;
import immersiveatomic.common.multiblock.MultiblockDeconversionUnit;
import immersiveatomic.common.multiblock.MultiblockPrecipitationUnit;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSlab;
import net.minecraft.item.ItemStack;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Old registry names mapped to the current ones so existing worlds keep their content: the Portuguese names used up to
 * 0.1.0 and the immersivenuclear mod id used up to 0.2.0 (split from IAContent, 15/11/2026). */
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID)
public final class IARemap
{
	private IARemap()
	{
	}

	/** Registry names used up to 0.1.0, mapped to the current ones so existing worlds keep their items. */
	static final Map<String, String> RENAMED = new HashMap<>();

	static
	{
		RENAMED.put("reagente_processamento", "processing_reagent");
		RENAMED.put("rejeito_mineral_umido", "wet_mineral_residue");
		RENAMED.put("filtro", "filter");
		RENAMED.put("cal", "quicklime");
		RENAMED.put("torta_neutralizacao", "neutralization_cake");
		RENAMED.put("agente_precipitante", "precipitating_agent");
		RENAMED.put("concentrado_umido_uranio", "wet_uranium_concentrate");
		RENAMED.put("aglomerado_impuro", "impure_agglomerate");
		// the creative tab's icon in test builds of 0.2.1: without this their worlds open with a missing item warning
		RENAMED.put("atomic_symbol", "data_coil");
		// test builds up to 0.2.2-dev.95
		RENAMED.put("in_workbench", "instrumentation_workbench");
		// the placed fluids, up to 0.2.2-dev.125
		RENAMED.put("distilled_water", "distwater");
		RENAMED.put("liquid_sodium", "moltensodium");
		for(String part : new String[]{"start", "loop", "stop"})
			RENAMED.put("enrichment_cascade_2_" + part, "enrichment_cascade_" + part);
	}

	/** The mod id before the rename to Immersive Atomic (03/12/2026): worlds saved with it keep their blocks, items and machines. */
	public static final String LEGACY_MODID = "immersivenuclear";

	/** Registry names taken out of the mod: worlds that had them load without Forge's missing-entries prompt. */
	static final java.util.Set<String> REMOVED = new java.util.HashSet<>(java.util.Arrays.asList(
			"process_condensate",   // the Dryer gives plain water since the line 1 rebalance (16/12/2026)
			// one Enrichment Unit that grows, for the three sizes (22/12/2026)
			"enrichment_unit_4", "enrichment_unit_6", "enrichment_cascade_4_start", "enrichment_cascade_4_loop", "enrichment_cascade_4_stop",
			"enrichment_cascade_6_start", "enrichment_cascade_6_loop", "enrichment_cascade_6_stop",
			// the Conversion Unit, whose place the Reduction Unit, the Hydrofluorinator and the Fluorination Unit took (23/12/2026)
			"conversion_unit",
			"fluorinated_effluent",   // its effluent, which nothing else made
			"conversion_reactor_start", "conversion_reactor_loop", "conversion_reactor_stop", "conversion_fluorinator_start", "conversion_fluorinator_loop",
			"conversion_fluorinator_stop", "conversion_cells_start", "conversion_cells_loop", "conversion_cells_stop", "conversion_coldtrap_start",
			"conversion_coldtrap_loop", "conversion_coldtrap_stop", "conversion_scrubber_start", "conversion_scrubber_loop", "conversion_scrubber_stop",
			"conversion_coldtrap_drain"));

	/** The current name for an old registry name, or null when it is not one of ours. */
	static ResourceLocation current(ResourceLocation key)
	{
		String path = key.getPath();
		if(key.getNamespace().equals(LEGACY_MODID))
			return new ResourceLocation(ImmersiveAtomic.MODID, RENAMED.getOrDefault(path, path));
		if(key.getNamespace().equals(ImmersiveAtomic.MODID) && RENAMED.containsKey(path))
			return new ResourceLocation(ImmersiveAtomic.MODID, RENAMED.get(path));
		return null;
	}

	static <T extends net.minecraftforge.registries.IForgeRegistryEntry<T>> void remap(RegistryEvent.MissingMappings<T> event,
			net.minecraftforge.registries.IForgeRegistry<T> registry)
	{
		for(RegistryEvent.MissingMappings.Mapping<T> m : event.getAllMappings())
		{
			if(REMOVED.contains(m.key.getPath()) && (m.key.getNamespace().equals(ImmersiveAtomic.MODID) || m.key.getNamespace().equals(LEGACY_MODID)))
			{
				m.ignore();
				continue;
			}
			ResourceLocation name = current(m.key);
			if(name != null && registry.containsKey(name))
				m.remap(registry.getValue(name));
		}
	}

	@SubscribeEvent
	public static void remapItems(RegistryEvent.MissingMappings<Item> event)
	{
		remap(event, ForgeRegistries.ITEMS);
	}

	@SubscribeEvent
	public static void remapBlocks(RegistryEvent.MissingMappings<Block> event)
	{
		remap(event, ForgeRegistries.BLOCKS);
	}

	@SubscribeEvent
	public static void remapSounds(RegistryEvent.MissingMappings<SoundEvent> event)
	{
		remap(event, ForgeRegistries.SOUND_EVENTS);
	}

	static final net.minecraft.util.datafix.IFixableData TILE_IDS = new net.minecraft.util.datafix.IFixableData()
	{
		/** A chunk is fixed once per version: raise this when a tile entity's id joins RENAMED. */
		@Override
		public int getFixVersion()
		{
			return 2;
		}

		@Override
		public net.minecraft.nbt.NBTTagCompound fixTagCompound(net.minecraft.nbt.NBTTagCompound tag)
		{
			ResourceLocation name = tag.hasKey("id", 8) ? current(new ResourceLocation(tag.getString("id"))) : null;
			if(name != null)
				tag.setString("id", name.toString());
			return tag;
		}
	};

	/** Machines (tile entities) are saved by id, which registry remapping does not cover: chunks saved before the
	 * rename get their ids fixed as they load. Called from preInit. */
	public static void registerTileFixer()
	{
		net.minecraftforge.common.util.ModFixs fixes = net.minecraftforge.fml.common.FMLCommonHandler.instance().getDataFixer().init(ImmersiveAtomic.MODID, TILE_IDS.getFixVersion());
		fixes.registerFix(net.minecraft.util.datafix.FixTypes.BLOCK_ENTITY, TILE_IDS);
	}
}
