package immersiveatomic.common.block;

import immersiveatomic.common.MachineSettings;

import immersiveatomic.common.INSounds;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.INContent;
import immersiveatomic.common.INRawMaterials;
import immersiveatomic.common.INAssembly;
import net.minecraftforge.fluids.Fluid;
import net.minecraft.item.Item;
import immersiveatomic.common.multiblock.MultiblockPrecipitationUnit;
import immersiveatomic.common.multiblock.PrecipitationUnitStructure;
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
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * One part of a formed Precipitation Unit: which template block it replaced and how the structure is turned.
 * The master part also holds the machine; the port parts hand their capability, on their own face only, to the
 * master (see {@link PrecipitationUnitStructure#PORTS}).
 *
 * Batches, in three steps. 1 fill: the solution port (or a bucket) fills the agitated tank straight, one batch.
 * 2 precipitate: the precipitating agent is dosed (it waits in its slot until the tank is full) and the agitator mixes;
 * the uranium comes out of the solution as a solid. 3 dewater: the slurry drops from the conical bottom into the screw,
 * which carries the solid up to the discharge head (wet concentrate, item) while the liquid runs back down and leaves
 * as precipitation liquor (back to stripping solution in IE's Mixer, 16/12/2026). Without power the batch waits where it is; a redstone signal stops it (the hammer inverts that).
 */
public class TilePrecipitationUnit extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	/** The structure, from PrecipitationUnitStructure and MultiblockPrecipitationUnit (TileMachinePart). */
	static final Layout LAYOUT = new Layout()
	{
		@Override public char get(int dx, int dy, int dz) { return PrecipitationUnitStructure.get(dx, dy, dz); }
		@Override public int portAt(int dx, int dy, int dz) { return PrecipitationUnitStructure.portAt(dx, dy, dz); }
		@Override public int[] portFace(int dx, int dy, int dz) { return PrecipitationUnitStructure.portFace(dx, dy, dz); }
		@Override public int[] rotate(int dx, int dz, int turns, boolean mirror) { return PrecipitationUnitStructure.rotate(dx, dz, turns, mirror); }
		@Override public int turns(EnumFacing facing) { return MultiblockPrecipitationUnit.turns(facing); }
		@Override public BlockPos toWorld(BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz) { return MultiblockPrecipitationUnit.toWorld(trigger, facing, mirror, dx, dy, dz); }
		@Override public ItemStack stackFor(char c) { return MultiblockPrecipitationUnit.stackFor(c); }
		@Override public int[] master() { return new int[]{PrecipitationUnitStructure.MASTER_DX, PrecipitationUnitStructure.MASTER_DY, PrecipitationUnitStructure.MASTER_DZ}; }
	};

	@Override
	protected Layout layout()
	{
		return LAYOUT;
	}

	public TilePrecipitationUnit getMaster()
	{
		return (TilePrecipitationUnit)master();
	}

	// Line 1 rebalance (16/12/2026): an 8000 mB batch in the agitated vessel, fed from a 16000 mB storage tank; 4 agents
	// (boron: none), 6000 mB of liquid out, 2 min a batch.
	public static final int BATCH_SOLUTION = 8000, AGENT_PER_BATCH = 4, CONCENTRATE_PER_BATCH = 8, EFFLUENT_PER_BATCH = 6000;
	public static final int STORAGE_CAPACITY = 16000, FEED_PER_TICK = 100;
	/**
	 * The materials it precipitates (15/11/2026, line 3's raw materials in the nuclear scale): the uranium's purified solution
	 * into the wet concentrate, the purified zirconium solution and the hafnium solution into their precipitates, the
	 * boric acid solution into boric acid crystals (crystallised as it cools). One batch is one material: the tank only
	 * takes another once it is empty. The effluent is the same chemical effluent for all (provisional amounts).
	 */
	public static final int MAT_URANIUM = 0, MAT_ZIRCONIUM = 1, MAT_HAFNIUM = 2, MAT_BORON = 3, MAT_SILICA = 4, MATERIALS = 5;
	/** Per batch, in MAT_* order (20/12/2026); the hafnium needs four batches of the separation to fill one; silica (15/11/2026): the fluorosilicic acid neutralised, the pure silica settles (6 make one silicon). */
	public static final int[] PRODUCT_PER_BATCH = {CONCENTRATE_PER_BATCH, 3, 4, 6, 6};

	/** The boric acid crystallises as the solution cools: no agent. */
	public static int agentFor(int material)
	{
		return material == MAT_BORON ? 0 : AGENT_PER_BATCH;
	}

	/** The solution of a material. */
	public static Fluid solutionOf(int material)
	{
		switch(material)
		{
			case MAT_ZIRCONIUM: return INRawMaterials.fluidZirconiumSolutionPurified;
			case MAT_HAFNIUM: return INRawMaterials.fluidHafniumSolution;
			case MAT_BORON: return INRawMaterials.fluidBoricAcidSolution;
			case MAT_SILICA: return INRawMaterials.fluidFluorosilicicAcid;
			default: return INContent.fluidPurifiedSolution;
		}
	}

	/** What a batch of a material gives. */
	public static ItemStack productOf(int material)
	{
		int m = material < 0 || material >= MATERIALS ? MAT_URANIUM : material;
		Item i = m == MAT_ZIRCONIUM ? INRawMaterials.itemZirconiumPrecipitate : m == MAT_HAFNIUM ? INRawMaterials.itemHafniumPrecipitate
				: m == MAT_BORON ? INRawMaterials.itemBoricAcid : m == MAT_SILICA ? INAssembly.itemSilica : INContent.itemWetConcentrate;
		return new ItemStack(i, PRODUCT_PER_BATCH[m]);
	}

	/**
	 * The liquid a batch leaves (16/12/2026): uranium and hafnium came through the stripping solution, so their liquid is
	 * the precipitation liquor (back to stripping solution in IE's Mixer); zirconium, boron and silica never met it and
	 * leave chemical effluent, or the liquor would make stripping solution out of nothing.
	 */
	public static Fluid outputOf(int material)
	{
		return material == MAT_URANIUM || material == MAT_HAFNIUM ? INContent.fluidPrecipitationLiquor : INContent.fluidEffluent;
	}

	/** The material of a solution, or -1 for anything else. */
	public static int materialOf(Fluid f)
	{
		for(int m = 0; m < MATERIALS; m++)
			if(f != null && f == solutionOf(m))
				return m;
		return -1;
	}
	/** Room for a whole batch's effluent and some more, like the Metal Extractor's depleted effluent tank. */
	/** Base numbers, scaled by the config's energy and time modifiers (configure, called by MachineSettings). */
	static final int BASE_PRECIPITATE_ENERGY = 32, BASE_DEWATER_ENERGY = 16, BASE_PRECIPITATE_TICKS = 1600, BASE_DEWATER_TICKS = 800, BASE_ENERGY_CAPACITY = 32000;
	public static int PRECIPITATE_ENERGY = BASE_PRECIPITATE_ENERGY, DEWATER_ENERGY = BASE_DEWATER_ENERGY, PRECIPITATE_TICKS = BASE_PRECIPITATE_TICKS, DEWATER_TICKS = BASE_DEWATER_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;

	public static void configure(double energy, double time)
	{
		PRECIPITATE_ENERGY = MachineSettings.energy(BASE_PRECIPITATE_ENERGY, energy);
		DEWATER_ENERGY = MachineSettings.energy(BASE_DEWATER_ENERGY, energy);
		PRECIPITATE_TICKS = MachineSettings.time(BASE_PRECIPITATE_TICKS, time);
		DEWATER_TICKS = MachineSettings.time(BASE_DEWATER_TICKS, time);
		ENERGY_CAPACITY = MachineSettings.capacity(BASE_ENERGY_CAPACITY, energy);
	}

	public static final int EFFLUENT_CAPACITY = 16000;
	public static final int PUSH_PER_TICK = 100;
	public static final int PHASE_FILL = 0, PHASE_PRECIPITATE = 1, PHASE_DEWATER = 2;
	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5;
	public static final int SLOT_AGENT = 0, SLOT_CONCENTRATE = 1, SLOT_SOLUTION_IN = 2, SLOT_SOLUTION_OUT = 3, SLOT_EFFLUENT_IN = 4, SLOT_EFFLUENT_OUT = 5,
			SLOTS = 6;

	/** The block this part replaced, put back on disassembly. */

	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			switch(slot)
			{
				case SLOT_AGENT:
					return stack.getItem() == INContent.itemPrecipitatingAgent;
				case SLOT_SOLUTION_IN:
					FluidStack in = FluidUtil.getFluidContained(stack);
					return in != null && materialOf(in.getFluid()) >= 0;
				case SLOT_EFFLUENT_IN:
					FluidStack held = FluidUtil.getFluidContained(stack);
					return FluidUtil.getFluidHandler(stack) != null && (held == null || held.getFluid() == INContent.fluidPrecipitationLiquor || held.getFluid() == INContent.fluidEffluent);
				default:
					// outputs only take what the machine puts there
					return false;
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
	/** The input tank, the one the interface shows: the solution port fills it and each batch takes its solution from it. */
	final FluidTank storage = new FluidTank(STORAGE_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack f)
		{
			return f != null && materialOf(f.getFluid()) >= 0;
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	/** The batch inside the agitated vessel, seen only on the model: the interface shows just the input and output tanks. */
	final FluidTank mixer = new FluidTank(BATCH_SOLUTION)
	{
		@Override
		public boolean canFillFluidType(FluidStack f)
		{
			return f != null && materialOf(f.getFluid()) >= 0;
		}

		@Override
		public int fill(FluidStack resource, boolean doFill)
		{
			return phase == PHASE_FILL ? super.fill(resource, doFill) : 0;
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final FluidTank effluent = new FluidTank(EFFLUENT_CAPACITY)
	{
		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	int phase = PHASE_FILL, phaseTicks;
	int state = STATE_IDLE;
	/** The material of the batch in the tank (MAT_*). */
	int material = MAT_URANIUM;
	/** What happened this tick, for the state. */
	boolean progressed, noPower, outputFull, noInput;
	boolean redstoneInverted;
	int sentPhase = -1, sentMixer = -1;
	boolean sentRunning, sentPowered;

	// ---------- client ----------
	public int clientPhase = PHASE_FILL, clientPhaseTicks, clientMixer, clientMaterial;
	public boolean clientRunning, clientPowered;   // powered: the panel's red LED
	/**
	 * The moving parts: their turn in degrees and speed (0 stopped .. 1 full), easing up and down; the level shown, easing.
	 * The agitator while the batch precipitates, the thickener's rake while the machine runs, the drum filter while it
	 * dewaters.
	 */
	public float rotorAngle, rotorSpeed, rakeAngle, rakeSpeed, drumAngle, drumSpeed, shownLevel, shownAt;
	/** Full speeds, as in the model's animation: agitator 30 rpm, rake one turn in 8 s, drum one turn in 16 s. */
	public static final float ROTOR_DEGREES_PER_TICK = 9, RAKE_DEGREES_PER_TICK = 2.25F, DRUM_DEGREES_PER_TICK = 1.125F;
	/**
	 * Where each sound comes from (sons_precipitacao_v3.py): the agitator's motor on the tank's lid, the filtrate pump
	 * beside the drum filter, the drum filter (the rake is silent).
	 */
	static final int AGITATOR_DX = -2, AGITATOR_DY = 5, AGITATOR_DZ = -6, PUMP_DX = 0, PUMP_DY = 0, PUMP_DZ = -1, DRUM_DX = -2, DRUM_DY = 0, DRUM_DZ = 0;
	/** The loops come in as the starts end (3.0 s, 3.0 s, 3.4 s; sons_precipitacao_v3.py). */
	static final int AGITATOR_LOOP_DELAY = 59, PUMP_LOOP_DELAY = 61, DRUM_LOOP_DELAY = 68;
	/** How long the pump runs at the start of the dewatering, drawing the liquor off the drum filter. */
	static final int PUMP_TICKS = 160;
	/** Drawn while formed and not working (standby: panel, controls), RF per tick. */
	public static final int IDLE_ENERGY = 1;
	final LoopSound agitator = new LoopSound(() -> INSounds.soundPuAgitatorStart, () -> INSounds.soundPuAgitatorLoop, () -> INSounds.soundPuAgitatorStop,
			AGITATOR_LOOP_DELAY);
	final LoopSound pump = new LoopSound(() -> INSounds.soundPuPumpStart, () -> INSounds.soundPuPumpLoop, () -> INSounds.soundPuPumpStop,
			PUMP_LOOP_DELAY);
	final LoopSound drum = new LoopSound(() -> INSounds.soundPuDrumStart, () -> INSounds.soundPuDrumLoop, () -> INSounds.soundPuDrumStop,
			DRUM_LOOP_DELAY);

	public TilePrecipitationUnit()
	{
		mixer.setCanDrain(false);
		storage.setCanDrain(false);
		effluent.setCanFill(false);
		effluent.setCanDrain(true);
	}


	/** An item port: the agent port only takes the agent in, the concentrate port only gives the concentrate out. */
	class ItemPort implements IItemHandler
	{
		final int slot;
		final boolean in;

		ItemPort(int slot, boolean in)
		{
			this.slot = slot;
			this.in = in;
		}

		@Override
		public int getSlots()
		{
			return 1;
		}

		@Override
		public ItemStack getStackInSlot(int i)
		{
			return inventory.getStackInSlot(slot);
		}

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			return in ? inventory.insertItem(slot, stack, simulate) : stack;
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return in ? ItemStack.EMPTY : inventory.extractItem(slot, amount, simulate);
		}

		@Override
		public int getSlotLimit(int i)
		{
			return 64;
		}

		@Override
		public boolean isItemValid(int i, ItemStack stack)
		{
			return in && inventory.isItemValid(slot, stack);
		}
	}

	final ItemPort agentPort = new ItemPort(SLOT_AGENT, true), concentratePort = new ItemPort(SLOT_CONCENTRATE, false);

	@Override
	public String boundsName()
	{
		return "precipitation_unit";
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		boolean right;
		if(cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
			right = port == PrecipitationUnitStructure.PORT_SOLUTION || port == PrecipitationUnitStructure.PORT_EFFLUENT;
		else if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
			right = port == PrecipitationUnitStructure.PORT_AGENT || port == PrecipitationUnitStructure.PORT_CONCENTRATE;
		else if(cap == CapabilityEnergy.ENERGY)
			right = port == PrecipitationUnitStructure.PORT_ENERGY;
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
			TilePrecipitationUnit m = getMaster();
			if(m != null)
			{
				int port = getPort();
				if(cap == CapabilityEnergy.ENERGY)
					return CapabilityEnergy.ENERGY.cast(m.energy);
				if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
					return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(port == PrecipitationUnitStructure.PORT_AGENT ? m.agentPort : m.concentratePort);
				return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(port == PrecipitationUnitStructure.PORT_SOLUTION ? m.storage : m.effluent);
			}
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire): the master, the output ports and the animated parts stay
		if(TickRetire.idle(this, world.isRemote ? isMaster() || isAgitatorPart() || isPumpPart() || isDrumPart() : isMaster() || getPort() == PrecipitationUnitStructure.PORT_EFFLUENT || getPort() == PrecipitationUnitStructure.PORT_CONCENTRATE))
			return;
		if(world.isRemote)
		{
			if(isMaster())
				updateClient();
			TilePrecipitationUnit m = isAgitatorPart() || isPumpPart() || isDrumPart() ? getMaster() : null;
			if(isAgitatorPart())
				agitator.update(this, m != null && m.clientRunning && m.clientPhase == PHASE_PRECIPITATE);
			else if(isPumpPart())   // the pump draws the liquor off as the dewatering starts
				pump.update(this, m != null && m.clientRunning && m.clientPhase == PHASE_DEWATER && m.clientPhaseTicks < PUMP_TICKS);
			else if(isDrumPart())
				drum.update(this, m != null && m.clientRunning && m.clientPhase == PHASE_DEWATER);
			return;
		}
		int port = getPort();
		if(port == PrecipitationUnitStructure.PORT_EFFLUENT)
			pushEffluent();
		else if(port == PrecipitationUnitStructure.PORT_CONCENTRATE && world.getTotalWorldTime() % 8 == 0)
			pushConcentrate();
		if(isMaster())
		{
			handleContainers();
			process();
			sync();
		}
	}

	// ---------- the batch ----------
	void process()
	{
		int before = state;
		progressed = noPower = outputFull = noInput = false;
		if(world.isBlockPowered(getTriggerPos()) != redstoneInverted)
		{
			state = STATE_DISABLED;
			energy.use(IDLE_ENERGY);
			if(state != before)
				markDirty();
			return;
		}
		switch(phase)
		{
			case PHASE_FILL:
				fill();
				break;
			case PHASE_PRECIPITATE:
				if(step(PRECIPITATE_ENERGY, PRECIPITATE_TICKS))
					next(PHASE_DEWATER);
				break;
			case PHASE_DEWATER:
				dewater();
				break;
		}
		if(progressed)
			state = STATE_RUNNING;
		else if(noPower)
			state = STATE_NO_POWER;
		else if(outputFull)
			state = STATE_OUTPUT_FULL;
		else if(noInput)
			state = STATE_NO_INPUT;
		else
			state = STATE_IDLE;
		if(state != STATE_RUNNING)
			energy.use(IDLE_ENERGY);   // standby
		if(state != before)
			markDirty();
	}

	/**
	 * A batch only starts with all its solution in the input tank and its agent in the slot; the solution then runs into
	 * the vessel, the agent is dosed and the precipitation starts.
	 */
	void fill()
	{
		FluidStack next = storage.getFluid();
		if(mixer.getFluidAmount() == 0 && (next == null || next.amount < BATCH_SOLUTION
				|| inventory.getStackInSlot(SLOT_AGENT).getCount() < agentFor(materialOf(next.getFluid()))))
		{
			noInput = true;
			return;
		}
		int before = mixer.getFluidAmount();
		if(next != null && mixer.getFluidAmount() < BATCH_SOLUTION && (mixer.getFluid() == null || mixer.getFluid().isFluidEqual(next)))
			mixer.fillInternal(storage.drainInternal(Math.min(FEED_PER_TICK, BATCH_SOLUTION - mixer.getFluidAmount()), true), true);
		if(mixer.getFluidAmount() < BATCH_SOLUTION)
		{
			progressed = mixer.getFluidAmount() > before;
			noInput = !progressed;
			return;
		}
		int batch = Math.max(MAT_URANIUM, materialOf(mixer.getFluid() == null ? null : mixer.getFluid().getFluid()));
		if(inventory.getStackInSlot(SLOT_AGENT).getCount() < agentFor(batch))
		{
			noInput = true;
			return;
		}
		material = batch;
		inventory.extractItem(SLOT_AGENT, agentFor(batch), false);
		next(PHASE_PRECIPITATE);
		progressed = true;
	}

	/**
	 * The screw empties the tank evenly over the step: the liquid share goes to the effluent tank as it drains, the
	 * concentrate comes out of the discharge head at the end. It only starts with room for the whole batch's output.
	 */
	void dewater()
	{
		// one output tank for two liquids: a batch waits until the other one has drained out
		if(phaseTicks == 0 && (effluent.getCapacity() - effluent.getFluidAmount() < EFFLUENT_PER_BATCH
				|| effluent.getFluid() != null && effluent.getFluid().getFluid() != outputOf(material)
				|| !canOutput(SLOT_CONCENTRATE, productOf(material))))
		{
			outputFull = true;
			return;
		}
		if(!step(DEWATER_ENERGY, DEWATER_TICKS))
		{
			if(progressed)
				moveDewatered(phaseTicks);
			return;
		}
		moveDewatered(DEWATER_TICKS);
		output(SLOT_CONCENTRATE, productOf(material));
		mixer.setFluid(null);
		next(PHASE_FILL);
	}

	/** Brings the tank and the effluent to where they should be after {@code ticks} of the screw. */
	void moveDewatered(int ticks)
	{
		int left = BATCH_SOLUTION - BATCH_SOLUTION * ticks / DEWATER_TICKS;
		int drained = mixer.getFluidAmount() - left;
		if(drained > 0)
			mixer.drainInternal(drained, true);
		int out = EFFLUENT_PER_BATCH * ticks / DEWATER_TICKS - EFFLUENT_PER_BATCH * (ticks - 1) / DEWATER_TICKS;
		if(out > 0)
			effluent.fillInternal(new FluidStack(outputOf(material), out), true);
	}

	/** One tick of a timed step, if there is power for it; true when the step is done. */
	boolean step(int energyPerTick, int ticks)
	{
		if(!energy.use(energyPerTick))
		{
			noPower = true;
			return false;
		}
		progressed = true;
		phaseTicks++;
		markDirty();
		return phaseTicks >= ticks;
	}

	void next(int phase)
	{
		this.phase = phase;
		phaseTicks = 0;
		markDirty();
	}

	// ---------- containers and ports ----------
	/** Bucket slots, like IE's: solution containers are emptied into the tank (while it fills), empty ones take the effluent. */
	void handleContainers()
	{
		ItemStack in = inventory.getStackInSlot(SLOT_SOLUTION_IN);
		if(!in.isEmpty())
		{
			FluidActionResult r = FluidUtil.tryEmptyContainer(ItemHandlerHelper.copyStackWithSize(in, 1), storage, Integer.MAX_VALUE, null, false);
			if(r.isSuccess() && canOutput(SLOT_SOLUTION_OUT, r.getResult()))
			{
				r = FluidUtil.tryEmptyContainer(ItemHandlerHelper.copyStackWithSize(in, 1), storage, Integer.MAX_VALUE, null, true);
				output(SLOT_SOLUTION_OUT, r.getResult());
				in.shrink(1);
				inventory.setStackInSlot(SLOT_SOLUTION_IN, in);
			}
		}
		in = inventory.getStackInSlot(SLOT_EFFLUENT_IN);
		if(!in.isEmpty() && effluent.getFluidAmount() > 0)
		{
			FluidActionResult r = FluidUtil.tryFillContainer(ItemHandlerHelper.copyStackWithSize(in, 1), effluent, Integer.MAX_VALUE, null, false);
			if(r.isSuccess() && canOutput(SLOT_EFFLUENT_OUT, r.getResult()))
			{
				r = FluidUtil.tryFillContainer(ItemHandlerHelper.copyStackWithSize(in, 1), effluent, Integer.MAX_VALUE, null, true);
				output(SLOT_EFFLUENT_OUT, r.getResult());
				in.shrink(1);
				inventory.setStackInSlot(SLOT_EFFLUENT_IN, in);
			}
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

	/** The effluent port empties its tank into whatever accepts fluid on its face. */
	void pushEffluent()
	{
		TilePrecipitationUnit m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null || m.effluent.getFluidAmount() <= 0)
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null || !out.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite()))
			return;
		IFluidHandler target = out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		FluidStack offer = m.effluent.drainInternal(PUSH_PER_TICK, false);
		int taken = offer == null ? 0 : target.fill(offer, true);
		if(taken > 0)
			m.effluent.drainInternal(taken, true);
	}

	/** The concentrate port hands the concentrate to whatever takes items on its face (conveyor, hopper, chest). */
	void pushConcentrate()
	{
		TilePrecipitationUnit m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null || m.inventory.getStackInSlot(SLOT_CONCENTRATE).isEmpty())
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null || !out.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite()))
			return;
		IItemHandler target = out.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		ItemStack one = m.inventory.extractItem(SLOT_CONCENTRATE, 1, true);
		if(ItemHandlerHelper.insertItem(target, one, true).isEmpty())
			ItemHandlerHelper.insertItem(target, m.inventory.extractItem(SLOT_CONCENTRATE, 1, false), false);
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
		if(getPort() != PrecipitationUnitStructure.PORT_REDSTONE)
			return false;
		TilePrecipitationUnit m = getMaster();
		if(m == null)
			return false;
		if(!world.isRemote)
		{
			m.toggleRedstone();
			player.sendStatusMessage(new TextComponentTranslation(m.redstoneInverted ? "chat.immersiveatomic.redstone.inverted" : "chat.immersiveatomic.redstone.normal"), false);
		}
		return true;
	}

	/** The items in the slots drop; fluids and energy are lost. */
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

	/** input tank, output tank, energy, phase, phase ticks, state, redstone mode, material in the input tank, output is effluent. */
	public int[] guiValues()
	{
		return new int[]{storage.getFluidAmount(), effluent.getFluidAmount(), energy.getEnergyStored(), phase, phaseTicks, state,
				redstoneInverted ? 1 : 0, storage.getFluid() == null ? 0 : Math.max(0, materialOf(storage.getFluid().getFluid())), effluent.getFluid() != null && effluent.getFluid().getFluid() == INContent.fluidEffluent ? 1 : 0};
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
			mixer.readFromNBT(m.getCompoundTag("mixer"));
			storage.readFromNBT(m.getCompoundTag("storage"));
			effluent.readFromNBT(m.getCompoundTag("effluent"));
			energy.set(m.getInteger("energy"));
			phase = m.getInteger("phase");
			phaseTicks = m.getInteger("phaseTicks");
			state = m.getInteger("state");
			redstoneInverted = m.getBoolean("redstoneInverted");
			material = m.getInteger("material");   // absent in machines from before: 0, the uranium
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
			m.setTag("mixer", mixer.writeToNBT(new NBTTagCompound()));
			m.setTag("storage", storage.writeToNBT(new NBTTagCompound()));
			m.setTag("effluent", effluent.writeToNBT(new NBTTagCompound()));
			m.setInteger("material", material);
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("phase", phase);
			m.setInteger("phaseTicks", phaseTicks);
			m.setInteger("state", state);
			m.setBoolean("redstoneInverted", redstoneInverted);
			nbt.setTag("machine", m);
		}
		return nbt;
	}

	/** The client needs the part (which block of the structure, how it is turned) and, on the master, the batch's step. */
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
			nbt.setInteger("phase", phase);
			nbt.setInteger("phaseTicks", phaseTicks);
			nbt.setBoolean("running", state == STATE_RUNNING);
			nbt.setBoolean("powered", energy.getEnergyStored() > 0);
			nbt.setInteger("mixer", mixer.getFluidAmount());
			nbt.setInteger("material", shownMaterial());
		}
	}

	/** The material to show: the batch's once it runs; while it fills, the one coming in. */
	int shownMaterial()
	{
		int m = mixer.getFluid() == null ? -1 : materialOf(mixer.getFluid().getFluid());
		return phase == PHASE_FILL && m >= 0 ? m : material;
	}

	void readClient(NBTTagCompound nbt)
	{
		readPart(nbt);
		if(nbt.hasKey("phase"))
		{
			int p = nbt.getInteger("phase");
			// The client counts the ticks of a step itself; the server's count only corrects it on a new step or a drift
			if(p != clientPhase || Math.abs(nbt.getInteger("phaseTicks") - clientPhaseTicks) > 4)
				clientPhaseTicks = nbt.getInteger("phaseTicks");
			clientPhase = p;
			clientRunning = nbt.getBoolean("running");
			clientPowered = nbt.getBoolean("powered");
			clientMixer = nbt.getInteger("mixer");
			clientMaterial = nbt.getInteger("material");
		}
	}

	/**
	 * Sent when the step or the running change (the parts' sounds and the agitator follow them), the tank moves 100 mB
	 * or ends full or empty, and every 2 s during a timed step.
	 */
	void sync()
	{
		boolean running = state == STATE_RUNNING, powered = energy.getEnergyStored() > 0;
		int level = mixer.getFluidAmount();
		if(phase != sentPhase || running != sentRunning || powered != sentPowered || Math.abs(level - sentMixer) >= 100
				|| level != sentMixer && (level == 0 || level == BATCH_SOLUTION)
				|| world.getTotalWorldTime() % 40 == 0 && phase != PHASE_FILL && running)
		{
			sentPhase = phase;
			sentRunning = running;
			sentPowered = powered;
			sentMixer = level;
			IBlockState st = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, st, st, 2);
		}
	}

	/** Length of each timed step, in ticks (the fill goes by the liquid). */
	public static int phaseLength(int phase)
	{
		return phase == PHASE_PRECIPITATE ? PRECIPITATE_TICKS : phase == PHASE_DEWATER ? DEWATER_TICKS : 0;
	}

	/** How far the uranium has come out of the solution, 0..1 (all of it once the screw takes the slurry). */
	public static float precipitated(int phase, float ticks)
	{
		if(phase == PHASE_DEWATER)
			return 1;
		return phase == PHASE_PRECIPITATE ? Math.min(1, ticks / PRECIPITATE_TICKS) : 0;
	}

	/** Master, client side, every tick: the step's clock and the agitator, which spins up and down in about 2 s. */
	void updateClient()
	{
		if(clientRunning && clientPhaseTicks < phaseLength(clientPhase))
			clientPhaseTicks++;
		rotorSpeed = ease(rotorSpeed, clientRunning && clientPhase == PHASE_PRECIPITATE);
		rotorAngle = (rotorAngle + rotorSpeed * ROTOR_DEGREES_PER_TICK) % 360;
		rakeSpeed = ease(rakeSpeed, clientRunning && clientPhase == PHASE_DEWATER);   // only with pulp in the thickener
		rakeAngle = (rakeAngle + rakeSpeed * RAKE_DEGREES_PER_TICK) % 360;
		drumSpeed = ease(drumSpeed, clientRunning && clientPhase == PHASE_DEWATER);
		drumAngle = (drumAngle + drumSpeed * DRUM_DEGREES_PER_TICK) % 360;
	}

	/** One tick of spinning up (on) or down, about 2 s from stopped to full speed. */
	static float ease(float speed, boolean on)
	{
		float target = on ? 1 : 0;
		return speed + Math.signum(target - speed) * Math.min(Math.abs(target - speed), 0.025F);
	}

	// ---------- client: sound ----------
	boolean isAgitatorPart()
	{
		return dx == AGITATOR_DX && dy == AGITATOR_DY && dz == AGITATOR_DZ;
	}

	boolean isPumpPart()
	{
		return dx == PUMP_DX && dy == PUMP_DY && dz == PUMP_DZ;
	}

	boolean isDrumPart()
	{
		return dx == DRUM_DX && dy == DRUM_DY && dz == DRUM_DZ;
	}

	/** IE's looping tile sound asks this every 2 s and ends the loop when it is false. */
	@Override
	public boolean shoudlPlaySound(String sound)
	{
		if(isAgitatorPart())
			return agitator.shouldPlay(this, sound);
		if(isDrumPart())
			return drum.shouldPlay(this, sound);
		return isPumpPart() && pump.shouldPlay(this, sound);
	}

	void stopSound()
	{
		if(world == null || !world.isRemote)
			return;
		if(isAgitatorPart())
			agitator.stop(this);
		else if(isPumpPart())
			pump.stop(this);
		else if(isDrumPart())
			drum.stop(this);
	}

	/** Stop the loop when the structure comes apart or the chunk unloads. */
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

	/**
	 * The master draws the whole machine (any turn of the structure): it stands at the north end, so the structure
	 * reaches 7 blocks from it one way, 3 down to the floor and 4 up to the agitator's motor.
	 */
	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		return isMaster() ? new AxisAlignedBB(pos.add(-7, -3, -7), pos.add(8, 5, 8)) : super.getRenderBoundingBox();
	}
}
