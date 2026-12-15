package immersiveatomic.common;

import immersiveatomic.ImmersiveAtomic;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * config/immersiveatomic.cfg, by topic (the user, 04/12/2026; IE's file as the model): ores, one tab per mineral with its
 * deposits and its Excavator vein; machines, one tab per machine with its energy and time modifiers (1.0 = the mod's
 * numbers) and what is its own; crops. Categories are written in the order of the fields below.
 * The server's machine modifiers are sent to every player who joins (MachineSettings), so progress bars and tooltips match.
 * Not here on purpose: recipes (CraftTweaker's job, as in IE), structures and ports, slot counts (old saves would lose
 * items), and the timing of animations and sounds.
 */
@Config(modid = ImmersiveAtomic.MODID)
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID)
public class INConfig
{
	@Config.Comment("Show the pre-alpha note in chat (thanks, wiki/roadmap and issue tracker links) the first time you join a world after starting the game")
	public static boolean welcomeMessage = true;

	@Config.Comment("The ores: one tab per mineral, with each kind of deposit and its vein for IE's Excavator")
	public static Ores ores = new Ores();

	@Config.Comment("The machines: one tab per machine. Modifiers: 1.0 = the mod's numbers, 2.0 = twice, 0.5 = half. The server's modifiers are used by everyone on it")
	public static Machines machines = new Machines();

	@Config.Comment("The crops")
	public static Crops crops = new Crops();

	// ---------------------------------------------------------------- ores

	public static class Ores
	{
		@Config.Comment("Fluorite (the HF Kiln's raw material)")
		public Fluorite fluorite = new Fluorite();

		@Config.Comment("Zircon (zirconium and hafnium)")
		public Zircon zircon = new Zircon();

		@Config.Comment("Borax (boron)")
		public Borax borax = new Borax();

		@Config.Comment("Cassiterite (tin)")
		public Tin tin = new Tin();

		@Config.Comment("Chromite (chromium)")
		public Chromite chromite = new Chromite();
	}

	public static class Fluorite
	{
		@Config.Comment("Fluorite ore veins in the Overworld's stone")
		public Ore stone = new Ore(true, 5, 8, 10, 60);
		@Config.Comment("Fluorite as a mineral vein of IE's Excavator (with lead and quartz)")
		public Excavator excavator = new Excavator(true, 15);
	}

	public static class Zircon
	{
		@Config.Comment("Zircon ore in clusters inside the granite pockets underground (its main source, like the real pegmatites)")
		public Ore granite = new Ore(true, 8, 5, 0, 80);
		@Config.Comment("Zircon ore in the sand of beaches, rare (the real heavy mineral sands)")
		public Surface beach = new Surface(true, 6, 4);
		@Config.Comment("Zircon as a mineral vein of IE's Excavator (with iron and quartz)")
		public Excavator excavator = new Excavator(true, 12);
	}

	public static class Borax
	{
		@Config.Comment("Borax ore in the terracotta of mesas (the clay beds of old dry lakes)")
		public Ore mesa = new Ore(true, 6, 7, 40, 128);
		@Config.Comment("Borax ore near the surface of deserts' sand (the crust of a dry lake)")
		public Surface desert = new Surface(true, 3, 5);
		@Config.Comment("Borax as a mineral vein of IE's Excavator (with gypsum)")
		public Excavator excavator = new Excavator(true, 12);
	}

	public static class Tin
	{
		@Config.Comment("Cassiterite ore in the Overworld's stone (IE has no tin; turn it off when another mod brings its own)")
		public Ore stone = new Ore(true, 8, 8, 20, 64);
		@Config.Comment("Cassiterite as a mineral vein of IE's Excavator (with iron and quartz)")
		public Excavator excavator = new Excavator(true, 15);
	}

	public static class Chromite
	{
		@Config.Comment("Chromite ore, deeper and rarer, in the Overworld's stone")
		public Ore stone = new Ore(true, 3, 6, 5, 32);
		@Config.Comment("Chromite as a mineral vein of IE's Excavator (with iron and nickel)")
		public Excavator excavator = new Excavator(true, 8);
	}

