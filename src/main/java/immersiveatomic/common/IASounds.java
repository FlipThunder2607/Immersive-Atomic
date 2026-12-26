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

/** The mod's sounds (split from IAContent, 15/11/2026): the fields the machines play and their registration. */
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID)
public final class IASounds
{
	private IASounds()
	{
	}

	/** The Enrichment Unit's loops: the centrifuges, their motors, the pumps (client/EnrichmentSound). */
	public static SoundEvent[] soundEnrichment;

	/** The Filtration Unit's steps: close, release, filter (loop), open; the pressurising is the pump sound. */
	public static SoundEvent soundFpClose, soundFpRelease, soundFpFilterLoop, soundFpOpen, soundFpCartLoop, soundFpWashLoop, soundFpCloseOil;

	/** Running sound of the Chemical Processing Unit: start, loop and stop. */
	public static SoundEvent soundStart, soundLoop, soundStop;

	/** The Chemical Separation Unit's mixers: start, loop and stop. */
	public static SoundEvent soundCsMixerStart, soundCsMixerLoop, soundCsMixerStop;
	public static SoundEvent soundCsAgitatorStart, soundCsAgitatorLoop, soundCsAgitatorStop;

	/** The pump every machine plays while fluid moves inside it (see {@link immersiveatomic.common.block.PumpSound}). */
	public static SoundEvent soundPumpStart, soundPumpLoop, soundPumpStop;

	/** Metal Extractor: the plates energised (start, loop, stop); one clip per movement of the platform and the tray. */
	public static SoundEvent soundMePlatesStart, soundMePlatesLoop, soundMePlatesStop, soundMeTransformerStart, soundMeTransformerLoop, soundMeTransformerStop, soundMePlatformUp, soundMePlatformDown, soundMeTrayIn, soundMeTrayOut, soundMeCleanerDown, soundMeCleanerUp;

	/** Precipitation Unit: the screw dewaterer dragging the slurry up (start, loop, stop); its agitator is the CS mixer. */
	public static SoundEvent soundPuAgitatorStart, soundPuAgitatorLoop, soundPuAgitatorStop, soundPuPumpStart, soundPuPumpLoop, soundPuPumpStop,
			soundPuDrumStart, soundPuDrumLoop, soundPuDrumStop;

	/** The Industrial Dryer's steps: load (rotary valve), heat (heaters, loop), dry (paddles, loop), discharge (valve). */
	/** The Sulfuric Acid Unit: the burner with its blower, the acid pump, and the steam drum's relief valve venting. */
	public static SoundEvent soundAcidBurnerStart, soundAcidBurnerLoop, soundAcidBurnerStop, soundAcidPumpStart, soundAcidPumpLoop, soundAcidPumpStop,
			soundAcidVentStart, soundAcidVentLoop, soundAcidVentStop, soundKilnDriveStart, soundKilnDriveLoop, soundKilnDriveStop,
			soundKilnHeaterStart, soundKilnHeaterLoop, soundKilnHeaterStop, soundKilnDrumStart, soundKilnDrumLoop, soundKilnDrumStop,
			soundElectrolyzerCellsStart, soundElectrolyzerCellsLoop, soundElectrolyzerCellsStop, soundElectrolyzerRectifierStart,
			soundElectrolyzerRectifierLoop, soundElectrolyzerRectifierStop, soundElectrolyzerPumpStart, soundElectrolyzerPumpLoop,
			soundElectrolyzerPumpStop, soundElectrolyzerFeedStart, soundElectrolyzerFeedLoop, soundElectrolyzerFeedStop, soundElectrolyzerVent,
			/** The Modular Assembly Station: the jig in and out of its drive (a floppy disk), the blueprint on and off the reader (paper). */
			soundStationJigIn, soundStationJigOut, soundStationBlueprintIn, soundStationBlueprintOut;
	/** The Deconversion Unit: the rotary kiln, the electric furnace, the hydrolysis reactor, the candle filters (the kiln's
	 * motor and gears use the HF Kiln's drive). */
	public static SoundEvent soundDeconvKilnStart, soundDeconvKilnLoop, soundDeconvKilnStop, soundDeconvFurnaceStart, soundDeconvFurnaceLoop,
			soundDeconvFurnaceStop, soundDeconvReactorStart, soundDeconvReactorLoop, soundDeconvReactorStop, soundDeconvFiltersStart,
			soundDeconvFiltersLoop, soundDeconvFiltersStop, soundDeconvFiltersBlast;
	public static SoundEvent soundDryerLoad, soundDryerHeatStart, soundDryerHeatLoop, soundDryerHeatStop, soundDryerDryStart, soundDryerDryLoop,
			soundDryerDryStop, soundDryerDischarge, soundDryerFillStart, soundDryerFillLoop, soundDryerFillStop;

