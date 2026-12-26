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
 * numbers), its energy buffer, tanks and flows, and what is its own; performance, what each player sees and hears; radiation; crops. Categories are written in the order of the fields below.
 * The server's machine numbers are sent to every player who joins (MachineSettings), so progress bars and tooltips match.
 * Not here on purpose: recipes (CraftTweaker's job, as in IE), structures and ports, slot counts (old saves would lose
 * items), batch sizes (tied to the recipes and the windows), yields (the recycling loops would make material from nothing), and
 * the timing of animations and sounds.
 */
@Config(modid = ImmersiveAtomic.MODID)
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID)
public class IAConfig
{
	private static final String ENERGY = "A modifier to apply to the energy this machine uses (its energy buffer grows with it)",
			TIME = "A modifier to apply to this machine's processing time (lower = faster)",
			BUFFER = "Energy (IF) the machine stores",
			TANK = "Size (mB) of the main tanks. The smallest value still holds a whole batch",
			RATE = "Fluid (mB per tick) each output port pushes into the pipe or tank next to it",
			IDLE = "Energy (IF per tick) the panel and the instruments use while the machine waits (0 = none)",
			OIL_WEAR = "A modifier to apply to how fast the transformer's insulating oil wears (2.0 = twice as fast)";

	@Config.Comment("Show the pre-alpha note in chat (thanks, wiki/roadmap and issue tracker links) the first time you join a world after starting the game")
	public static boolean welcomeMessage = true;

	@Config.Comment("The ores: one tab per mineral, with each kind of deposit and its vein for IE's Excavator")
	public static Ores ores = new Ores();

	@Config.Comment("The machines: one tab per machine. Modifiers: 1.0 = the mod's numbers, 2.0 = twice, 0.5 = half. The server's numbers are used by everyone on it. Tank and buffer sizes change when the world is opened again")
	public static Machines machines = new Machines();

	@Config.Comment("What each player sees and hears of the machines, for slower computers and large factories. Only this game's: the server's is not used. The machines' bodies are part of the world and follow Minecraft's own render distance")
	public static Performance performance = new Performance();

	@Config.Comment("Radiation: what gives it off, what it does to the body, and the detectors' sound")
	public static Radiation radiation = new Radiation();

	@Config.Comment("The crops")
	public static Crops crops = new Crops();

	// ---------------------------------------------------------------- ores

	public static class Ores
	{
		@Config.Comment("Fluorite (the HF Kiln's raw material)")
		public Fluorite fluorite = new Fluorite();

		@Config.Comment("Zircon (zirconium, hafnium and titanium)")
		public Zircon zircon = new Zircon();

		@Config.Comment("Borax (boron)")
		public Borax borax = new Borax();

		@Config.Comment("Cassiterite (tin)")
		public Tin tin = new Tin();

		@Config.Comment("Wolframite (tungsten)")
		public Tungsten tungsten = new Tungsten();

		@Config.Comment("Chromite (chromium)")
		public Chromite chromite = new Chromite();

		@Config.Comment("Salt (the Downs Cell's sodium and chlorine)")
		public Salt salt = new Salt();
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
		@Config.Comment("Chance that IE's Crusher gets a titanium dust (rutile) out of a zircon ore, besides the zircon: the mod's only source of titanium (0 = none)")
		@Config.RangeDouble(min = 0, max = 1)
		@Config.RequiresMcRestart
		public double titaniumChance = 0.5;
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

	public static class Tungsten
	{
		@Config.Comment("Wolframite ore, deep and rare, in the Overworld's stone (turn it off when another mod brings its own)")
		public Ore stone = new Ore(true, 3, 5, 5, 40);
		@Config.Comment("Wolframite as a mineral vein of IE's Excavator (with tin and quartz)")
		public Excavator excavator = new Excavator(true, 8);
	}

