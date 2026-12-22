package immersiveatomic.common.block;

import immersiveatomic.common.MachineSettings;

import immersiveatomic.common.INSounds;

import blusunrize.immersiveengineering.ImmersiveEngineering;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.INContent;
import immersiveatomic.common.item.ItemFilter;
import immersiveatomic.common.multiblock.FilterPressStructure;
import immersiveatomic.common.multiblock.MultiblockFilterPress;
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
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import immersiveatomic.common.INPlantFluids;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * One part of a formed Filtration Unit: which template block it replaced and how the structure is turned.
 * The master part also holds the machine; the port parts hand their capability, on their own face only, to the
 * master's storage (see {@link FilterPressStructure#PORTS}).
 *
 * The press works in batches, in four steps:
 * 1 the pump moves a batch of slurry from the storage tank into the pressure tank and pressurises it,
 * 2 at the same time the two actuators close the plates, 3 with the press closed and the pressure up, the
 * pressure is released and the slurry goes through the filters at once: the pressure tank empties into the plates
 * over the first RELEASE_TICKS while the crude solution already comes out little by little, 4 the actuators open
 * and the solids (wet mineral residue) fall on the conveyor.
 * The pump works on its own: as soon as a batch is released the pressure tank is free and the next batch is
 * pressurised while this one filters, so only the first batch waits for the pump.
 * The 28 filter slots must all hold a usable filter; every batch wears each filter by one.
 * Two feeds, one batch at a time: uranium slurry (crude solution + wet mineral residue) or neutralized sludge from
 * IE's Mixer (plain water + neutralization cake). The storage tank holds one of them at a time; a batch only starts
 * when the solution tank and the residue slot can take its products.
 */