	public static class Ore
	{
		@Config.Comment("Generate this ore")
		public boolean generate;
		@Config.Comment("Veins per chunk")
		@Config.RangeInt(min = 0, max = 64)
		public int veinsPerChunk;
		@Config.Comment("Blocks per vein")
		@Config.RangeInt(min = 1, max = 64)
		public int veinSize;
		@Config.Comment("Lowest height of the veins")
		@Config.RangeInt(min = 0, max = 255)
		public int minY;
		@Config.Comment("Highest height of the veins")
		@Config.RangeInt(min = 1, max = 256)
		public int maxY;

		Ore(boolean generate, int veinsPerChunk, int veinSize, int minY, int maxY)
		{
			this.generate = generate;
			this.veinsPerChunk = veinsPerChunk;
			this.veinSize = veinSize;
			this.minY = minY;
			this.maxY = maxY;
		}
	}

	public static class Surface
	{
		@Config.Comment("Generate this ore")
		public boolean generate;
		@Config.Comment("One patch every this many chunks of the right biome, on average")
		@Config.RangeInt(min = 1, max = 256)
		public int oneInChunks;
		@Config.Comment("Blocks per patch")
		@Config.RangeInt(min = 1, max = 32)
		public int patchSize;

		Surface(boolean generate, int oneInChunks, int patchSize)
		{
			this.generate = generate;
			this.oneInChunks = oneInChunks;
			this.patchSize = patchSize;
		}
	}

	public static class Excavator
	{
		@Config.Comment("Add this mineral vein to IE's Excavator")
		@Config.RequiresMcRestart
		public boolean enabled;
		@Config.Comment("How common the vein is among the Excavator's minerals (IE's own: 5 to 25)")
		@Config.RangeInt(min = 1, max = 100)
		@Config.RequiresMcRestart
		public int weight;
		@Config.Comment("Chance that a dig of this vein gives nothing")
		@Config.RangeDouble(min = 0, max = 1)
		@Config.RequiresMcRestart
		public double failChance = 0.1;

		Excavator(boolean enabled, int weight)
		{
			this.enabled = enabled;
			this.weight = weight;
		}
	}

	// ---------------------------------------------------------------- machines

	public static class Machines
	{
		@Config.Name("chemical_processing_unit")
		@Config.Comment("Chemical Processing Unit (line 1). Time: the reaction (pumping in and out is not affected)")
		public Machine chemicalProcessor = new Machine();

		@Config.Name("filtration_unit")
		@Config.Comment("Filtration Unit (line 1). Time: pressurising and filtering (the press's movements are not affected)")
		public FilterPress filterPress = new FilterPress();

		@Config.Name("chemical_separation_unit")
		@Config.Comment("Chemical Separation Unit (line 1). Time: the settling")
		public Machine chemicalSeparator = new Machine();

		@Config.Name("metal_extractor")
		@Config.Comment("Metal Extractor (line 1). Time: preparing and recovery (the tray's movements are not affected)")
		public MetalExtractor metalExtractor = new MetalExtractor();

		@Config.Name("precipitation_unit")
		@Config.Comment("Precipitation Unit (line 1). Time: precipitation and dewatering")
		public Machine precipitationUnit = new Machine();

		@Config.Name("industrial_dryer")
		@Config.Comment("Industrial Dryer (line 1). Time: heating and drying (loading and discharging are not affected)")
		public Machine industrialDryer = new Machine();

		@Config.Name("sulfuric_acid_unit")
		@Config.Comment("Sulfuric Acid Unit (line 2 support). Time: the cycle")
		public Machine sulfuricAcidUnit = new Machine();

		@Config.Name("hf_kiln")
		@Config.Comment("HF Kiln (line 2 support). Time: the cycle")
		public Machine hfKiln = new Machine();

		@Config.Name("electrolyzer")
		@Config.Comment("Electrolyzer (line 2 support). Time: the cycle")
		public Machine electrolyzer = new Machine();

		@Config.Name("conversion_unit")
		@Config.Comment("Conversion Unit (line 2). Time: the cycle")
		public Machine conversionUnit = new Machine();

		@Config.Name("enrichment_unit")
		@Config.Comment("Enrichment Units, every size (line 2). Time: the cycle (the centrifuges' spin-up is not affected)")
		public Machine enrichmentUnit = new Machine();