	public static class Chromite
	{
		@Config.Comment("Chromite ore, deeper and rarer, in the Overworld's stone")
		public Ore stone = new Ore(true, 3, 6, 5, 32);
		@Config.Comment("Chromite as a mineral vein of IE's Excavator (with iron and nickel)")
		public Excavator excavator = new Excavator(true, 8);
	}

	public static class Salt
	{
		@Config.Comment("Halite ore, big beds in the Overworld's stone")
		public Ore stone = new Ore(true, 3, 16, 10, 50);
		@Config.Comment("Salt crust, common small patches on the ocean floor's sand and gravel")
		public Surface ocean = new Surface(true, 2, 14);
		@Config.Comment("Halite as a mineral vein of IE's Excavator (with gypsum)")
		public Excavator excavator = new Excavator(true, 20);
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

	// ---------------------------------------------------------------- radiation

	public static class Radiation
	{
		/** No source is felt from further than this (blocks). */
		public static final int MAX_RANGE = 16;

		@Config.Comment("Turn radiation on: the dose, its effects and the detectors' readings")
		public boolean enabled = true;
		@Config.Comment("A modifier to apply to every source (2.0 = twice as strong). On a server, players should use the server's value, or their detectors show another number")
		@Config.RangeDouble(min = 0, max = 100)
		public double strength = 1;
		@Config.Comment("What the dose does to the body (hunger, nausea, damage). Off: it is only measured")
		public boolean effects = true;
		@Config.Comment("Dose (R) the body gets rid of per minute")
		@Config.RangeDouble(min = 0, max = 1000)
		public double recovery = 0.5;
		@Config.Comment("Dose (R) from which it is moderate: hunger and weakness")
		@Config.RangeDouble(min = 0.1, max = 1000000)
		public double moderateDose = 50;
		@Config.Comment("Dose (R) from which it is high: also nausea, and health no longer comes back by itself")
		@Config.RangeDouble(min = 0.1, max = 1000000)
		public double highDose = 100;
		@Config.Comment("Dose (R) from which it is severe: also three hearts less and some damage")
		@Config.RangeDouble(min = 0.1, max = 1000000)
		public double severeDose = 200;
		@Config.Comment("Dose (R) from which it is lethal: constant damage")
		@Config.RangeDouble(min = 0.1, max = 1000000)
		public double lethalDose = 400;
		@Config.Comment("Volume of the detectors' clicks (only this game's; 0 = silent)")
		@Config.RangeDouble(min = 0, max = 1)
		public double detectorVolume = 1;
	}

	// ---------------------------------------------------------------- machines

	public static class Machines
	{
		@Config.Name("chemical_processing_unit")
		@Config.Comment("Chemical Processing Unit (line 1). Time: the reaction (pumping in and out is not affected)")
		public ChemicalProcessor chemicalProcessor = new ChemicalProcessor();

		@Config.Name("filtration_unit")
		@Config.Comment("Filtration Unit (line 1). Time: pressurising and filtering (the press's movements are not affected)")
		public FilterPress filterPress = new FilterPress();

		@Config.Name("chemical_separation_unit")
		@Config.Comment("Chemical Separation Unit (line 1). Time: the settling")
		public ChemicalSeparator chemicalSeparator = new ChemicalSeparator();

		@Config.Name("metal_extractor")
		@Config.Comment("Metal Extractor (line 1). Time: preparing and recovery (the tray's movements are not affected)")
		public MetalExtractor metalExtractor = new MetalExtractor();

		@Config.Name("precipitation_unit")
		@Config.Comment("Precipitation Unit (line 1). Time: precipitation and dewatering")
		public PrecipitationUnit precipitationUnit = new PrecipitationUnit();

		@Config.Name("industrial_dryer")
		@Config.Comment("Industrial Dryer (line 1). Time: heating up and drying (loading and discharging are not affected)")
		public CycleMachine industrialDryer = new CycleMachine();