public class TileFilterPress extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	/** The structure, from FilterPressStructure and MultiblockFilterPress (TileMachinePart). */
	static final Layout LAYOUT = new Layout()
	{
		@Override public char get(int dx, int dy, int dz) { return FilterPressStructure.get(dx, dy, dz); }
		@Override public int portAt(int dx, int dy, int dz) { return FilterPressStructure.portAt(dx, dy, dz); }
		@Override public int[] portFace(int dx, int dy, int dz) { return FilterPressStructure.portFace(dx, dy, dz); }
		@Override public int[] rotate(int dx, int dz, int turns, boolean mirror) { return FilterPressStructure.rotate(dx, dz, turns, mirror); }
		@Override public int turns(EnumFacing facing) { return MultiblockFilterPress.turns(facing); }
		@Override public BlockPos toWorld(BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz) { return MultiblockFilterPress.toWorld(trigger, facing, mirror, dx, dy, dz); }
		@Override public ItemStack stackFor(char c) { return MultiblockFilterPress.stackFor(c); }
		@Override public int[] master() { return new int[]{FilterPressStructure.MASTER_DX, FilterPressStructure.MASTER_DY, FilterPressStructure.MASTER_DZ}; }
	};

	@Override
	protected Layout layout()
	{
		return LAYOUT;
	}

	public TileFilterPress getMaster()
	{
		return (TileFilterPress)master();
	}

	// Gameplay values (provisional), the step lengths follow the length of each step's sound
	/** Base numbers, scaled by the config's energy and time modifiers (configure, called by MachineSettings). */
	static final int BASE_PUMP_ENERGY = 32, BASE_ACTUATOR_ENERGY = 36, BASE_FILTER_ENERGY = 8, BASE_PRESSURIZE_TICKS = 100, BASE_FILTER_TICKS = 600, BASE_ENERGY_CAPACITY = 32000;
	public static int PUMP_ENERGY = BASE_PUMP_ENERGY, ACTUATOR_ENERGY = BASE_ACTUATOR_ENERGY, FILTER_ENERGY = BASE_FILTER_ENERGY, PRESSURIZE_TICKS = BASE_PRESSURIZE_TICKS, FILTER_TICKS = BASE_FILTER_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;

	public static void configure(double energy, double time)
	{
		PUMP_ENERGY = MachineSettings.energy(BASE_PUMP_ENERGY, energy);
		ACTUATOR_ENERGY = MachineSettings.energy(BASE_ACTUATOR_ENERGY, energy);
		WASH_ENERGY = MachineSettings.energy(BASE_WASH_ENERGY, energy);
		FILTER_ENERGY = MachineSettings.energy(BASE_FILTER_ENERGY, energy);
		PRESSURIZE_TICKS = MachineSettings.time(BASE_PRESSURIZE_TICKS, time);
		FILTER_TICKS = MachineSettings.time(BASE_FILTER_TICKS, time);
		ENERGY_CAPACITY = MachineSettings.capacity(BASE_ENERGY_CAPACITY, energy);
	}

	/**
	 * The hydraulic unit moves the plates: with hydraulic oil in OIL_MOVE_TICKS; water only stands in for it (the oil's own
	 * phosphoric acid comes from this press): CLOSE_TICKS, more leaks and energy, and a weaker squeeze that filters slower.
	 */
	public static final int CLOSE_TICKS = 120, OIL_MOVE_TICKS = 30, RELEASE_TICKS = 40, FALL_TICKS = 60;
	public static final int WATER_PER_CLOSE = 100, OIL_PER_CLOSE = 5, OIL_ACTUATOR_DIVISOR = 3;
	/** With water: the plates are apart after OPEN_MOVE_TICKS, the solids fall until OPEN_TICKS. */
	public static final int OPEN_MOVE_TICKS = CLOSE_TICKS, OPEN_TICKS = OPEN_MOVE_TICKS + FALL_TICKS;
	/** One batch is one Chemical Processor batch, in about the same time (line 1 rebalance, 16/12/2026): 8000 -> 6000 + 2. */
	public static final int BATCH = 8000, SOLUTION_PER_BATCH = 6000, RESIDUE_PER_BATCH = 2;
	public static final int TANK_CAPACITY = 16000;
	/** 32 cloths on the plates, and as many spare ones in the cloth cabinet. */
	public static final int FILTERS = 32, SPARES = 32;
	/**
	 * Washing: every WASH_EVERY batches the open press washes its cloths (the carriage runs the rails): WASH_WATER of stripping solution
	 * in, as much chemical effluent out, and the solids washed off the cloths as one more residue. Without the solution it
	 * keeps going, filtering slower as the cloths clog, up to twice as slow.
	 */
	public static final int WASH_EVERY = 4, WASH_WATER = 1000;
	/**
	 * The wash, in ticks: the carriage runs from rest over the first plate (GO), opens the jets (JET), sweeps the
	 * plates to the last one and back (PASS each way), stops a moment (HOLD), shuts the jets and runs back to rest (GO).
	 * Positions are fractions of its full run (Blockbench: 103 px from rest; the plates span 19.7 .. 102.3 px).
	 */
	public static final int WASH_GO = 24, WASH_JET = 10, WASH_PASS = 100, WASH_HOLD = 20;
	public static final int WASH_TICKS = 2 * WASH_GO + WASH_JET + 2 * WASH_PASS + WASH_HOLD;
	public static final float WASH_FIRST = 0.191F, WASH_LAST = 0.993F;
	static final int BASE_WASH_ENERGY = 16;
	public static int WASH_ENERGY = BASE_WASH_ENERGY;
	public static final int IDLE_PER_TICK = 1;
	public static final int SUPPLY_CAPACITY = 4000;
	public static final int SOLUTION_PUSH_PER_TICK = 100;

	/**
	 * Press steps; the pump (step 1) runs on its own, see {@link #pumpTicks}. PHASE_RELEASE (3) is no longer a step of
	 * its own (the release is the start of the filtering): only presses saved during it still read it, as filtering.
	 */
	public static final int PHASE_OPEN = 0, PHASE_CLOSING = 1, PHASE_CLOSED = 2, PHASE_RELEASE = 3, PHASE_FILTERING = 4, PHASE_OPENING = 5, PHASE_WASHING = 6;
	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5, STATE_NO_FILTERS = 6, STATE_NO_HYDRAULIC = 7;

	/** Machine slots: the 32 cloths on the plates, the 32 spares in the cabinet (both in and out through the cloth port only), then the residue. */
	public static final int SLOT_RESIDUE = FILTERS + SPARES, SLOTS = SLOT_RESIDUE + 1;

	/** The block this part replaced (state + tile NBT), put back on disassembly. */

	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return slot < SLOT_RESIDUE && ItemFilter.isFilter(stack);   // the residue only takes what the machine puts there
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return slot < FILTERS ? 1 : 64;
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
	/** Storage tank: slurry coming in. */
	final FluidTank storage = new FluidTank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return isFeed(fluid);
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	/** Pressure tank: one batch, filled and pressurised by the pump. */
	final FluidTank pressureTank = new FluidTank(BATCH);
	/** Crude solution coming out of the plates. */
	final FluidTank solution = new FluidTank(TANK_CAPACITY)
	{
		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	/** Stripping solution to wash the cloths (that only), hydraulic fluid for the press (water or hydraulic oil), chemical effluent out. */
	final FluidTank wash = new SupplyTank(f -> f.getFluid() == INContent.fluidStrippingSolution);
	final FluidTank hydraulic = new SupplyTank(f -> f.getFluid() == FluidRegistry.WATER || f.getFluid() == immersiveatomic.common.INPlantFluids.hydraulicOil);
	final FluidTank effluent = new SupplyTank(f -> false);
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);

	class SupplyTank extends FluidTank
	{
		final java.util.function.Predicate<FluidStack> accepts;

		SupplyTank(java.util.function.Predicate<FluidStack> accepts)
		{
			super(SUPPLY_CAPACITY);
			this.accepts = accepts;
		}

		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && accepts.test(fluid);
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	}
	/** Pump progress on the batch in the pressure tank, 0..PRESSURIZE_TICKS (full = pressurised). */
	int pumpTicks;
	int phase = PHASE_OPEN, phaseTicks;
	/** Batches since the cloths were last washed. */
	int clog;
	/** Slurry between the plates (released, not yet filtered) and the solution already given for this batch. */
	int inPlates, solutionGiven;
	/** What the batch in the plates is (FEED_*), set as it is released. */
	int batchFeed;
	int state = STATE_IDLE;
	/** IE convention: a redstone signal stops the machine; hammering the redstone port inverts that. */
	boolean redstoneInverted;
	/** What the client last got (phase, pump); sent when it changes. */
	int sentPhase = -1, sentPump = -1, sentFilters = -1;
	int[] sentWear = new int[0];
	boolean sentPumping, sentRunning;
	int sentHydraulic = -1, sentCabinet = -1, sentTanks = -1;
	/** Client: the four tanks behind sight glasses (feed, filtrate, wash, hydraulic): their fluid, level (0..1) and what the renderer eases. */
	public final Fluid[] clientTankFluid = new Fluid[4];
	public final float[] clientTankLevel = new float[4], shownTankLevel = new float[4];
	public float tanksShownAt;
	boolean sentPowered;

	// ---------- client only ----------
	public int clientPhase = PHASE_OPEN, clientPhaseTicks, clientPump;
	/** Which filter slots hold a filter (bit i = slot i): the model shows only those plates. */
	public int clientFilters;
	/** Wear of each filter, 0 new .. ItemFilter.LIFE spent: the cloth of its plate darkens with it. */
	public int[] clientWear = new int[FILTERS];
	public boolean clientPumping, clientOil;
	/** Server: this batch was closed with hydraulic oil (water otherwise). */
	boolean closedWithOil;
	/** Hydraulic unit as the client sees it: 0 empty, 1 water (it leaks), 2 oil. */
	public int clientHydraulic;
	/** Cloths in the cabinet as the client sees them: usable spares (shown on top) and spent ones (below). */
	public int clientSpares, clientSpent;
	/** False while the machine is stopped (redstone, power): the animation and the sounds hold where they are. */
	public boolean clientRunning, clientPowered;
	int playedPhase = -1;
	/** The mod's pump sound, played by the pump part while the slurry moves (pressurising, then into and through the plates). */
	final PumpSound pump = new PumpSound(0.45F);   // the press's pump sits under the hydraulics, quieter than the rest
	static final int PUMP_DX = 0, PUMP_DY = 0, PUMP_DZ = -2;
	/** IE keeps ONE looping sound per block (a second loop on the same block stops the first every tick): the carriage
	 * and the jets loop from their own top-rail parts, the filtering loop from the master. */
	static final int[] CART_SOUND_PART = {-3, 4, -6}, JET_SOUND_PART = {-1, 4, -6};

	{
		storage.setCanDrain(false);
		solution.setCanFill(false);
		wash.setCanDrain(false);
		hydraulic.setCanDrain(false);
		effluent.setCanFill(false);
	}


	/** The cloth port: puts each usable cloth in a free place; gives only the spent ones back (also pushed out on its own). */
	class FilterPort implements IItemHandler
	{
		@Override
		public int getSlots()
		{
			return SLOT_RESIDUE;
		}

		@Override
		public ItemStack getStackInSlot(int i)
		{
			return inventory.getStackInSlot(i);
		}

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			if(!ItemFilter.isUsable(stack))
				return stack;
			for(int s = 0; s < SLOT_RESIDUE; s++)
				if(inventory.getStackInSlot(s).isEmpty())
					return inventory.insertItem(s, stack, simulate);
			return stack;
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return isSpent(inventory.getStackInSlot(i)) ? inventory.extractItem(i, amount, simulate) : ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int i)
		{
			return 1;
		}

		@Override
		public boolean isItemValid(int i, ItemStack stack)
		{
			return ItemFilter.isUsable(stack);
		}
	}

	static boolean isSpent(ItemStack s)
	{
		return ItemFilter.isFilter(s) && !ItemFilter.isUsable(s);
	}

	/** The residue port: only gives the residue out. */
	class ResiduePort implements IItemHandler
	{
		@Override
		public int getSlots()
		{
			return 1;
		}

		@Override
		public ItemStack getStackInSlot(int i)
		{
			return inventory.getStackInSlot(SLOT_RESIDUE);
		}

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			return stack;
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return inventory.extractItem(SLOT_RESIDUE, amount, simulate);
		}

		@Override
		public int getSlotLimit(int i)
		{
			return 64;
		}

		@Override
		public boolean isItemValid(int i, ItemStack stack)
		{
			return false;
		}
	}

	@Override
	public String boundsName()
	{
		return "filter_press";
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		boolean right;
		if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
			right = port == FilterPressStructure.PORT_FILTER || port == FilterPressStructure.PORT_RESIDUE;
		else if(cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
			right = port == FilterPressStructure.PORT_SLURRY || port == FilterPressStructure.PORT_SOLUTION || port == FilterPressStructure.PORT_EFFLUENT
					|| port == FilterPressStructure.PORT_WASH || port == FilterPressStructure.PORT_HYDRAULIC;
		else if(cap == CapabilityEnergy.ENERGY)
			right = port == FilterPressStructure.PORT_ENERGY;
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
			TileFilterPress m = getMaster();
			if(m != null)
			{
				int port = getPort();
				if(port == FilterPressStructure.PORT_FILTER)
					return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(m.new FilterPort());
				if(port == FilterPressStructure.PORT_RESIDUE)
					return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(m.new ResiduePort());
				if(port == FilterPressStructure.PORT_WASH)
					return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.wash);
				if(port == FilterPressStructure.PORT_HYDRAULIC)
					return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.hydraulic);
				if(port == FilterPressStructure.PORT_SLURRY)
					return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.storage);
				if(port == FilterPressStructure.PORT_SOLUTION)
					return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.solution);
				if(port == FilterPressStructure.PORT_EFFLUENT)
					return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.effluent);
				if(port == FilterPressStructure.PORT_ENERGY)
					return CapabilityEnergy.ENERGY.cast(m.energy);
			}
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire): the master, the output ports and the animated parts stay
		if(TickRetire.idle(this, world.isRemote ? isMaster() || isPumpPart() || isPart(CART_SOUND_PART) || isPart(JET_SOUND_PART) : isMaster() || getPort() == FilterPressStructure.PORT_SOLUTION || getPort() == FilterPressStructure.PORT_EFFLUENT || getPort() == FilterPressStructure.PORT_RESIDUE || getPort() == FilterPressStructure.PORT_FILTER))
			return;
		if(world.isRemote)
		{
			if(isMaster())
				updateClient();
			else if(isPumpPart())
			{
				TileFilterPress m = getMaster();
				pump.update(this, m != null && m.clientRunning && (m.clientPumping || m.clientPhase == PHASE_FILTERING));
			}
			else if(partLoop() != null)
			{
				boolean on = partLoopOn();
				if(on)
					immersiveatomic.client.TileSounds.revive(this);
				ImmersiveEngineering.proxy.handleTileSound(partLoop(), this, on, 1, 1);
			}
			return;
		}
		int port = getPort();
		TileFilterPress master = port == FilterPressStructure.PORT_SOLUTION || port == FilterPressStructure.PORT_EFFLUENT ? getMaster() : null;
		if(master != null)
			pushFluid(port == FilterPressStructure.PORT_SOLUTION ? master.solution : master.effluent);
		if(port == FilterPressStructure.PORT_RESIDUE && world.getTotalWorldTime() % 8 == 0)
			pushResidue();
		else if(port == FilterPressStructure.PORT_FILTER && world.getTotalWorldTime() % 8 == 4)
			pushSpentFilter();
		if(isMaster())
		{
			process();
			// stopped with power, the panel's gauges and LEDs still draw a little (like the Chemical Processing Unit)
			if(state != STATE_RUNNING)
				energy.use(IDLE_PER_TICK);
			sync();
		}
	}

	// ---------- the batch ----------
	void process()
	{
		int before = state;
		boolean powered = world.isBlockPowered(getTriggerPos());
		if(powered != redstoneInverted)
		{
			state = STATE_DISABLED;
			if(state != before)
				markDirty();
			return;
		}
		boolean noPower = false;

		// 1 the pump: load a batch into the free pressure tank and pressurise it
		if(pressureTank.getFluidAmount() == 0 && storage.getFluidAmount() >= BATCH)
		{
			pressureTank.fillInternal(storage.drainInternal(BATCH, true), true);
			pumpTicks = 0;
		}
		if(pressureTank.getFluidAmount() > 0 && pumpTicks < PRESSURIZE_TICKS)
		{
			if(energy.use(PUMP_ENERGY))
				pumpTicks++;
			else
				noPower = true;
		}
		boolean batchReady = pressureTank.getFluidAmount() >= BATCH;

		// 2..5 the press
		switch(phase)
		{
			case PHASE_OPEN:
				changeCloths();
				if(!filtersReady())
					state = STATE_NO_FILTERS;
				else if(!batchReady)
					state = STATE_NO_INPUT;
				else if(!roomForBatch())
					state = STATE_OUTPUT_FULL;
				else if(hydraulic.getFluidAmount() < perClose())
					state = STATE_NO_HYDRAULIC;
				else
				{
					closedWithOil = isHydraulicOil();
					hydraulic.drainInternal(perClose(), true);
					next(PHASE_CLOSING);
				}
				break;
			case PHASE_CLOSING:
				if(energy.use(actuatorEnergy()))
				{
					if(++phaseTicks >= moveTicks())
						next(PHASE_CLOSED);
				}
				else
					noPower = true;
				break;
			case PHASE_CLOSED:
				// Waits for the pump only on the first batch; later the next batch is ready long before
				if(pumpTicks >= PRESSURIZE_TICKS)
				{
					inPlates = 0;
					solutionGiven = 0;
					batchFeed = Math.max(0, feedOf(pressureTank.getFluid()));
					next(PHASE_FILTERING);
				}
				break;
			case PHASE_RELEASE:
			case PHASE_FILTERING:
				phase = PHASE_FILTERING;
				// Released: the pressurised slurry flows into the plates over the first ticks (tank and gauge go down
				// together) and goes through the cloths from the first tick
				if(phaseTicks < RELEASE_TICKS && pressureTank.getFluidAmount() > 0)
				{
					FluidStack flow = pressureTank.drainInternal(phaseTicks + 1 >= RELEASE_TICKS ? BATCH : BATCH / RELEASE_TICKS, true);
					if(flow != null)
						inPlates += flow.amount;
					if(pressureTank.getFluidAmount() == 0)
						pumpTicks = 0;
				}
				if(energy.use(FILTER_ENERGY))
				{
					phaseTicks++;
					// The solution comes out little by little while the slurry passes through the cloths
					int due = SOLUTION_PER_BATCH * phaseTicks / filterTicks() - solutionGiven;
					if(due > 0)
						solutionGiven += solution.fillInternal(new FluidStack(liquidOf(batchFeed), due), true);
					if(phaseTicks >= filterTicks())
					{
						inPlates = 0;
						next(PHASE_OPENING);
					}
				}
				else
					noPower = true;
				break;
			case PHASE_OPENING:
				if(phaseTicks < moveTicks() && !energy.use(actuatorEnergy()))
				{
					noPower = true;
					break;
				}
				if(++phaseTicks == moveTicks())
					dropResidue();
				if(phaseTicks >= moveTicks() + FALL_TICKS)
					next(clog >= WASH_EVERY && canWash() ? PHASE_WASHING : PHASE_OPEN);
				break;
			case PHASE_WASHING:
				if(energy.use(WASH_ENERGY))
				{
					if(++phaseTicks >= WASH_TICKS)
					{
						wash.drainInternal(WASH_WATER, true);
						effluent.fillInternal(new FluidStack(INContent.fluidEffluent, WASH_WATER), true);
						output(SLOT_RESIDUE, solidOf(batchFeed, 1));
						clog = 0;
						next(PHASE_OPEN);
					}
				}
				else
					noPower = true;
				break;
		}
		// Open and waiting, the step above already named the reason
		if(noPower)
			state = STATE_NO_POWER;
		else if(phase != PHASE_OPEN)
			state = STATE_RUNNING;
		if(state != before)
			markDirty();
	}

	void next(int phase)
	{
		this.phase = phase;
		phaseTicks = 0;
		markDirty();
	}

	/** Water and room for a wash: the water in, the effluent and the washed-off solids out. */
	boolean canWash()
	{
		return wash.getFluidAmount() >= WASH_WATER && wash.getFluid().getFluid() == INContent.fluidStrippingSolution && effluent.getCapacity() - effluent.getFluidAmount() >= WASH_WATER
				&& canOutput(SLOT_RESIDUE, solidOf(batchFeed, 1));
	}

	/** Ticks of one batch once the machine is running (the pump works during the previous batch): JEI and the manual. */
	public static int batchTicks(boolean oil)
	{
		return 2 * (oil ? OIL_MOVE_TICKS : CLOSE_TICKS) + (oil ? FILTER_TICKS : waterFilterTicks()) + FALL_TICKS;
	}

	/** Energy of one batch: pump, both actuator strokes, filtering. */
	public static int batchEnergy(boolean oil)
	{
		return PUMP_ENERGY * PRESSURIZE_TICKS + (oil ? ACTUATOR_ENERGY / OIL_ACTUATOR_DIVISOR : ACTUATOR_ENERGY) * 2 * (oil ? OIL_MOVE_TICKS : CLOSE_TICKS)
				+ FILTER_ENERGY * (oil ? FILTER_TICKS : waterFilterTicks());
	}

	/** Filtering time of a batch closed with water, clean cloths. */
	public static int waterFilterTicks()
	{
		return FILTER_TICKS * 3 / 2;
	}

	/** Filtering slows as the cloths clog past their wash, up to twice as slow. */
	int filterTicks()
	{
		int base = oil() ? FILTER_TICKS : waterFilterTicks();
		return base + base * Math.min(WASH_EVERY, Math.max(0, clog - WASH_EVERY)) / WASH_EVERY;
	}

	/** The batch keeps the fluid it was closed with, whatever happens to the tank meanwhile. */
	boolean oil()
	{
		return phase == PHASE_OPEN ? isHydraulicOil() : closedWithOil;
	}

	/** Usable spares and spent cloths in the cabinet, packed (spares * 256 + spent). */
	int cabinetKey()
	{
		int spares = 0, spent = 0;
		for(int s = FILTERS; s < SLOT_RESIDUE; s++)
		{
			ItemStack c = inventory.getStackInSlot(s);
			if(ItemFilter.isUsable(c))
				spares++;
			else if(ItemFilter.isFilter(c))
				spent++;
		}
		return spares * 256 + spent;
	}

	int hydraulicKind()
	{
		return hydraulic.getFluidAmount() <= 0 ? 0 : isHydraulicOil() ? 2 : 1;
	}

	int moveTicks()
	{
		return oil() ? OIL_MOVE_TICKS : CLOSE_TICKS;
	}

	int perClose()
	{
		return oil() ? OIL_PER_CLOSE : WATER_PER_CLOSE;
	}

	int actuatorEnergy()
	{
		return oil() ? ACTUATOR_ENERGY / OIL_ACTUATOR_DIVISOR : ACTUATOR_ENERGY;
	}

	/** The cabinet: a spent cloth on a plate swaps places with a usable spare. */
	void changeCloths()
	{
		for(int i = 0; i < FILTERS; i++)
			if(!ItemFilter.isUsable(inventory.getStackInSlot(i)))
				for(int s = FILTERS; s < SLOT_RESIDUE; s++)
					if(ItemFilter.isUsable(inventory.getStackInSlot(s)))
					{
						ItemStack plate = inventory.getStackInSlot(i);
						inventory.setStackInSlot(i, inventory.getStackInSlot(s));
						inventory.setStackInSlot(s, plate);
						break;
					}
	}

	/** All 32 plates hold a cloth that can take one more batch. */
	boolean filtersReady()
	{
		for(int i = 0; i < FILTERS; i++)
			if(!ItemFilter.isUsable(inventory.getStackInSlot(i)))
				return false;
		return true;
	}

	/**
	 * Room for the liquid and the solids of the batch in the pressure tank (crude solution and residue for slurry, water
	 * and cake for sludge), so a batch is never lost half way; the solution tank and the residue slot take one kind at a time.
	 */
	boolean roomForBatch()
	{
		int feed = Math.max(0, feedOf(pressureTank.getFluid()));
		FluidStack held = solution.getFluid();
		boolean sameLiquid = held == null || held.getFluid() == liquidOf(feed);
		return sameLiquid && solution.getCapacity() - solution.getFluidAmount() >= SOLUTION_PER_BATCH
				&& canOutput(SLOT_RESIDUE, solidOf(feed, RESIDUE_PER_BATCH + 1));
	}

	/** What the press takes, and what each gives: uranium slurry, neutralized sludge, clay-treated oil, phosphoric slurry. */
	public static final int FEED_SLURRY = 0, FEED_SLUDGE = 1, FEED_CLAY_OIL = 2, FEED_PHOSPHORIC = 3, FEEDS = 4;

	public static Fluid feedFluid(int feed)
	{
		switch(feed)
		{
			case FEED_SLUDGE: return INContent.fluidSludge;
			case FEED_CLAY_OIL: return INPlantFluids.clayOilSlurry;
			case FEED_PHOSPHORIC: return INPlantFluids.phosphoricSlurry;
			default: return INContent.fluidSlurry;
		}
	}

	/** The liquid through the cloths. */
	public static Fluid liquidOf(int feed)
	{
		switch(feed)
		{
			case FEED_SLUDGE: return FluidRegistry.WATER;
			case FEED_CLAY_OIL: return INPlantFluids.bleachedOil;
			case FEED_PHOSPHORIC: return INPlantFluids.phosphoricAcid;
			default: return INContent.fluidCrudeSolution;
		}
	}

	/** The cake left on the cloths: residue, sludge cake, the clay (partly recovered) or gypsum. */
	public static ItemStack solidOf(int feed, int count)
	{
		switch(feed)
		{
			case FEED_SLUDGE: return new ItemStack(INContent.itemCake, count);
			case FEED_CLAY_OIL: return new ItemStack(net.minecraft.init.Items.CLAY_BALL, count);
			case FEED_PHOSPHORIC: return new ItemStack(INContent.itemGypsum, count);
			default: return new ItemStack(INContent.itemResidue, count);
		}
	}

	public static int feedOf(FluidStack f)
	{
		if(f != null)
			for(int i = 0; i < FEEDS; i++)
				if(f.getFluid() == feedFluid(i))
					return i;
		return -1;
	}

	public static boolean isFeed(FluidStack f)
	{
		return feedOf(f) >= 0;
	}

	public static boolean isSludge(FluidStack f)
	{
		return f != null && f.getFluid() == INContent.fluidSludge;
	}

	/** The plates are apart: the cake falls on the conveyor (into the residue slot), the cloths clog and wear a little. */
	void dropResidue()
	{
		output(SLOT_RESIDUE, solidOf(batchFeed, RESIDUE_PER_BATCH));
		clog++;
		for(int i = 0; i < FILTERS; i++)
		{
			ItemStack f = inventory.getStackInSlot(i);
			if(ItemFilter.isFilter(f))
			{
				f = f.copy();
				ItemFilter.wear(f);
				inventory.setStackInSlot(i, f);
			}
		}
	}

	// ---------- ports ----------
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

	/** An output port empties its tank (crude solution, chemical effluent) into whatever accepts fluid on its face. */
	void pushFluid(FluidTank tank)
	{
		EnumFacing face = portWorldFace();
		if(face == null || tank.getFluidAmount() <= 0)
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null || !out.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite()))
			return;
		IFluidHandler target = out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		FluidStack offer = tank.drainInternal(SOLUTION_PUSH_PER_TICK, false);
		int taken = offer == null ? 0 : target.fill(offer, true);
		if(taken > 0)
			tank.drainInternal(taken, true);
	}

	/** The residue port hands the residue to whatever takes items on its face (conveyor, hopper, chest). */
	void pushResidue()
	{
		TileFilterPress m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null || m.inventory.getStackInSlot(SLOT_RESIDUE).isEmpty())
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null || !out.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite()))
			return;
		IItemHandler target = out.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		ItemStack one = m.inventory.extractItem(SLOT_RESIDUE, 1, true);
		if(ItemHandlerHelper.insertItem(target, one, true).isEmpty())
			ItemHandlerHelper.insertItem(target, m.inventory.extractItem(SLOT_RESIDUE, 1, false), false);
	}

	/** The spent filter port hands one spent filter at a time to whatever takes items on its face. */
	void pushSpentFilter()
	{
		TileFilterPress m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null)
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null || !out.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite()))
			return;
		IItemHandler target = out.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		for(int i = 0; i < SLOT_RESIDUE; i++)
			if(isSpent(m.inventory.getStackInSlot(i)))
			{
				if(ItemHandlerHelper.insertItem(target, m.inventory.getStackInSlot(i).copy(), true).isEmpty())
					ItemHandlerHelper.insertItem(target, m.inventory.extractItem(i, 1, false), false);
				return;
			}
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		if(getPort() != FilterPressStructure.PORT_REDSTONE)
			return false;
		TileFilterPress m = getMaster();
		if(m == null)
			return false;
		if(!world.isRemote)
		{
			m.toggleRedstone();
			player.sendStatusMessage(new TextComponentTranslation(m.redstoneInverted ? "chat.immersiveatomic.redstone.inverted" : "chat.immersiveatomic.redstone.normal"), false);
		}
		return true;
	}

	// ---------- client: animation and sound ----------
	/** Sent when the step or the pump changes; the client counts the ticks of a step itself. */
	void sync()
	{
		boolean pumping = pumpTicks > 0 && pumpTicks < PRESSURIZE_TICKS;
		int pump = pumpTicks * 20 / PRESSURIZE_TICKS;
		int filters = filterMask();
		int[] wear = filterWear();
		boolean running = state == STATE_RUNNING;
		if(cabinetKey() != sentCabinet)
		{
			sentCabinet = cabinetKey();
			sentPhase = -1;
		}
		if(energy.getEnergyStored() > 0 != sentPowered)
		{
			sentPowered = !sentPowered;
			sentPhase = -1;
		}
		if(hydraulicKind() != sentHydraulic)
		{
			sentHydraulic = hydraulicKind();
			sentPhase = -1;
		}
		if(tanksKey() != sentTanks)
		{
			sentTanks = tanksKey();
			sentPhase = -1;
		}
		if(phase != sentPhase || pumping != sentPumping || pump != sentPump || filters != sentFilters || running != sentRunning || !java.util.Arrays.equals(wear, sentWear)
				|| world.getTotalWorldTime() % 40 == 0 && phase != PHASE_OPEN)
		{
			sentFilters = filters;
			sentWear = wear;
			sentRunning = running;
			sentPhase = phase;
			sentPumping = pumping;
			sentPump = pump;
			IBlockState st = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, st, st, 2);
		}
	}

	/** The tanks behind the model's sight glasses, in the order of the renderer's windows. */
	FluidTank[] windowTanks()
	{
		return new FluidTank[]{storage, solution, wash, hydraulic};
	}

	/** What the sight glasses show: each tank's fluid and its level in 1/64, so small changes send nothing. */
	int tanksKey()
	{
		int key = 0;
		for(FluidTank t : windowTanks())
			key = key * 31 + (t.getFluid() == null ? 0 : t.getFluid().getFluid().getName().hashCode() * 65 + t.getFluidAmount() * 64 / t.getCapacity());
		return key;
	}

	/** Bit i set when filter slot i holds a filter (new, used or spent). */
	int filterMask()
	{
		int mask = 0;
		for(int i = 0; i < FILTERS; i++)
			if(ItemFilter.isFilter(inventory.getStackInSlot(i)))
				mask |= 1 << i;
		return mask;
	}

	int[] filterWear()
	{
		int[] wear = new int[FILTERS];
		for(int i = 0; i < FILTERS; i++)
			wear[i] = inventory.getStackInSlot(i).getItemDamage();
		return wear;
	}

	/** How closed the plates are (0 open, as modelled; 1 pressed), from the client's step and its tick count. */
	public float closing(float partialTicks)
	{
		return closing(clientPhase, clientPhaseTicks + partialTicks, clientOil ? OIL_MOVE_TICKS : CLOSE_TICKS);
	}

	/** How closed the plates are at tick t of a step, the plates taking {@code move} ticks to close or open. */
	public static float closing(int phase, float t, int move)
	{
		switch(phase)
		{
			case PHASE_CLOSING: return smooth(Math.min(1, t / move));
			case PHASE_CLOSED:
			case PHASE_FILTERING: return 1;
			case PHASE_OPENING: return 1 - smooth(Math.min(1, t / move));
			default: return 0;
		}
	}

	/** How far the wash carriage is along its rails (0 parked, 1 at the far end), from the washing step's ticks. */
	public float carriage(float partialTicks)
	{
		return clientPhase == PHASE_WASHING ? carriageAt(clientPhaseTicks + partialTicks) : 0;
	}

	/** The carriage's place at tick t of the wash (see WASH_GO..). */
	public static float carriageAt(float t)
	{
		if(t < WASH_GO)
			return WASH_FIRST * smooth(t / WASH_GO);
		t -= WASH_GO + WASH_JET;
		if(t < 0)
			return WASH_FIRST;
		if(t < WASH_PASS)
			return WASH_FIRST + (WASH_LAST - WASH_FIRST) * smooth(t / WASH_PASS);
		t -= WASH_PASS;
		if(t < WASH_PASS)
			return WASH_LAST - (WASH_LAST - WASH_FIRST) * smooth(t / WASH_PASS);
		t -= WASH_PASS + WASH_HOLD;
		if(t < 0)
			return WASH_FIRST;
		return WASH_FIRST * (1 - smooth(Math.min(1, t / WASH_GO)));
	}

	/** The jets spray from the first plate's stop until the hold before the way back. */
	public static boolean jetAt(int t)
	{
		return t >= WASH_GO && t < WASH_TICKS - WASH_GO;
	}

	/** The carriage is running along its rails (not at a stop). */
	public static boolean carriageMovingAt(int t)
	{
		return t < WASH_GO || t >= WASH_GO + WASH_JET && t < WASH_GO + WASH_JET + 2 * WASH_PASS || t >= WASH_TICKS - WASH_GO;
	}

	static float smooth(float x)
	{
		return x * x * (3 - 2 * x);
	}

	/** Ticks since the solids started falling (during the opening), or -1. */
	public float fallTicks(float partialTicks)
	{
		int move = clientOil ? OIL_MOVE_TICKS : CLOSE_TICKS;
		return clientPhase == PHASE_OPENING && clientPhaseTicks >= move ? clientPhaseTicks - move + partialTicks : -1;
	}

	void updateClient()
	{
		int move = clientOil ? OIL_MOVE_TICKS : CLOSE_TICKS;
		int max = clientPhase == PHASE_CLOSING ? move : clientPhase == PHASE_FILTERING ? Integer.MAX_VALUE : clientPhase == PHASE_OPENING ? move + FALL_TICKS
				: clientPhase == PHASE_WASHING ? WASH_TICKS : 0;
		if(clientRunning && clientPhaseTicks < max)
			clientPhaseTicks++;
		// One sound per step; the filtering one loops (IE's tile sound) and starts with the release. The pumping is
		// the mod's pump sound, on the pump part.
		if(clientPhase != playedPhase)
		{
			if(clientPhase == PHASE_CLOSING)
				playOnce(clientOil ? INSounds.soundFpCloseOil : INSounds.soundFpClose, clientOil ? 1 : WATER_PITCH);
			else if(clientPhase == PHASE_FILTERING)
				playOnce(INSounds.soundFpRelease, 1);
			else if(clientPhase == PHASE_OPENING)
				playOnce(clientOil ? INSounds.soundFpCloseOil : INSounds.soundFpOpen, clientOil ? 1 : WATER_PITCH);
			playedPhase = clientPhase;
		}
		if(filterLoopOn())
			immersiveatomic.client.TileSounds.revive(this);
		ImmersiveEngineering.proxy.handleTileSound(INSounds.soundFpFilterLoop, this, filterLoopOn(), 1, 1);
		particles();
	}

	/** IE's looping tile sound asks this every 2 s and ends the loop when it is false. */
	@Override
	public boolean shoudlPlaySound(String sound)
	{
		if(isPumpPart())
			return pump.shouldPlay(this, sound);
		if(partLoop() != null)
			return partLoopOn() && partLoop().getSoundName().toString().equals(sound);
		return isMaster() && filterLoopOn() && INSounds.soundFpFilterLoop.getSoundName().toString().equals(sound);
	}

	boolean isPart(int[] p)
	{
		return dx == p[0] && dy == p[1] && dz == p[2];
	}

	/** The loop this part plays for the master (carriage or jets), or null. */
	SoundEvent partLoop()
	{
		return isPart(CART_SOUND_PART) ? INSounds.soundFpCartLoop : isPart(JET_SOUND_PART) ? INSounds.soundFpWashLoop : null;
	}

	boolean partLoopOn()
	{
		TileFilterPress m = getMaster();
		return m != null && !isInvalid() && (isPart(CART_SOUND_PART) ? m.cartOn() : m.jetOn());
	}

	boolean washOn()
	{
		return clientPhase == PHASE_WASHING && clientRunning && !isInvalid();
	}

	boolean cartOn()
	{
		return washOn() && carriageMovingAt(clientPhaseTicks);
	}

	boolean jetOn()
	{
		return washOn() && jetAt(clientPhaseTicks);
	}

	// Particles, in the master's model space (blocks; see RenderFilterPress): the six spray nozzles under the carriage
	// (at rest), and the glands of the two cylinders, where water hydraulics weep
	static final float[] NOZZLE_X = {-0.5F, -0.1875F, 0.125F, 0.5F, 0.8125F, 1.125F};
	static final float NOZZLE_Y = 4.55F, NOZZLE_Z = -3.3125F, CARRIAGE_RUN = 6.4375F, PLATES_TOP_Y = 4.25F;
	static final float[][] GLANDS = {{0.3125F, 2.36F, -2.8125F}, {0.3125F, 2.36F, 3.8125F}};

	/** Client, master: the jets' spray while washing; drips from the cylinders' seals when the unit runs on water. */
	void particles()
	{
		java.util.Random r = world.rand;
		if(jetOn())
		{
			float z = NOZZLE_Z + CARRIAGE_RUN * carriageAt(clientPhaseTicks);
			for(float x : NOZZLE_X)
				for(int i = 0; i < 2; i++)
				{
					double[] p = toWorld(x + (r.nextFloat() - .5F) * .08F, NOZZLE_Y - r.nextFloat() * (NOZZLE_Y - PLATES_TOP_Y), z + (r.nextFloat() - .5F) * .1F);
					world.spawnParticle(net.minecraft.util.EnumParticleTypes.WATER_SPLASH, p[0], p[1], p[2], 0, -0.2, 0);
				}
		}
		if(clientHydraulic == 1 && r.nextInt(clientPhase == PHASE_CLOSING || clientPhase == PHASE_OPENING ? 4 : 14) == 0)
		{
			float[] g = GLANDS[r.nextInt(GLANDS.length)];
			double[] p = toWorld(g[0] + (r.nextFloat() - .5F) * .5F, g[1], g[2] + (r.nextFloat() - .5F) * .08F);
			world.spawnParticle(net.minecraft.util.EnumParticleTypes.DRIP_WATER, p[0], p[1], p[2], 0, 0, 0);
		}
	}

	/** A point of the master's model space in the world, turned and mirrored like the model. */
	double[] toWorld(double mx, double my, double mz)
	{
		if(mirrored)
			mz = 1 - mz;
		double a = Math.toRadians(-(facing.getHorizontalIndex() * 90 + 180) % 360)   /* the renderer's turn: north 0, east 90, south 180, west 270 */, x = mx - .5, z = mz - .5;
		return new double[]{pos.getX() + .5 + x * Math.cos(a) + z * Math.sin(a), pos.getY() + my, pos.getZ() + .5 - x * Math.sin(a) + z * Math.cos(a)};
	}

	boolean isPumpPart()
	{
		return dx == PUMP_DX && dy == PUMP_DY && dz == PUMP_DZ;
	}

	boolean filterLoopOn()
	{
		return clientPhase == PHASE_FILTERING && clientRunning && !isInvalid();
	}

	/** The close and open sounds last 3 s: at half speed they cover the 6 s stroke of CLOSE_TICKS. */
	static final float WATER_PITCH = .5F;

	void playOnce(SoundEvent sound, float pitch)
	{
		world.playSound(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, sound, SoundCategory.BLOCKS, 1, pitch, false);
	}

	@Override
	public void invalidate()
	{
		super.invalidate();
		if(world != null && world.isRemote && (isMaster() || partLoop() != null))
			ImmersiveEngineering.proxy.handleTileSound(isMaster() ? INSounds.soundFpFilterLoop : partLoop(), this, false, 1, 1);
		if(world != null && world.isRemote && isPumpPart())
			pump.stop(this);
	}

	@Override
	public void onChunkUnload()
	{
		super.onChunkUnload();
		if(world != null && world.isRemote && (isMaster() || partLoop() != null))
			ImmersiveEngineering.proxy.handleTileSound(isMaster() ? INSounds.soundFpFilterLoop : partLoop(), this, false, 1, 1);
		if(world != null && world.isRemote && isPumpPart())
			pump.stop(this);
	}

	// ---------- for the interface (master only) ----------
	public IItemHandler getInventory()
	{
		return inventory;
	}

	/** For the interface: the storage tank's feed (bits 0-1) and the feed whose liquid the solution tank holds (bits 2-3). */
	public int getKinds()
	{
		FluidStack s = solution.getFluid();
		int out = 0;
		for(int i = 0; i < FEEDS; i++)
			if(s != null && s.getFluid() == liquidOf(i))
				out = i;
		return Math.max(0, feedOf(storage.getFluid())) | out << 2;
	}

	public int getStorage()
	{
		return storage.getFluidAmount();
	}

	public int getPressureTank()
	{
		return pressureTank.getFluidAmount();
	}

	public int getSolution()
	{
		return solution.getFluidAmount();
	}

	public int getWash()
	{
		return wash.getFluidAmount();
	}

	public int getHydraulic()
	{
		return hydraulic.getFluidAmount();
	}

	/** True when the hydraulic tank holds hydraulic oil (water otherwise). */
	public boolean isHydraulicOil()
	{
		return hydraulic.getFluid() != null && hydraulic.getFluid().getFluid() != FluidRegistry.WATER;
	}

	public int getEffluent()
	{
		return effluent.getFluidAmount();
	}

	public int getEnergy()
	{
		return energy.getEnergyStored();
	}

	public int getPumpTicks()
	{
		return pumpTicks;
	}

	public int getPhase()
	{
		return phase;
	}

	public int getPhaseTicks()
	{
		return phaseTicks;
	}

	public int getState()
	{
		return state;
	}

	public boolean isRedstoneInverted()
	{
		return redstoneInverted;
	}

	public void toggleRedstone()
	{
		redstoneInverted = !redstoneInverted;
		markDirty();
	}

	/** Contents that drop when the structure comes apart (fluids and energy are lost, like IE's tanks). */
	public void dropContents()
	{
		for(int i = 0; i < inventory.getSlots(); i++)
		{
			ItemStack s = inventory.getStackInSlot(i);
			if(!s.isEmpty())
				Block.spawnAsEntity(world, pos, s.copy());
			inventory.setStackInSlot(i, ItemStack.EMPTY);
		}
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
			int oldSize = inv.getInteger("Size");
			inv.setInteger("Size", SLOTS);
			inventory.deserializeNBT(inv);
			// dev.16 kept the residue right after the 32 cloths, where the cabinet starts now
			if(oldSize == FILTERS + 1 && !ItemFilter.isFilter(inventory.getStackInSlot(FILTERS)))
			{
				inventory.setStackInSlot(SLOT_RESIDUE, inventory.getStackInSlot(FILTERS));
				inventory.setStackInSlot(FILTERS, ItemStack.EMPTY);
			}
			storage.readFromNBT(m.getCompoundTag("storage"));
			pressureTank.readFromNBT(m.getCompoundTag("pressureTank"));
			solution.readFromNBT(m.getCompoundTag("solution"));
			wash.readFromNBT(m.getCompoundTag("wash"));
			hydraulic.readFromNBT(m.getCompoundTag("hydraulic"));
			effluent.readFromNBT(m.getCompoundTag("effluent"));
			energy.set(m.getInteger("energy"));
			pumpTicks = m.getInteger("pumpTicks");
			phase = m.getInteger("phase");
			closedWithOil = m.getBoolean("closedWithOil");
			phaseTicks = m.getInteger("phaseTicks");
			if(phase == PHASE_RELEASE)
				phase = PHASE_FILTERING;
			// a press saved with the old 4000 mB batch: the vessel would never fill up to the new batch, so it goes back to storage
			if(phase != PHASE_FILTERING && pressureTank.getFluidAmount() > 0 && pressureTank.getFluidAmount() < BATCH)
				pressureTank.drainInternal(storage.fillInternal(pressureTank.getFluid(), true), true);
			inPlates = m.getInteger("inPlates");
			solutionGiven = m.getInteger("solutionGiven");
			batchFeed = m.hasKey("batchFeed") ? m.getInteger("batchFeed") : m.getBoolean("sludgeBatch") ? FEED_SLUDGE : FEED_SLURRY;
			clog = m.getInteger("clog");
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
			m.setTag("storage", storage.writeToNBT(new NBTTagCompound()));
			m.setTag("pressureTank", pressureTank.writeToNBT(new NBTTagCompound()));
			m.setTag("solution", solution.writeToNBT(new NBTTagCompound()));
			m.setTag("wash", wash.writeToNBT(new NBTTagCompound()));
			m.setTag("hydraulic", hydraulic.writeToNBT(new NBTTagCompound()));
			m.setTag("effluent", effluent.writeToNBT(new NBTTagCompound()));
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("pumpTicks", pumpTicks);
			m.setInteger("phase", phase);
			m.setBoolean("closedWithOil", closedWithOil);
			m.setInteger("phaseTicks", phaseTicks);
			m.setInteger("inPlates", inPlates);
			m.setInteger("solutionGiven", solutionGiven);
			m.setInteger("batchFeed", batchFeed);
			m.setInteger("clog", clog);
			m.setInteger("state", state);
			m.setBoolean("redstoneInverted", redstoneInverted);
			nbt.setTag("machine", m);
		}
		return nbt;
	}

	/** The client only needs the part and, on the master, the step of the press and the pump. */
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
			nbt.setInteger("pump", pumpTicks);
			nbt.setBoolean("pumping", pumpTicks > 0 && pumpTicks < PRESSURIZE_TICKS);
			nbt.setInteger("filters", filterMask());
			nbt.setIntArray("wear", filterWear());
			nbt.setBoolean("running", state == STATE_RUNNING);
			nbt.setBoolean("powered", energy.getEnergyStored() > 0);
			nbt.setInteger("hydraulic", hydraulicKind());
			nbt.setBoolean("oil", oil());
			nbt.setInteger("cabinet", cabinetKey());
			FluidTank[] tanks = windowTanks();
			for(int i = 0; i < tanks.length; i++)
				if(tanks[i].getFluid() != null)
				{
					nbt.setString("tankFluid" + i, tanks[i].getFluid().getFluid().getName());
					nbt.setFloat("tankLevel" + i, tanks[i].getFluidAmount() / (float)tanks[i].getCapacity());
				}
		}
	}

	void readClient(NBTTagCompound nbt)
	{
		readPart(nbt);
		int p = nbt.getInteger("phase");
		int t = nbt.getInteger("phaseTicks");
		// Keep the client's own count within a step (smoother), take the server's on a new step or a big drift
		if(p != clientPhase || Math.abs(t - clientPhaseTicks) > 10 || !nbt.getBoolean("running"))
			clientPhaseTicks = t;
		clientPhase = p;
		clientPump = nbt.getInteger("pump");
		clientPumping = nbt.getBoolean("pumping");
		clientFilters = nbt.getInteger("filters");
		clientRunning = nbt.getBoolean("running");
		clientPowered = nbt.getBoolean("powered");
		clientHydraulic = nbt.getInteger("hydraulic");
		clientOil = nbt.getBoolean("oil");
		int cabinet = nbt.getInteger("cabinet");
		clientSpares = cabinet / 256;
		clientSpent = cabinet % 256;
		for(int i = 0; i < clientTankFluid.length; i++)
		{
			clientTankFluid[i] = nbt.hasKey("tankFluid" + i) ? FluidRegistry.getFluid(nbt.getString("tankFluid" + i)) : null;
			clientTankLevel[i] = clientTankFluid[i] == null ? 0 : nbt.getFloat("tankLevel" + i);
		}
		int[] wear = nbt.getIntArray("wear");
		if(wear.length == FILTERS)
			clientWear = wear;
	}

	/** The master draws the whole press, 9 blocks long. */
	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		return isMaster() ? new AxisAlignedBB(pos.add(-8, -1, -8), pos.add(9, 7, 9)) : super.getRenderBoundingBox();
	}
}
