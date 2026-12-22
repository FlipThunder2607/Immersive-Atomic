package immersiveatomic.common.block;

import immersiveatomic.common.MachineSettings;

import immersiveatomic.common.INSounds;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.INContent;
import immersiveatomic.common.multiblock.ChemicalSeparatorStructure;
import immersiveatomic.common.multiblock.MultiblockChemicalSeparator;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * One part of a formed Chemical Separation Unit: which template block it replaced and how the structure is turned.
 * The master part also holds the machine; the port parts hand their capability, on their own face only, to the
 * master's tanks (see {@link ChemicalSeparatorStructure#PORTS}).
 *
 * Solvent extraction in two mixer-settler stages, with the solvent going round between them. The mixers work
 * continuously; each settler works in batches (fill, settle, drain) and the mixer in front of it waits while it settles.
 * 1 extraction: mixer A mixes crude solution with clean solvent from the reservoir into settler A. Settled, the
 * loaded solvent (with the uranium) floats and the chemical effluent sinks; the effluent goes to its tank and the
 * loaded solvent to the loaded solvent line.
 * 2 stripping: mixer B mixes the loaded solvent with stripping solution into settler B, which takes the uranium back.
 * Settled, the purified solution sinks and goes to its tank; the clean solvent floats and goes back to the reservoir,
 * less a small loss that the solvent port tops up.
 * Without stripping solution, stage 1 goes on until the loaded solvent line is full.
 *
 * Sounds: each mixer and each pump has its own, played from the part where it stands in the model (IE keeps one
 * looping sound per block): the two mixers while they mix, the extraction pump while the loaded solvent and the
 * effluent leave settler A, the stripping pump while the clean solvent and the purified solution leave settler B
 * (see {@link #SOUND_PARTS}).
 */
public class TileChemicalSeparator extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	/** The structure, from ChemicalSeparatorStructure and MultiblockChemicalSeparator (TileMachinePart). */
	static final Layout LAYOUT = new Layout()
	{
		@Override public char get(int dx, int dy, int dz) { return ChemicalSeparatorStructure.get(dx, dy, dz); }
		@Override public int portAt(int dx, int dy, int dz) { return ChemicalSeparatorStructure.portAt(dx, dy, dz); }
		@Override public int[] portFace(int dx, int dy, int dz) { return ChemicalSeparatorStructure.portFace(dx, dy, dz); }
		@Override public int[] rotate(int dx, int dz, int turns, boolean mirror) { return ChemicalSeparatorStructure.rotate(dx, dz, turns, mirror); }
		@Override public int turns(EnumFacing facing) { return MultiblockChemicalSeparator.turns(facing); }
		@Override public BlockPos toWorld(BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz) { return MultiblockChemicalSeparator.toWorld(trigger, facing, mirror, dx, dy, dz); }
		@Override public ItemStack stackFor(char c) { return MultiblockChemicalSeparator.stackFor(c); }
		@Override public int[] master() { return new int[]{ChemicalSeparatorStructure.MASTER_DX, ChemicalSeparatorStructure.MASTER_DY, ChemicalSeparatorStructure.MASTER_DZ}; }
	};

	@Override
	protected Layout layout()
	{
		return LAYOUT;
	}

	public TileChemicalSeparator getMaster()
	{
		return (TileChemicalSeparator)master();
	}

	/** Base numbers, scaled by the config's energy and time modifiers (configure, called by MachineSettings). */
	static final int BASE_MIXER_ENERGY = 80, BASE_PUMP_ENERGY = 16, BASE_SETTLE_TICKS = 600, BASE_ENERGY_CAPACITY = 32000;
	public static int MIXER_ENERGY = BASE_MIXER_ENERGY, PUMP_ENERGY = BASE_PUMP_ENERGY, SETTLE_TICKS = BASE_SETTLE_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;

	public static void configure(double energy, double time)
	{
		MIXER_ENERGY = MachineSettings.energy(BASE_MIXER_ENERGY, energy);
		PUMP_ENERGY = MachineSettings.energy(BASE_PUMP_ENERGY, energy);
		SETTLE_TICKS = MachineSettings.time(BASE_SETTLE_TICKS, time);
		ENERGY_CAPACITY = MachineSettings.capacity(BASE_ENERGY_CAPACITY, energy);
	}

	public static final int TANK_CAPACITY = 16000, SETTLER_CAPACITY = 16000;
	/**
	 * One batch of each settler (line 1 rebalance, 16/12/2026): A takes the crude solution (6000 mB of uranium's, 8000 of
	 * zirconium's) + 3600 solvent, B the 3600 loaded solvent + 2000 stripping, so the purified solution is 2000 mB a batch.
	 */
	public static final int A_SOLVENT = 3600, B_SOLVENT = 3600, B_AQUEOUS = 2000;

	public static int aAqueous(int material)
	{
		return material == MAT_ZIRCONIUM ? 8000 : 6000;
	}

	/** Cresol (16/12/2026): 6000 creosote + 1500 caustic soda -> 5000 dephenolized creosote + 2500 soda with the phenols. */
	public static int aSolvent(int material)
	{
		return material == MAT_CRESOL ? 1500 : A_SOLVENT;
	}

	public static int effluentAmount(int material)
	{
		return material == MAT_CRESOL ? 5000 : aAqueous(material);
	}

	/** ... then 2500 of that soda + 1500 sulfuric acid -> 1000 cresol; the 3000 of water with sodium sulfate are lost. */
	public static int bSolvent(int material)
	{
		return material == MAT_CRESOL ? 2500 : B_SOLVENT;
	}

	public static int bAqueous(int material)
	{
		return material == MAT_CRESOL ? 1500 : B_AQUEOUS;
	}

	public static int purifiedAmount(int material)
	{
		return material == MAT_CRESOL ? 1000 : B_AQUEOUS;
	}

	/** Solvent lost per batch (carried away in the water, evaporated); the cresol's caustic soda is all used up. */
	/** Mixing both batches, then the pumps draining both settlers (each drains its two layers at once). */
	public static int batchEnergy(int material)
	{
		int mixA = A_FILL_TICKS;
		int mixB = bSolvent(material) / B_SOLVENT_RATE;
		int drainA = Math.max(effluentAmount(material), bSolvent(material)) / DRAIN_PER_TICK;
		int drainB = Math.max(purifiedAmount(material), bSolvent(material)) / DRAIN_PER_TICK;
		return (mixA + mixB) * MIXER_ENERGY + (drainA + drainB) * PUMP_ENERGY;
	}

	/** One settler's round: filling, settling, draining (the two stages run side by side). */
	public static int batchTicks(int material)
	{
		return A_FILL_TICKS + SETTLE_TICKS
				+ Math.max(effluentAmount(material), bSolvent(material)) / DRAIN_PER_TICK;
	}

	public static int solventLoss(int material)
	{
		return material == MAT_CRESOL ? aSolvent(material) : material == MAT_ZIRCONIUM ? 200 : 150;
	}
	/**
	 * The solvent reservoir is a surge tank: the solvent port only tops it up to MAKEUP_LEVEL (one batch of mixer A), the
	 * rest is kept free for the clean solvent coming back from settler B. With the port allowed to fill it up, the
	 * returning solvent had nowhere to go, settler B stopped, the loaded line filled and settler A stopped too.
	 */
	// most it ever holds: the make-up level plus one batch coming back from settler B (7200)
	public static final int SOLVENT_CAPACITY = 8000, MAKEUP_LEVEL = A_SOLVENT;
	/** Mixer feed per tick (A fills in 300 ticks, B in 240). */
	public static final int A_SOLVENT_RATE = 12, B_SOLVENT_RATE = 15, B_AQUEOUS_RATE = 9, A_FILL_TICKS = 300;

	public static int aAqueousRate(int material)
	{
		return (aAqueous(material) + A_FILL_TICKS - 1) / A_FILL_TICKS;
	}

	public static int aSolventRate(int material)
	{
		return material == MAT_CRESOL ? 5 : A_SOLVENT_RATE;
	}
	public static final int DRAIN_PER_TICK = 100, PUSH_PER_TICK = 100;
	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5;
	public static final int PHASE_FILL = 0, PHASE_SETTLE = 1, PHASE_DRAIN = 2;
	/** Bucket slots: a full container in and the empty one back for each input tank, an empty one in and the full one out for each output tank. */
	public static final int SLOT_CRUDE_IN = 0, SLOT_CRUDE_OUT = 1, SLOT_STRIPPING_IN = 2, SLOT_STRIPPING_OUT = 3,
			SLOT_EFFLUENT_IN = 4, SLOT_EFFLUENT_OUT = 5, SLOT_PURIFIED_IN = 6, SLOT_PURIFIED_OUT = 7, SLOTS = 8;

	/** The block this part replaced (state + tile NBT), put back on disassembly. */

	// ---------- master only ----------
	/**
	 * The materials it separates (15/11/2026): the uranium's crude solution as always (chemical effluent and purified
	 * uranium solution out), and the zirconium solution straight from the Chemical Processor: the solvent takes the hafnium, which is
	 * little, and settler B gives it as the hafnium solution; the zirconium stays in the water and leaves settler A by the
	 * effluent port as the purified zirconium solution (20/12/2026). Each settler
	 * and the loaded solvent line keep their batch's material, so two materials never meet; same solvent and stripping
	 * solution for both. The cresol (20/12/2026) takes the same two steps with liquids of its own: caustic soda by the
	 * solvent port, sulfuric acid by the stripping port.
	 */
	public static final int MAT_URANIUM = 0, MAT_ZIRCONIUM = 1, MAT_CRESOL = 2, MATERIALS = 3;

	public static Fluid crudeOf(int m)
	{
		return m == MAT_CRESOL ? net.minecraftforge.fluids.FluidRegistry.getFluid("creosote")
				: m == MAT_ZIRCONIUM ? immersiveatomic.common.INRawMaterials.fluidZirconiumSolution : INContent.fluidCrudeSolution;
	}

	public static Fluid effluentOf(int m)
	{
		return m == MAT_CRESOL ? immersiveatomic.common.INPlantFluids.dephenolizedCreosote
				: m == MAT_ZIRCONIUM ? immersiveatomic.common.INRawMaterials.fluidZirconiumSolutionPurified : INContent.fluidEffluent;
	}

	public static Fluid purifiedOf(int m)
	{
		return m == MAT_CRESOL ? immersiveatomic.common.INPlantFluids.cresol
				: m == MAT_ZIRCONIUM ? immersiveatomic.common.INRawMaterials.fluidHafniumSolution : INContent.fluidPurifiedSolution;
	}

	public static Fluid solventOf(int m)
	{
		return m == MAT_CRESOL ? immersiveatomic.common.INPlantFluids.causticSoda : INContent.fluidSolvent;
	}

	public static Fluid strippingOf(int m)
	{
		return m == MAT_CRESOL ? INContent.fluidSulfuricAcid : INContent.fluidStrippingSolution;
	}

	/** The (first) material of a fluid in one of the roles (crude, solvent, stripping, effluent, purified), or -1. */
	public static int materialOf(Fluid f, java.util.function.IntFunction<Fluid> role)
	{
		for(int m = 0; m < MATERIALS; m++)
			if(f != null && INContent.isFluid(f, role.apply(m)))
				return m;
		return -1;
	}

	static int materialIn(FluidTank t, java.util.function.IntFunction<Fluid> role)
	{
		return t.getFluid() == null ? 0 : Math.max(0, materialOf(t.getFluid().getFluid(), role));
	}

	/** Uranium and zirconium share their liquids and can follow one another; the cresol shares none with them. */
	static boolean sameLiquids(int a, int b)
	{
		return a == MAT_CRESOL == (b == MAT_CRESOL);
	}

	/** A material whose liquids are inside (any input tank, the loaded line, a settler), or -1 when all are empty. */
	int held()
	{
		for(Settler s : new Settler[]{settlerA, settlerB})
			if(s.total() > 0)
				return s.material;
		return loaded.getFluidAmount() > 0 ? loadedMaterial : crude.getFluidAmount() > 0 ? materialIn(crude, TileChemicalSeparator::crudeOf)
				: solvent.getFluidAmount() > 0 ? materialIn(solvent, TileChemicalSeparator::solventOf)
				: stripping.getFluidAmount() > 0 ? materialIn(stripping, TileChemicalSeparator::strippingOf) : -1;
	}

	/** The first liquid in chooses the process: the other inputs then refuse what is not of it. */
	boolean accepts(FluidStack f, java.util.function.IntFunction<Fluid> role)
	{
		int m = f == null ? -1 : materialOf(f.getFluid(), role), held = held();
		return m >= 0 && (held < 0 || sameLiquids(m, held));
	}

	final FluidTank crude = new FluidTank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack f)
		{
			return accepts(f, TileChemicalSeparator::crudeOf);
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	/** The material of the solvent waiting in the loaded line (MAT_*). */
	int loadedMaterial = MAT_URANIUM;
	final FluidTank stripping = input(TANK_CAPACITY, TileChemicalSeparator::strippingOf);
	/** Solvent reservoir: the initial charge, the top-ups (up to MAKEUP_LEVEL) and the clean solvent coming back from settler B. */
	final FluidTank solvent = new FluidTank(SOLVENT_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack f)
		{
			return accepts(f, TileChemicalSeparator::solventOf);
		}

		/** From outside (the solvent port) only up to the make-up level; the return from settler B uses fillInternal. */
		@Override
		public int fill(FluidStack resource, boolean doFill)
		{
			int room = MAKEUP_LEVEL - getFluidAmount();
			if(resource == null || room <= 0)
				return 0;
			FluidStack part = resource.copy();
			part.amount = Math.min(part.amount, room);
			return super.fill(part, doFill);
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final FluidTank effluent = output(TANK_CAPACITY);
	final FluidTank purified = output(TANK_CAPACITY);
	/** Loaded solvent line between settler A and mixer B (no port). */
	final FluidTank loaded = output(TANK_CAPACITY);
	final Settler settlerA = new Settler(), settlerB = new Settler();

	{
		solvent.setCanDrain(false);
	}
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			FluidStack held = FluidUtil.getFluidContained(stack);
			switch(slot)
			{
				case SLOT_CRUDE_IN: return held != null && materialOf(held.getFluid(), TileChemicalSeparator::crudeOf) >= 0;
				case SLOT_STRIPPING_IN: return held != null && materialOf(held.getFluid(), TileChemicalSeparator::strippingOf) >= 0;
				case SLOT_EFFLUENT_IN: return FluidUtil.getFluidHandler(stack) != null && (held == null || materialOf(held.getFluid(), TileChemicalSeparator::effluentOf) >= 0);
				case SLOT_PURIFIED_IN: return FluidUtil.getFluidHandler(stack) != null && (held == null || materialOf(held.getFluid(), TileChemicalSeparator::purifiedOf) >= 0);
				default: return false; // outputs only take what the machine puts there
			}
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
		{
			return isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			markDirty();
		}
	};
	int state = STATE_IDLE;
	/** IE convention: a redstone signal stops the machine; hammering the redstone port inverts that. */
	boolean redstoneInverted;
	/** What moved this tick, for the interface (impellers turning, flow lights) and the pump sound. */
	boolean mixingA, mixingB, flowLoaded, flowClean, flowEffluent, flowPurified;
	/** What the client last got for the windows of the model. */
	int sentWindows = Integer.MIN_VALUE;

	// ---------- client only: the settlers seen through the windows of the model, {phase, ticks, top, bottom, material} ----------
	public int[] clientSettlerA = new int[5], clientSettlerB = new int[5];
	/** What moved last tick, as the bits of {@link #moving()}. */
	public int clientMoving;
	/** The master's state (STATE_*), for the panel's LEDs. */
	public int clientState;
	/** Client: the master has energy (the gauges' backlight, the red LED). */
	public boolean clientPowered;
	/** Client: each mixer's agitator (A, B), turned in the master's client tick; and what its renderer eases. */
	public final float[] mixerAngle = new float[2], mixerSpeed = new float[2], mixerLevel = new float[2], mixerBlend = new float[2];
	public float mixerShownAt;
	public static final float MIXER_DEGREES_PER_TICK = 12;

	/** What moves: the mixers, and the fluid in each line (also the interface's flow lights). */
	public static final int MOVE_MIXER_A = 1, MOVE_MIXER_B = 2, MOVE_LOADED = 4, MOVE_CLEAN = 8, MOVE_EFFLUENT = 16, MOVE_PURIFIED = 32;
	/**
	 * The parts that play a sound, where that mixer or pump stands in the model, and what runs it: {dx, dy, dz, bits of
	 * moving()}. Settler A (extraction) is the front (west) one, settler B (stripping) the back one.
	 */
	static final int[][] SOUND_PARTS = {
			{-1, 1, 1, MOVE_MIXER_A},                   // mixer A, under its motor
			{2, 1, 1, MOVE_MIXER_B},                    // mixer B
			{0, 0, 7, MOVE_LOADED | MOVE_EFFLUENT},     // extraction pump: settler A's loaded solvent to mixer B, the effluent out
			{1, 0, 7, MOVE_CLEAN | MOVE_PURIFIED},      // stripping pump: settler B's clean solvent back, the purified solution out
	};
	/** The agitator's loop comes in as its 2.5 s start-up ends (the user's recording). */
	static final int MIXER_LOOP_DELAY = 50;
	/** This part's sound (client), made on its first tick when the part has one. */
	LoopSound sound;

	/** A settling basin: its step, the ticks in it, and how much of each layer it holds (solvent on top, water below). */
	static class Settler
	{
		int phase = PHASE_FILL, ticks, top, bottom;
		/** The batch's material (MAT_*). */
		int material = MAT_URANIUM;

		int total()
		{
			return top + bottom;
		}

		NBTTagCompound write()
		{
			NBTTagCompound n = new NBTTagCompound();
			n.setInteger("phase", phase);
			n.setInteger("ticks", ticks);
			n.setInteger("top", top);
			n.setInteger("bottom", bottom);
			n.setInteger("material", material);
			return n;
		}

		void read(NBTTagCompound n)
		{
			phase = n.getInteger("phase");
			ticks = n.getInteger("ticks");
			top = n.getInteger("top");
			bottom = n.getInteger("bottom");
			material = n.getInteger("material");   // absent before: 0, the uranium
		}
	}

	FluidTank input(int capacity, java.util.function.IntFunction<Fluid> role)
	{
		FluidTank t = new FluidTank(capacity)
		{
			@Override
			public boolean canFillFluidType(FluidStack f)
			{
				return accepts(f, role);
			}

			@Override
			protected void onContentsChanged()
			{
				markDirty();
			}
		};
		t.setCanDrain(false);
		return t;
	}

	FluidTank output(int capacity)
	{
		FluidTank t = new FluidTank(capacity)
		{
			@Override
			protected void onContentsChanged()
			{
				markDirty();
			}
		};
		t.setCanFill(false);
		return t;
	}


	@Override
	public String boundsName()
	{
		return "chemical_separator";
	}

	/** The master's tank behind a fluid port, or null. */
	FluidTank portTank(TileChemicalSeparator m)
	{
		switch(getPort())
		{
			case ChemicalSeparatorStructure.PORT_CRUDE: return m.crude;
			case ChemicalSeparatorStructure.PORT_STRIPPING: return m.stripping;
			case ChemicalSeparatorStructure.PORT_SOLVENT: return m.solvent;
			case ChemicalSeparatorStructure.PORT_EFFLUENT: return m.effluent;
			case ChemicalSeparatorStructure.PORT_PURIFIED: return m.purified;
			default: return null;
		}
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		boolean right;
		if(cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
			right = port >= ChemicalSeparatorStructure.PORT_CRUDE && port <= ChemicalSeparatorStructure.PORT_PURIFIED;
		else if(cap == CapabilityEnergy.ENERGY)
			right = port == ChemicalSeparatorStructure.PORT_ENERGY;
		else
			return false;
		if(!right)
			return false;
		EnumFacing face = portWorldFace();
		return side == null || face == null || side == face;
	}

	@Override
	public boolean hasCapability(Capability<?> cap, EnumFacing side)
	{
		if(portServes(cap, side) && getMaster() != null)
			return true;
		return super.hasCapability(cap, side);
	}

	@Override
	public <T> T getCapability(Capability<T> cap, EnumFacing side)
	{
		if(portServes(cap, side))
		{
			TileChemicalSeparator m = getMaster();
			if(m != null)
			{
				if(cap == CapabilityEnergy.ENERGY)
					return CapabilityEnergy.ENERGY.cast(m.energy);
				return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(portTank(m));
			}
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire): the master, the output ports and the animated parts stay
		if(TickRetire.idle(this, world.isRemote ? isMaster() || soundBits() != 0 : isMaster() || getPort() == ChemicalSeparatorStructure.PORT_EFFLUENT || getPort() == ChemicalSeparatorStructure.PORT_PURIFIED))
			return;
		if(world.isRemote)
		{
			if(isMaster())
				for(int i = 0; i < 2; i++)
				{
					mixerSpeed[i] += (((clientMoving & (i == 0 ? MOVE_MIXER_A : MOVE_MIXER_B)) != 0 ? 1 : 0) - mixerSpeed[i]) * 0.05F;
					mixerAngle[i] = (mixerAngle[i] + mixerSpeed[i] * MIXER_DEGREES_PER_TICK) % 360;
				}
			if(isMaster())
				steam();
			int bits = soundBits();
			if(bits != 0)
			{
				if(sound == null)
					sound = (bits & (MOVE_MIXER_A | MOVE_MIXER_B)) != 0 ? new LoopSound(() -> INSounds.soundCsAgitatorStart,
							() -> INSounds.soundCsAgitatorLoop, () -> INSounds.soundCsAgitatorStop, MIXER_LOOP_DELAY) : new PumpSound();
				TileChemicalSeparator m = getMaster();
				sound.update(this, m != null && (m.clientMoving & bits) != 0);
			}
			return;
		}
		int port = getPort();
		if(port == ChemicalSeparatorStructure.PORT_EFFLUENT || port == ChemicalSeparatorStructure.PORT_PURIFIED)
			pushOutput();
		if(isMaster())
		{
			handleContainers();
			process();
			// with no pump or mixer running (settling, waiting, stopped) the panel's gauges and LEDs still draw a little, like the other machines
			if(!pumping())
				energy.use(TileChemicalProcessor.IDLE_PER_TICK);
		}
	}

	// ---------- the process ----------
	void process()
	{
		int before = state;
		mixingA = mixingB = flowLoaded = flowClean = flowEffluent = flowPurified = false;
		if(world.isBlockPowered(getTriggerPos()) != redstoneInverted)
		{
			state = STATE_DISABLED;
			if(state != before)
				markDirty();
			syncWindows();
			return;
		}
		boolean noPower = false, full = false;

		// Stage 1: mixer A feeds settler A with crude solution and clean solvent
		Settler a = settlerA;
		if(a.phase == PHASE_FILL)
		{
			int inTank = crude.getFluid() == null ? -1 : materialOf(crude.getFluid().getFluid(), TileChemicalSeparator::crudeOf);
			if(a.bottom == 0 && a.top == 0 && inTank >= 0)
				a.material = inTank;
			int needAq = Math.min(aAqueousRate(a.material), aAqueous(a.material) - a.bottom), needSol = Math.min(aSolventRate(a.material), aSolvent(a.material) - a.top);
			if(inTank == a.material && crude.getFluidAmount() >= needAq && solvent.getFluidAmount() >= needSol)
			{
				if(energy.use(MIXER_ENERGY))
				{
					crude.drainInternal(needAq, true);
					solvent.drainInternal(needSol, true);
					a.bottom += needAq;
					a.top += needSol;
					mixingA = true;
					if(a.bottom >= aAqueous(a.material) && a.top >= aSolvent(a.material))
					{
						// what each layer holds once settled (the cresol's phenols go over to the soda)
						a.bottom = effluentAmount(a.material);
						a.top = bSolvent(a.material);
						next(a, PHASE_SETTLE);
					}
				}
				else
					noPower = true;
			}
		}
		else if(a.phase == PHASE_SETTLE)
		{
			if(++a.ticks >= SETTLE_TICKS)
				next(a, PHASE_DRAIN);
		}
		else
		{
			// the loaded line takes this batch's solvent only if it holds nothing of another material
			int[] moved = loaded.getFluidAmount() > 0 && loadedMaterial != a.material ? new int[]{0, 0}
					: drain(a, effluent, effluentOf(a.material), loaded, solventOf(a.material));
			if(moved != null && moved[1] > 0)
				loadedMaterial = a.material;
			if(moved == null)
				noPower = true;
			else
			{
				flowEffluent = moved[0] > 0;
				flowLoaded = moved[1] > 0;
				full |= moved[0] + moved[1] == 0;
			}
		}

		// Stage 2: mixer B feeds settler B with the loaded solvent and stripping solution
		Settler b = settlerB;
		if(b.phase == PHASE_FILL)
		{
			int needSol, needAq;
			if(b.bottom == 0 && b.top == 0 && loaded.getFluidAmount() > 0)
				b.material = loadedMaterial;
			needSol = Math.min(B_SOLVENT_RATE, bSolvent(b.material) - b.top);
			needAq = Math.min(B_AQUEOUS_RATE, bAqueous(b.material) - b.bottom);
			if(loadedMaterial == b.material && loaded.getFluidAmount() >= needSol && stripping.getFluidAmount() >= needAq)
			{
				if(energy.use(MIXER_ENERGY))
				{
					loaded.drainInternal(needSol, true);
					stripping.drainInternal(needAq, true);
					b.top += needSol;
					b.bottom += needAq;
					mixingB = true;
					if(b.top >= bSolvent(b.material) && b.bottom >= bAqueous(b.material))
					{
						// The solvent lost by the batch (carried away in the water, evaporated); for the cresol what is over it is water
						if(b.material == MAT_CRESOL)
							b.top += b.bottom - purifiedAmount(b.material);
						else
							b.top -= solventLoss(b.material);
						b.bottom = purifiedAmount(b.material);
						next(b, PHASE_SETTLE);
					}
				}
				else
					noPower = true;
			}
		}
		else if(b.phase == PHASE_SETTLE)
		{
			if(++b.ticks >= SETTLE_TICKS)
				next(b, PHASE_DRAIN);
		}
		else
		{
			int[] moved = drain(b, purified, purifiedOf(b.material), b.material == MAT_CRESOL ? null : solvent, solventOf(b.material));
			if(moved == null)
				noPower = true;
			else
			{
				flowPurified = moved[0] > 0;
				flowClean = moved[1] > 0;
				full |= moved[0] + moved[1] == 0;
			}
		}

		if(pumping() || a.phase == PHASE_SETTLE || b.phase == PHASE_SETTLE)
			state = STATE_RUNNING;
		else if(noPower)
			state = STATE_NO_POWER;
		else if(full)
			state = STATE_OUTPUT_FULL;
		else
			state = STATE_NO_INPUT;
		if(state != before || pumping())
			markDirty();
		syncWindows();
	}

	/** The windows show the settlers' layers: send them when they change visibly (levels in 1/64, settling in 1/32). */
	void syncWindows()
	{
		int key = (moving() * 8 + state) * 2 + (energy.getEnergyStored() > 0 ? 1 : 0);
		for(Settler s : new Settler[]{settlerA, settlerB})
			key = key * 31 + s.phase * 1000003 + s.top * 64 / SETTLER_CAPACITY * 1009 + s.bottom * 64 / SETTLER_CAPACITY * 101 + s.ticks * 32 / SETTLE_TICKS;
		if(key != sentWindows)
		{
			sentWindows = key;
			IBlockState st = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, st, st, 2);
		}
	}

	/** Bits: MOVE_MIXER_A, MOVE_MIXER_B, MOVE_LOADED, MOVE_CLEAN, MOVE_EFFLUENT, MOVE_PURIFIED. */
	int moving()
	{
		return (mixingA ? MOVE_MIXER_A : 0) | (mixingB ? MOVE_MIXER_B : 0) | (flowLoaded ? MOVE_LOADED : 0) | (flowClean ? MOVE_CLEAN : 0)
				| (flowEffluent ? MOVE_EFFLUENT : 0) | (flowPurified ? MOVE_PURIFIED : 0);
	}

	/** Fluid really moving: a settler waiting with its outlets full is not pumping. */
	boolean pumping()
	{
		return mixingA || mixingB || flowLoaded || flowClean || flowEffluent || flowPurified;
	}

	/** The exhaust stack's mouth, in reference blocks from the master block's corner (separacao-definitivo, 17/12/2026). */
	static final double STACK_X = 1.0, STACK_Y = 4.85, STACK_Z = 1.125;

	/** A faint vapour from the stack while a settler settles (client). */
	void steam()
	{
		java.util.Random r = world.rand;
		if(clientSettlerA[0] != PHASE_SETTLE && clientSettlerB[0] != PHASE_SETTLE || r.nextInt(10) != 0)
			return;
		int turns = immersiveatomic.common.multiblock.MultiblockChemicalSeparator.turns(getFacing());
		int[] ex = ChemicalSeparatorStructure.rotate(1, 0, turns, isMirrored()), ez = ChemicalSeparatorStructure.rotate(0, 1, turns, isMirrored());
		double u = STACK_X - .5 + (r.nextDouble() - .5) * .15, v = STACK_Z - .5 + (r.nextDouble() - .5) * .15;
		world.spawnParticle(net.minecraft.util.EnumParticleTypes.CLOUD, pos.getX() + .5 + ex[0] * u + ez[0] * v, pos.getY() + STACK_Y,
				pos.getZ() + .5 + ex[1] * u + ez[1] * v, 0, .015 + r.nextDouble() * .015, 0);
	}

	static int[] settlerArray(Settler s)
	{
		return new int[]{s.phase, s.ticks, s.top, s.bottom, s.material};
	}

	void next(Settler s, int phase)
	{
		s.phase = phase;
		s.ticks = 0;
	}

	/**
	 * Draining a settled basin: the bottom layer to its tank, the top layer to its line, both at once as far as they
	 * have room (a top layer without a line, null, is thrown away). Returns {bottom moved, top moved}, or null without power. Empty, the basin fills again.
	 */
	int[] drain(Settler s, FluidTank bottomTo, Fluid bottomFluid, FluidTank topTo, Fluid topFluid)
	{
		if(!energy.use(PUMP_ENERGY))
			return null;
		int down = s.bottom > 0 ? bottomTo.fillInternal(new FluidStack(bottomFluid, Math.min(DRAIN_PER_TICK, s.bottom)), true) : 0;
		int up = topTo == null ? Math.min(DRAIN_PER_TICK, s.top) : s.top > 0 ? topTo.fillInternal(new FluidStack(topFluid, Math.min(DRAIN_PER_TICK, s.top)), true) : 0;
		s.bottom -= down;
		s.top -= up;
		if(s.total() == 0)
			next(s, PHASE_FILL);
		return new int[]{down, up};
	}

	// ---------- containers and ports ----------
	/** Bucket slots, like IE's: full containers are emptied into the input tanks, empty ones are filled from the output tanks. */
	void handleContainers()
	{
		emptyInto(SLOT_CRUDE_IN, SLOT_CRUDE_OUT, crude);
		emptyInto(SLOT_STRIPPING_IN, SLOT_STRIPPING_OUT, stripping);
		fillFrom(SLOT_EFFLUENT_IN, SLOT_EFFLUENT_OUT, effluent);
		fillFrom(SLOT_PURIFIED_IN, SLOT_PURIFIED_OUT, purified);
	}

	void emptyInto(int in, int out, FluidTank tank)
	{
		ItemStack s = inventory.getStackInSlot(in);
		if(s.isEmpty())
			return;
		FluidActionResult r = FluidUtil.tryEmptyContainer(ItemHandlerHelper.copyStackWithSize(s, 1), tank, Integer.MAX_VALUE, null, false);
		if(r.isSuccess() && canOutput(out, r.getResult()))
		{
			r = FluidUtil.tryEmptyContainer(ItemHandlerHelper.copyStackWithSize(s, 1), tank, Integer.MAX_VALUE, null, true);
			output(out, r.getResult());
			s.shrink(1);
			inventory.setStackInSlot(in, s);
		}
	}

	void fillFrom(int in, int out, FluidTank tank)
	{
		ItemStack s = inventory.getStackInSlot(in);
		if(s.isEmpty() || tank.getFluidAmount() <= 0)
			return;
		FluidActionResult r = FluidUtil.tryFillContainer(ItemHandlerHelper.copyStackWithSize(s, 1), tank, Integer.MAX_VALUE, null, false);
		if(r.isSuccess() && canOutput(out, r.getResult()))
		{
			r = FluidUtil.tryFillContainer(ItemHandlerHelper.copyStackWithSize(s, 1), tank, Integer.MAX_VALUE, null, true);
			output(out, r.getResult());
			s.shrink(1);
			inventory.setStackInSlot(in, s);
		}
	}

	boolean canOutput(int slot, ItemStack stack)
	{
		ItemStack o = inventory.getStackInSlot(slot);
		return stack.isEmpty() || o.isEmpty() || ItemHandlerHelper.canItemStacksStack(o, stack) && o.getCount() + stack.getCount() <= o.getMaxStackSize();
	}

	void output(int slot, ItemStack stack)
	{
		if(stack.isEmpty())
			return;
		ItemStack o = inventory.getStackInSlot(slot);
		if(o.isEmpty())
			inventory.setStackInSlot(slot, stack.copy());
		else
		{
			o = o.copy();
			o.grow(stack.getCount());
			inventory.setStackInSlot(slot, o);
		}
	}

	/** An output port empties its tank into whatever accepts fluid on its face. */
	void pushOutput()
	{
		TileChemicalSeparator m = getMaster();
		EnumFacing face = portWorldFace();
		FluidTank tank = m == null ? null : portTank(m);
		if(tank == null || face == null || tank.getFluidAmount() <= 0)
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null || !out.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite()))
			return;
		IFluidHandler target = out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		FluidStack offer = tank.drainInternal(PUSH_PER_TICK, false);
		int taken = offer == null ? 0 : target.fill(offer, true);
		if(taken > 0)
			tank.drainInternal(taken, true);
	}

	public void toggleRedstone()
	{
		redstoneInverted = !redstoneInverted;
		markDirty();
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		if(getPort() != ChemicalSeparatorStructure.PORT_REDSTONE)
			return false;
		TileChemicalSeparator m = getMaster();
		if(m == null)
			return false;
		if(!world.isRemote)
		{
			m.toggleRedstone();
			player.sendStatusMessage(new TextComponentTranslation(m.redstoneInverted ? "chat.immersiveatomic.redstone.inverted" : "chat.immersiveatomic.redstone.normal"), false);
		}
		return true;
	}

	/** The containers in the bucket slots drop; fluids and energy are lost. */
	public void dropContents()
	{
		for(int i = 0; i < SLOTS; i++)
		{
			ItemStack s = inventory.getStackInSlot(i);
			if(!s.isEmpty())
				Block.spawnAsEntity(world, pos, s.copy());
			inventory.setStackInSlot(i, ItemStack.EMPTY);
		}
	}

	// ---------- for the interface ----------
	public IItemHandler getInventory()
	{
		return inventory;
	}

	/**
	 * Everything the interface shows, as small ints (window properties): the six tanks, energy, state, redstone mode,
	 * both settlers (phase, ticks, top, bottom), and what moved this tick (bits: mixer A, mixer B, loaded line, clean line,
	 * effluent outlet, purified outlet), then the materials.
	 */
	public int[] guiValues()
	{
		return new int[]{crude.getFluidAmount(), stripping.getFluidAmount(), solvent.getFluidAmount(), effluent.getFluidAmount(),
				purified.getFluidAmount(), loaded.getFluidAmount(), energy.getEnergyStored(), state, redstoneInverted ? 1 : 0,
				settlerA.phase, settlerA.ticks, settlerA.top, settlerA.bottom, settlerB.phase, settlerB.ticks, settlerB.top, settlerB.bottom,
				moving(), materialIn(crude, TileChemicalSeparator::crudeOf), materialIn(effluent, TileChemicalSeparator::effluentOf),
				materialIn(purified, TileChemicalSeparator::purifiedOf), settlerA.material, settlerB.material,
				materialIn(stripping, TileChemicalSeparator::strippingOf), materialIn(solvent, TileChemicalSeparator::solventOf)};
	}

	// ---------- saving and syncing ----------
	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		readPart(nbt);
		originalState = nbt.hasKey("originalState") ? Block.getStateById(nbt.getInteger("originalState")) : null;
		originalNbt = nbt.hasKey("originalNbt") ? nbt.getCompoundTag("originalNbt") : null;
		if(nbt.hasKey("machine"))
		{
			NBTTagCompound m = nbt.getCompoundTag("machine");
			NBTTagCompound inv = m.getCompoundTag("inventory");
			inv.setInteger("Size", SLOTS);
			inventory.deserializeNBT(inv);
			crude.readFromNBT(m.getCompoundTag("crude"));
			stripping.readFromNBT(m.getCompoundTag("stripping"));
			solvent.readFromNBT(m.getCompoundTag("solvent"));
			effluent.readFromNBT(m.getCompoundTag("effluent"));
			purified.readFromNBT(m.getCompoundTag("purified"));
			loaded.readFromNBT(m.getCompoundTag("loaded"));
			loadedMaterial = m.getInteger("loadedMaterial");
			settlerA.read(m.getCompoundTag("settlerA"));
			settlerB.read(m.getCompoundTag("settlerB"));
			energy.set(m.getInteger("energy"));
			state = m.getInteger("state");
			redstoneInverted = m.getBoolean("redstoneInverted");
		}
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		writePart(nbt);
		if(originalState != null)
			nbt.setInteger("originalState", Block.getStateId(originalState));
		if(originalNbt != null)
			nbt.setTag("originalNbt", originalNbt);
		if(isMaster())
		{
			NBTTagCompound m = new NBTTagCompound();
			m.setTag("inventory", inventory.serializeNBT());
			m.setTag("crude", crude.writeToNBT(new NBTTagCompound()));
			m.setTag("stripping", stripping.writeToNBT(new NBTTagCompound()));
			m.setTag("solvent", solvent.writeToNBT(new NBTTagCompound()));
			m.setTag("effluent", effluent.writeToNBT(new NBTTagCompound()));
			m.setTag("purified", purified.writeToNBT(new NBTTagCompound()));
			m.setTag("loaded", loaded.writeToNBT(new NBTTagCompound()));
			m.setInteger("loadedMaterial", loadedMaterial);
			m.setTag("settlerA", settlerA.write());
			m.setTag("settlerB", settlerB.write());
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("state", state);
			m.setBoolean("redstoneInverted", redstoneInverted);
			nbt.setTag("machine", m);
		}
		return nbt;
	}

	/** The client needs the part (which block of the structure, how it is turned) and, on the master, the settlers. */
	@Override
	public NBTTagCompound getUpdateTag()
	{
		NBTTagCompound nbt = super.writeToNBT(new NBTTagCompound());
		writeClient(nbt);
		return nbt;
	}

	@Override
	public void handleUpdateTag(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		readClient(nbt);
	}

	@Override
	public SPacketUpdateTileEntity getUpdatePacket()
	{
		NBTTagCompound nbt = new NBTTagCompound();
		writeClient(nbt);
		return new SPacketUpdateTileEntity(pos, 0, nbt);
	}

	@Override
	public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt)
	{
		int ox = dx, oy = dy, oz = dz;
		EnumFacing of = facing;
		boolean om = mirrored;
		readClient(pkt.getNbtCompound());
		if(ox != dx || oy != dy || oz != dz || of != facing || om != mirrored)
			world.markBlockRangeForRenderUpdate(pos, pos);
	}

	void writeClient(NBTTagCompound nbt)
	{
		writePart(nbt);
		if(isMaster())
		{
			nbt.setIntArray("settlerA", settlerArray(settlerA));
			nbt.setIntArray("settlerB", settlerArray(settlerB));
			nbt.setInteger("moving", moving());
			nbt.setInteger("state", state);
			nbt.setBoolean("powered", energy.getEnergyStored() > 0);
		}
	}

	void readClient(NBTTagCompound nbt)
	{
		readPart(nbt);
		if(nbt.getIntArray("settlerA").length == 5)
			clientSettlerA = nbt.getIntArray("settlerA");
		if(nbt.getIntArray("settlerB").length == 5)
			clientSettlerB = nbt.getIntArray("settlerB");
		clientMoving = nbt.getInteger("moving");
		clientState = nbt.getInteger("state");
		clientPowered = nbt.getBoolean("powered");
	}

	// ---------- client: sound ----------
	/** What runs this part's sound (bits of moving()), or 0 when it has none. */
	int soundBits()
	{
		for(int[] p : SOUND_PARTS)
			if(p[0] == dx && p[1] == dy && p[2] == dz)
				return p[3];
		return 0;
	}

	/** IE's looping tile sound asks this every 2 s and ends the loop when it is false. */
	@Override
	public boolean shoudlPlaySound(String name)
	{
		return sound != null && sound.shouldPlay(this, name);
	}

	void stopSound()
	{
		if(world != null && world.isRemote && sound != null)
			sound.stop(this);
	}

	/** Stop the loops when the structure comes apart or the chunk unloads. */
	@Override
	public void invalidate()
	{
		super.invalidate();
		stopSound();
	}

	@Override
	public void onChunkUnload()
	{
		super.onChunkUnload();
		stopSound();
	}

	/** The master draws the whole unit, 7 blocks long. */
	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		return isMaster() ? new AxisAlignedBB(pos.add(-5, 0, -5), pos.add(6, 6, 6)) : super.getRenderBoundingBox();
	}
}