		@Config.Name("sulfuric_acid_unit")
		@Config.Comment("Sulfuric Acid Unit (line 2 support). Time: the cycle")
		public SulfuricAcidUnit sulfuricAcidUnit = new SulfuricAcidUnit();

		@Config.Name("hf_kiln")
		@Config.Comment("HF Kiln (line 2 support). Time: heating up and the cycle")
		public CycleMachine hfKiln = new CycleMachine();

		@Config.Name("electrolyzer")
		@Config.Comment("Electrolyzer (line 2 support). Time: the cycle")
		public Electrolyzer electrolyzer = new Electrolyzer();

		@Config.Name("neutralizer")
		@Config.Comment("Neutralizer (general line). Time: the cycle")
		public CycleMachine neutralizer = new CycleMachine();

		@Config.Name("distiller")
		@Config.Comment("Distiller (general line). Time: heating the boiler and the batch (cooling down is not affected)")
		public Distiller distiller = new Distiller();

		@Config.Name("downs_cell")
		@Config.Comment("Downs Cell (general line). Time: melting the salt and the batch (cooling down is not affected)")
		public DownsCell downsCell = new DownsCell();

		@Config.Name("reduction_unit")
		@Config.Comment("Reduction Unit (line 2). Time: the cycle (the bed's five seconds and the drums' hoist are not affected)")
		public CycleMachine reductionUnit = new CycleMachine();

		@Config.Name("hydrofluorinator")
		@Config.Comment("Hydrofluorinator (line 2). Time: the cycle (the half minute of heating is not affected)")
		public CycleMachine hydrofluorinator = new CycleMachine();

		@Config.Name("fluorination_unit")
		@Config.Comment("Fluorination Unit (line 2). Time: the cycle (the ten seconds of filling with fluorine are not affected)")
		public FluorinationUnit fluorinationUnit = new FluorinationUnit();

		@Config.Name("enrichment_unit")
		@Config.Comment("Enrichment Unit (line 2). Time: the cycle (the centrifuges' spin-up is not affected)")
		public EnrichmentUnit enrichmentUnit = new EnrichmentUnit();

		@Config.Name("deconversion_unit")
		@Config.Comment("Deconversion Unit (line 2). Time: the cycle")
		public DeconversionUnit deconversionUnit = new DeconversionUnit();

		@Config.Name("reconversion_unit")
		@Config.Comment("Reconversion Unit (line 3, in development). Time: one batch")
		public ReconversionUnit reconversionUnit = new ReconversionUnit();

		@Config.Name("pellet_press")
		@Config.Comment("Pellet Press (line 3, in development). Time: both modes")
		public PelletPress pelletPress = new PelletPress();

		@Config.Name("acheson_furnace")
		@Config.Comment("Acheson Furnace. Time: one item (the heating is not affected)")
		public AchesonFurnace achesonFurnace = new AchesonFurnace();

		@Config.Name("modular_assembly_station")
		@Config.Comment("Modular Assembly Station (in development). Time: one assembly")
		public AssemblyStation assemblyStation = new AssemblyStation();
	}

	public static class ChemicalProcessor
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 16000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 8000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
		@Config.Comment("Fluid (mB per tick) that goes into the reactor")
		@Config.RangeInt(min = 1, max = 8000)
		public int fillRate = 100;
		@Config.Comment("Fluid (mB per tick) that leaves the reactor")
		@Config.RangeInt(min = 1, max = 8000)
		public int drainRate = 50;
		@Config.Comment("Recycled effluent (mB) a batch takes at most; it saves reagent (0 = none is reused)")
		@Config.RangeInt(min = 0, max = 4000)
		public int maxRecycled = 4000;
	}

	public static class ChemicalSeparator
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 32000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 8000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment("Size (mB) of the solvent tank. The smallest value still holds the solvent that comes back")
		@Config.RangeInt(min = 7200, max = 1000000)
		@Config.RequiresWorldRestart
		public int solventTankCapacity = 8000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
	}