	@SubscribeEvent
	public static void registerSounds(RegistryEvent.Register<SoundEvent> event)
	{
		soundStart = sound(event, "chemical_processor_start");
		soundLoop = sound(event, "chemical_processor_loop");
		soundStop = sound(event, "chemical_processor_stop");
		soundFpClose = sound(event, "filter_press_close");
		soundFpRelease = sound(event, "filter_press_release");
		soundFpFilterLoop = sound(event, "filter_press_filter_loop");
		soundFpOpen = sound(event, "filter_press_open");
		soundFpCartLoop = sound(event, "filter_press_cart_loop");
		soundFpWashLoop = sound(event, "filter_press_wash_loop");
		soundFpCloseOil = sound(event, "filter_press_close_oil");
		soundCsMixerStart = sound(event, "chemical_separator_mixer_start");
		soundCsMixerLoop = sound(event, "chemical_separator_mixer_loop");
		soundCsMixerStop = sound(event, "chemical_separator_mixer_stop");
		soundCsAgitatorStart = sound(event, "chemical_separator_agitator_start");
		soundCsAgitatorLoop = sound(event, "chemical_separator_agitator_loop");
		soundCsAgitatorStop = sound(event, "chemical_separator_agitator_stop");
		soundPumpStart = sound(event, "pump_start");
		soundPumpLoop = sound(event, "pump_loop");
		soundPumpStop = sound(event, "pump_stop");
		soundMePlatesStart = sound(event, "metal_extractor_plates_start");
		soundMePlatesLoop = sound(event, "metal_extractor_plates_loop");
		soundMePlatesStop = sound(event, "metal_extractor_plates_stop");
		soundMeTransformerStart = sound(event, "metal_extractor_transformer_start");
		soundMeTransformerLoop = sound(event, "metal_extractor_transformer_loop");
		soundMeTransformerStop = sound(event, "metal_extractor_transformer_stop");
		soundMePlatformUp = sound(event, "metal_extractor_platform_up");
		soundMePlatformDown = sound(event, "metal_extractor_platform_down");
		soundMeTrayIn = sound(event, "metal_extractor_tray_in");
		soundMeTrayOut = sound(event, "metal_extractor_tray_out");
		soundMeCleanerDown = sound(event, "metal_extractor_cleaner_down");
		soundMeCleanerUp = sound(event, "metal_extractor_cleaner_up");
		soundPuAgitatorStart = sound(event, "precipitation_agitator_start");
		soundPuAgitatorLoop = sound(event, "precipitation_agitator_loop");
		soundPuAgitatorStop = sound(event, "precipitation_agitator_stop");
		soundPuPumpStart = sound(event, "precipitation_pump_start");
		soundPuPumpLoop = sound(event, "precipitation_pump_loop");
		soundPuPumpStop = sound(event, "precipitation_pump_stop");
		soundPuDrumStart = sound(event, "precipitation_drum_start");
		soundPuDrumLoop = sound(event, "precipitation_drum_loop");
		soundPuDrumStop = sound(event, "precipitation_drum_stop");
		soundDryerLoad = sound(event, "industrial_dryer_load");
		soundDryerHeatStart = sound(event, "industrial_dryer_heat_start");
		soundDryerHeatLoop = sound(event, "industrial_dryer_heat_loop");
		soundDryerHeatStop = sound(event, "industrial_dryer_heat_stop");
		soundDryerDryStart = sound(event, "industrial_dryer_dry_start");
		soundDryerDryLoop = sound(event, "industrial_dryer_dry_loop");
		soundDryerDryStop = sound(event, "industrial_dryer_dry_stop");
		soundDryerDischarge = sound(event, "industrial_dryer_discharge");
		soundDryerFillStart = sound(event, "industrial_dryer_fill_start");
		soundDryerFillLoop = sound(event, "industrial_dryer_fill_loop");
		soundDryerFillStop = sound(event, "industrial_dryer_fill_stop");
		soundAcidBurnerStart = sound(event, "sulfuric_acid_unit_burner_start");
		soundAcidBurnerLoop = sound(event, "sulfuric_acid_unit_burner_loop");
		soundAcidBurnerStop = sound(event, "sulfuric_acid_unit_burner_stop");
		soundAcidPumpStart = sound(event, "sulfuric_acid_unit_pump_start");
		soundAcidPumpLoop = sound(event, "sulfuric_acid_unit_pump_loop");
		soundAcidPumpStop = sound(event, "sulfuric_acid_unit_pump_stop");
		soundAcidVentStart = sound(event, "sulfuric_acid_unit_vent_start");
		soundAcidVentLoop = sound(event, "sulfuric_acid_unit_vent_loop");
		soundAcidVentStop = sound(event, "sulfuric_acid_unit_vent_stop");
		soundKilnDriveStart = sound(event, "hf_kiln_drive_start");
		soundKilnDriveLoop = sound(event, "hf_kiln_drive_loop");
		soundKilnDriveStop = sound(event, "hf_kiln_drive_stop");
		soundKilnHeaterStart = sound(event, "hf_kiln_heater_start");
		soundKilnHeaterLoop = sound(event, "hf_kiln_heater_loop");
		soundKilnHeaterStop = sound(event, "hf_kiln_heater_stop");
		soundKilnDrumStart = sound(event, "hf_kiln_drum_start");
		soundKilnDrumLoop = sound(event, "hf_kiln_drum_loop");
		soundKilnDrumStop = sound(event, "hf_kiln_drum_stop");
		soundElectrolyzerCellsStart = sound(event, "electrolyzer_cells_start");
		soundElectrolyzerCellsLoop = sound(event, "electrolyzer_cells_loop");
		soundElectrolyzerCellsStop = sound(event, "electrolyzer_cells_stop");
		soundElectrolyzerRectifierStart = sound(event, "electrolyzer_rectifier_start");
		soundElectrolyzerRectifierLoop = sound(event, "electrolyzer_rectifier_loop");
		soundElectrolyzerRectifierStop = sound(event, "electrolyzer_rectifier_stop");
		soundElectrolyzerPumpStart = sound(event, "electrolyzer_pump_start");
		soundElectrolyzerPumpLoop = sound(event, "electrolyzer_pump_loop");
		soundElectrolyzerPumpStop = sound(event, "electrolyzer_pump_stop");
		soundElectrolyzerFeedStart = sound(event, "electrolyzer_feed_start");
		soundElectrolyzerFeedLoop = sound(event, "electrolyzer_feed_loop");
		soundElectrolyzerFeedStop = sound(event, "electrolyzer_feed_stop");
		soundElectrolyzerVent = sound(event, "electrolyzer_vent");
		soundStationJigIn = sound(event, "assembly_station_jig_in");
		soundStationJigOut = sound(event, "assembly_station_jig_out");
		soundStationBlueprintIn = sound(event, "assembly_station_blueprint_in");
		soundStationBlueprintOut = sound(event, "assembly_station_blueprint_out");
		soundDeconvKilnStart = sound(event, "deconversion_kiln_start");
		soundDeconvKilnLoop = sound(event, "deconversion_kiln_loop");
		soundDeconvKilnStop = sound(event, "deconversion_kiln_stop");
		soundDeconvFurnaceStart = sound(event, "deconversion_furnace_start");
		soundDeconvFurnaceLoop = sound(event, "deconversion_furnace_loop");
		soundDeconvFurnaceStop = sound(event, "deconversion_furnace_stop");
		soundDeconvReactorStart = sound(event, "deconversion_reactor_start");
		soundDeconvReactorLoop = sound(event, "deconversion_reactor_loop");
		soundDeconvReactorStop = sound(event, "deconversion_reactor_stop");
		soundDeconvFiltersStart = sound(event, "deconversion_filters_start");
		soundDeconvFiltersLoop = sound(event, "deconversion_filters_loop");
		soundDeconvFiltersStop = sound(event, "deconversion_filters_stop");
		soundDeconvFiltersBlast = sound(event, "deconversion_filters_blast");
		for(int i = 0; i < soundGeiger.length; i++)
			soundGeiger[i] = sound(event, "geiger_click_" + i);
		soundGeigerStorm[0] = sound(event, "geiger_storm_rising");
		soundGeigerStorm[1] = sound(event, "geiger_storm_full");
		soundEnrichment = new SoundEvent[]{sound(event, "enrichment_rotor_loop"), sound(event, "enrichment_drive_loop"), sound(event, "enrichment_gas_loop")};
		for(int i = 0; i < ACHESON_LOOPS.length; i++)
			soundAcheson[i] = soundSet(event, "acheson_" + ACHESON_LOOPS[i]);
		for(int i = 0; i < RECONVERSION_LOOPS.length; i++)
			soundReconversion[i] = soundSet(event, "reconversion_" + RECONVERSION_LOOPS[i]);
		for(int i = 0; i < RECONVERSION_SHOTS.length; i++)
			soundReconversionCabin[i] = sound(event, "reconversion_cabin_" + RECONVERSION_SHOTS[i]);
		for(int i = 0; i < REDUCTION_LOOPS.length; i++)
			soundReduction[i] = soundSet(event, "reduction_" + REDUCTION_LOOPS[i]);
		for(int i = 0; i < REDUCTION_SHOTS.length; i++)
			soundReductionShots[i] = sound(event, "reduction_" + REDUCTION_SHOTS[i]);
		for(int i = 0; i < HYDROFLUORINATOR_LOOPS.length; i++)
			soundHydrofluorinator[i] = soundSet(event, "hydrofluorinator_" + HYDROFLUORINATOR_LOOPS[i]);
		for(int i = 0; i < DOWNS_CELL_LOOPS.length; i++)
			soundDownsCell[i] = soundSet(event, "downs_cell_" + DOWNS_CELL_LOOPS[i]);
		for(int i = 0; i < DISTILLER_LOOPS.length; i++)
			soundDistiller[i] = soundSet(event, "distiller_" + DISTILLER_LOOPS[i]);
		for(int i = 0; i < NEUTRALIZER_LOOPS.length; i++)
			soundNeutralizer[i] = soundSet(event, "neutralizer_" + NEUTRALIZER_LOOPS[i]);
		for(int i = 0; i < FLUORINATION_LOOPS.length; i++)
			soundFluorination[i] = soundSet(event, "fluorination_" + FLUORINATION_LOOPS[i]);
	}