		@Config.Name("deconversion_unit")
		@Config.Comment("Deconversion Unit (line 2). Time: the cycle")
		public Machine deconversionUnit = new Machine();

		@Config.Name("reconversion_unit")
		@Config.Comment("Reconversion Unit (line 3). Time: one batch")
		public ReconversionUnit reconversionUnit = new ReconversionUnit();

		@Config.Name("pellet_press")
		@Config.Comment("Pellet Press (line 3). Time: both modes")
		public PelletPress pelletPress = new PelletPress();

		@Config.Name("acheson_furnace")
		@Config.Comment("Acheson Furnace. Time: one item (the heating is not affected)")
		public Machine achesonFurnace = new Machine();

		@Config.Name("modular_assembly_station")
		@Config.Comment("Modular Assembly Station. Time: one assembly")
		public AssemblyStation assemblyStation = new AssemblyStation();
	}

	public static class Machine
	{
		@Config.Comment("A modifier to apply to the energy this machine uses (its energy buffer grows with it)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment("A modifier to apply to this machine's processing time (lower = faster)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
	}

	public static class FilterPress
	{
		@Config.Comment("A modifier to apply to the energy this machine uses (its energy buffer grows with it)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment("A modifier to apply to this machine's processing time (lower = faster)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment("How many batches a filter cloth lasts (keep it the same on the server and the clients)")
		@Config.RangeInt(min = 1, max = 32000)
		@Config.RequiresMcRestart
		public int filterLife = 64;
	}

	public static class MetalExtractor
	{
		@Config.Comment("A modifier to apply to the energy this machine uses (its energy buffer grows with it)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment("A modifier to apply to this machine's processing time (lower = faster)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment("A modifier to apply to the life of the electrodes (keep it the same on the server and the clients)")
		@Config.RangeDouble(min = 0.01, max = 100)
		@Config.RequiresMcRestart
		public double electrodeLifeModifier = 1;
	}

	public static class ReconversionUnit
	{
		@Config.Comment("A modifier to apply to the energy this machine uses (its energy buffer grows with it)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment("A modifier to apply to this machine's processing time (lower = faster)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment("Lubricating oil (mB) each closed drum uses, when there is any; with oil the modules wear half as fast")
		@Config.RangeInt(min = 1, max = 8000)
		public int oilPerDrum = 50;
	}

	public static class PelletPress
	{
		@Config.Comment("A modifier to apply to the energy this machine uses (its energy buffer grows with it)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment("A modifier to apply to this machine's processing time (lower = faster)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment("Lubricating oil (mB) a full lot uses, when there is any; with oil the modules wear half as fast")
		@Config.RangeInt(min = 1, max = 8000)
		public int oilPerLot = 48;
	}

	public static class AssemblyStation
	{
		@Config.Comment("A modifier to apply to the energy this machine uses (its energy buffer grows with it)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment("A modifier to apply to this machine's processing time (lower = faster)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment("How many assemblies a module lasts (keep it the same on the server and the clients)")
		@Config.RangeInt(min = 1, max = 32000)
		@Config.RequiresMcRestart
		public int moduleLife = 100;
	}

	// ---------------------------------------------------------------- crops

	public static class Crops
	{
		@Config.Comment("The castor plant (castor oil)")
		public Castor castor = new Castor();
	}

	public static class Castor
	{
		@Config.Comment("Chance per random tick that the plant grows a stage (with enough light and room)")
		@Config.RangeDouble(min = 0, max = 1)
		public double growthChance = 0.2;

		@Config.Comment("Chance per random tick that ripe pods burst and throw their seeds around")
		@Config.RangeDouble(min = 0, max = 1)
		public double burstChance = 0.05;

		@Config.Comment("Weight of castor seeds among the seeds dropped by tall grass (wheat seeds weigh 10; 0 = never)")
		@Config.RangeInt(min = 0, max = 100)
		@Config.RequiresMcRestart
		public int grassSeedWeight = 2;
	}

	@SubscribeEvent
	public static void onChanged(ConfigChangedEvent.OnConfigChangedEvent event)
	{
		if(ImmersiveAtomic.MODID.equals(event.getModID()))
		{
			ConfigManager.sync(ImmersiveAtomic.MODID, Config.Type.INSTANCE);
			MachineSettings.applyLocal();
		}
	}
}