	public static class PrecipitationUnit
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 32000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 8000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
		@Config.Comment("How much shorter (%) the precipitation gets with a full crystal bed, after five batches in a row of one material. 0 turns the bed's speed off")
		@Config.RangeInt(min = 0, max = 90)
		public int crystalBedSpeed = 25;
	}

	public static class EnrichmentUnit
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 16000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 32000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 10000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 200;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
	}

	public static class SulfuricAcidUnit
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 16000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 8000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment("Size (mB) of the steam tank")
		@Config.RangeInt(min = 3000, max = 1000000)
		@Config.RequiresWorldRestart
		public int steamTankCapacity = 4000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
	}

	public static class CycleMachine
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 16000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 4000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
	}

	public static class Distiller
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 16000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 4000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment("Size (mB) of the steam tank")
		@Config.RangeInt(min = 1000, max = 1000000)
		@Config.RequiresWorldRestart
		public int steamTankCapacity = 4000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
		@Config.Comment("On water, while there is steam, the energy per tick is multiplied by this")
		@Config.RangeDouble(min = 0.001, max = 1)
		public double steamEnergy = 0.25;
		@Config.Comment("Batches of water that give one salt")
		@Config.RangeInt(min = 1, max = 1000)
		public int saltEvery = 4;
	}

	public static class DownsCell
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 16000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 4000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
		@Config.Comment("Batches one calcium chloride (the optional flux) lasts")
		@Config.RangeInt(min = 1, max = 1000)
		public int fluxBatches = 8;
		@Config.Comment("With the flux, the energy per tick is multiplied by this")
		@Config.RangeDouble(min = 0.001, max = 1)
		public double fluxEnergy = 0.8;
		@Config.Comment("With the flux, the melting time is multiplied by this")
		@Config.RangeDouble(min = 0.001, max = 1)
		public double fluxMelting = 0.5;
	}

	public static class DeconversionUnit
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 32000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 4000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
		@Config.Comment("How much longer (%) a cycle takes while the candle filters are full of dust, waiting for the steam that cleans them. 0 turns the slowdown off")
		@Config.RangeInt(min = 0, max = 1000)
		public int cloggedFilterSlowdown = 50;
	}

	public static class Electrolyzer
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 32000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 4000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment("Size (mB) of the insulating oil tank")
		@Config.RangeInt(min = 1000, max = 1000000)
		@Config.RequiresWorldRestart
		public int oilTankCapacity = 4000;
		@Config.Comment("Size (mB) of the heavy water tank")
		@Config.RangeInt(min = 1000, max = 1000000)
		@Config.RequiresWorldRestart
		public int heavyWaterTankCapacity = 4000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 200;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
		@Config.Comment(OIL_WEAR)
		@Config.RangeDouble(min = 0.01, max = 100)
		public double oilWearModifier = 1;
		@Config.Comment("Heavy water (mB) each cycle on water leaves (none on steam)")
		@Config.RangeInt(min = 1, max = 1000)
		public int heavyWaterPerCycle = 5;
	}

	public static class FluorinationUnit
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 32000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 4000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
		@Config.Comment("Size (mB) of the insulating oil tank")
		@Config.RangeInt(min = 1000, max = 1000000)
		@Config.RequiresWorldRestart
		public int oilTankCapacity = 4000;
		@Config.Comment(OIL_WEAR)
		@Config.RangeDouble(min = 0.01, max = 100)
		public double oilWearModifier = 1;
	}

	public static class AchesonFurnace
	{
		@Config.Comment(ENERGY)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment(TIME)
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 32000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 4000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment("Size (mB) of the insulating oil tank")
		@Config.RangeInt(min = 1000, max = 1000000)
		@Config.RequiresWorldRestart
		public int oilTankCapacity = 4000;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
		@Config.Comment(OIL_WEAR)
		@Config.RangeDouble(min = 0.01, max = 100)
		public double oilWearModifier = 1;
		@Config.Comment("Time (ticks) the cold bed takes to heat up")
		@Config.RangeInt(min = 1, max = 72000)
		@Config.RequiresWorldRestart
		public int heatingTicks = 600;
		@Config.Comment("How many times as long as IE's graphite electrode the UHP electrode lasts, in every machine")
		@Config.RangeInt(min = 1, max = 1000)
		public int uhpElectrodeLife = 8;
	}

	public static class FilterPress
	{
		@Config.Comment("A modifier to apply to the energy this machine uses (its energy buffer grows with it)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double energyModifier = 1;
		@Config.Comment("A modifier to apply to this machine's processing time (lower = faster)")
		@Config.RangeDouble(min = 0.001, max = 100)
		public double timeModifier = 1;
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 32000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 8000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment("Size (mB) of the wash solution, hydraulic oil and chemical effluent tanks")
		@Config.RangeInt(min = 2000, max = 1000000)
		@Config.RequiresWorldRestart
		public int supplyTankCapacity = 4000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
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
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 32000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 12000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment("Size (mB) of the insulating oil tank")
		@Config.RangeInt(min = 1000, max = 1000000)
		@Config.RequiresWorldRestart
		public int oilTankCapacity = 4000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
		@Config.Comment(OIL_WEAR)
		@Config.RangeDouble(min = 0.01, max = 100)
		public double oilWearModifier = 1;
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
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 32000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 4000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment(RATE)
		@Config.RangeInt(min = 1, max = 100000)
		public int outputRate = 100;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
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
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 64000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 4000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment(IDLE)
		@Config.RangeInt(min = 0, max = 1000)
		public int idleEnergy = 1;
		@Config.Comment("Share of the product the fast mode loses (0.25 = a quarter)")
		@Config.RangeDouble(min = 0, max = 0.9)
		public double fastModeLoss = 0.25;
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
		@Config.Comment(BUFFER)
		@Config.RangeInt(min = 4000, max = 100000000)
		@Config.RequiresWorldRestart
		public int energyCapacity = 32000;
		@Config.Comment(TANK)
		@Config.RangeInt(min = 4000, max = 1000000)
		@Config.RequiresWorldRestart
		public int tankCapacity = 16000;
		@Config.Comment("How many assemblies a module lasts (keep it the same on the server and the clients)")
		@Config.RangeInt(min = 1, max = 32000)
		@Config.RequiresMcRestart
		public int moduleLife = 100;
	}

	// ---------------------------------------------------------------- performance

	public static class Performance
	{
		@Config.Comment("Blocks away up to which the machines' moving parts and the fluids behind their windows are drawn. Farther than this they are not there at all (the Filter Press has no plates)")
		@Config.RangeInt(min = 16, max = 256)
		public int movingPartsDistance = 64;
		@Config.Comment("Blocks away up to which the machines' lights are drawn: LEDs, gauges, flames, hot elements")
		@Config.RangeInt(min = 16, max = 256)
		public int lightsDistance = 64;
		@Config.Comment("The machines' particles: steam, smoke, splashes, dust and sparks")
		public boolean particles = true;
		@Config.Comment("Blocks away up to which the particles appear (Minecraft itself shows most of them only up to 32)")
		@Config.RangeInt(min = 8, max = 48)
		public int particlesDistance = 48;
		@Config.Comment("Blocks away up to which the machines are heard. Most fade out at 16 by themselves, the Enrichment Unit and the reactors of the conversion line at 32: this only brings them nearer")
		@Config.RangeInt(min = 8, max = 32)
		public int soundDistance = 32;
		@Config.Comment("How many sounds the whole game can play at once, other mods included (Minecraft: 28). When they run out the game cuts sounds that are playing; the machines leave a quarter of them free and the nearest ones play first")
		@Config.RangeInt(min = 28, max = 128)
		@Config.RequiresMcRestart
		public int soundChannels = 64;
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
			MachineSettings.localChanged();
		}
	}
}