	/** The Acheson Furnace's loops (start, loop, stop); TileAchesonFurnace.SOUND_PARTS says where each plays. */
	static final String[] ACHESON_LOOPS = {"transformer", "arc", "bed", "draught", "pump"};
	public static final SoundEvent[][] soundAcheson = new SoundEvent[ACHESON_LOOPS.length][];

	/** The Reconversion Unit's loops (start, loop, stop), each from its own part, and the cabin's short sounds. */
	static final String[] RECONVERSION_LOOPS = {"hydrolysis", "reduction", "pump", "cabin"}, RECONVERSION_SHOTS = {"door", "lift", "clamps", "screw", "servo", "label", "vacuum", "pour", "pour_short"};
	public static final SoundEvent[][] soundReconversion = new SoundEvent[RECONVERSION_LOOPS.length][];
	public static final SoundEvent[] soundReconversionCabin = new SoundEvent[RECONVERSION_SHOTS.length];

	/** The Reduction Unit's loops (start, loop, stop), each from its own part, and its hoist's and filter's short sounds. */
	static final String[] REDUCTION_LOOPS = {"bed", "heater", "screw"}, REDUCTION_SHOTS = {"hoist_down", "hoist_up", "hoist_travel", "clamp", "pour", "push", "blast", "unclamp"};
	public static final SoundEvent[][] soundReduction = new SoundEvent[REDUCTION_LOOPS.length][];
	public static final SoundEvent[] soundReductionShots = new SoundEvent[REDUCTION_SHOTS.length];

	/** The Hydrofluorinator's loops (start, loop, stop), each from its own part. */
	static final String[] HYDROFLUORINATOR_LOOPS = {"heater", "elevator", "reactor"};
	public static final SoundEvent[][] soundHydrofluorinator = new SoundEvent[HYDROFLUORINATOR_LOOPS.length][];

	/** The Downs Cell's loops (start, loop, stop), each from its own part. */
	static final String[] DOWNS_CELL_LOOPS = {"bath", "rectifier", "pump", "heat"};
	public static final SoundEvent[][] soundDownsCell = new SoundEvent[DOWNS_CELL_LOOPS.length][];
	/** The Distiller's loops (start, loop, stop), each from its own part. */
	static final String[] DISTILLER_LOOPS = {"boil", "heater", "pump", "screw"};
	public static final SoundEvent[][] soundDistiller = new SoundEvent[DISTILLER_LOOPS.length][];
	/** The Neutralizer's loops (start, loop, stop), each from its own part. */
	static final String[] NEUTRALIZER_LOOPS = {"paddles", "spiral", "pump"};
	public static final SoundEvent[][] soundNeutralizer = new SoundEvent[NEUTRALIZER_LOOPS.length][];

	/** The Fluorination Unit's loops (start, loop, stop): the cells with their transformer, the flame. */
	static final String[] FLUORINATION_LOOPS = {"cells", "flame"};
	public static final SoundEvent[][] soundFluorination = new SoundEvent[FLUORINATION_LOOPS.length][];

	/** The detectors' click, with 0, 4 ... 28 ms of silence before it (GeigerSounds). */
	public static final SoundEvent[] soundGeiger = new SoundEvent[8];
	/** The saturated tube, rising and at the full (GeigerStorm). */
	public static final SoundEvent[] soundGeigerStorm = new SoundEvent[2];

	static net.minecraft.util.SoundEvent[] soundSet(RegistryEvent.Register<SoundEvent> event, String name)
	{
		return new net.minecraft.util.SoundEvent[]{sound(event, name + "_start"), sound(event, name + "_loop"), sound(event, name + "_stop")};
	}

	static SoundEvent sound(RegistryEvent.Register<SoundEvent> event, String name)
	{
		ResourceLocation id = new ResourceLocation(ImmersiveAtomic.MODID, name);
		SoundEvent e = new SoundEvent(id).setRegistryName(id);
		event.getRegistry().register(e);
		return e;
	}
}
