package immersiveatomic.common.block;

import immersiveatomic.common.MachineSettings;

import immersiveatomic.common.INSounds;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.INContent;
import immersiveatomic.common.OilWear;
import immersiveatomic.common.item.ItemElectrode;
import immersiveatomic.common.multiblock.MetalExtractorStructure;
import immersiveatomic.common.multiblock.MultiblockMetalExtractor;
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
 * One part of a formed Metal Extractor: which template block it replaced and how the structure is turned.
 * The master part also holds the machine; the port parts hand their capability, on their own face only, to the
 * master (see {@link MetalExtractorStructure#PORTS}).
 *
 * Electrolysis in batches; the vat is the machine's only input tank. 1 fill: the effluent port (or a bucket) fills the
 * vat with one batch of chemical effluent. 2 prepare: the liquid circulates and the current comes up. 3 recover: the
 * metals plate out on the six plates (high power). Then, at the same time:
 * 4 drain: what is left, depleted effluent, goes to its tank (and once the vat is empty, it fills again);
 * 5 collect: the platform lifts the plates out of the vat, the tray slides in under them, the cleaner goes down the
 * plates scraping the deposit into the tray and back up, and the tray slides back into the deposit slot.
 * The plates stay up until the vat is full again; then they go down (lower) and the next batch is prepared.
 * The six electrode plates are items (ItemElectrode, one per plate slot, mixed as the player likes): a batch starts
 * only with all six; their materials set the recovery's energy and the batch's deposit, and each batch wears them.
 * Without power the batch waits where it is; a redstone signal stops it (the hammer inverts that).
 */
public class TileMetalExtractor extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	/** The structure, from MetalExtractorStructure and MultiblockMetalExtractor (TileMachinePart). */
	static final Layout LAYOUT = new Layout()
	{
		@Override public char get(int dx, int dy, int dz) { return MetalExtractorStructure.get(dx, dy, dz); }
		@Override public int portAt(int dx, int dy, int dz) { return MetalExtractorStructure.portAt(dx, dy, dz); }
		@Override public int[] portFace(int dx, int dy, int dz) { return MetalExtractorStructure.portFace(dx, dy, dz); }
		@Override public int[] rotate(int dx, int dz, int turns, boolean mirror) { return MetalExtractorStructure.rotate(dx, dz, turns, mirror); }
		@Override public int turns(EnumFacing facing) { return MultiblockMetalExtractor.turns(facing); }
		@Override public BlockPos toWorld(BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz) { return MultiblockMetalExtractor.toWorld(trigger, facing, mirror, dx, dy, dz); }
		@Override public ItemStack stackFor(char c) { return MultiblockMetalExtractor.stackFor(c); }
		@Override public int[] master() { return new int[]{MetalExtractorStructure.MASTER_DX, MetalExtractorStructure.MASTER_DY, MetalExtractorStructure.MASTER_DZ}; }
	};

	@Override
	protected Layout layout()
	{
		return LAYOUT;
	}

	public TileMetalExtractor getMaster()
	{
		return legacyLayout ? null : (TileMetalExtractor)master();
	}

	/** Base numbers, scaled by the config's energy and time modifiers (configure, called by MachineSettings). The recovery takes 512 IF/t with steel plates; better plates take less (ItemElectrode.energy). */
	public static final int PANEL_ENERGY = 1;
	static final int BASE_PREPARE_ENERGY = 64, BASE_RECOVER_ENERGY = 512, BASE_PUMP_ENERGY = 16, BASE_COLLECT_ENERGY = 32, BASE_PREPARE_TICKS = 100, BASE_RECOVER_TICKS = 1200, BASE_ENERGY_CAPACITY = 32000;
	public static int PREPARE_ENERGY = BASE_PREPARE_ENERGY, RECOVER_ENERGY = BASE_RECOVER_ENERGY, PUMP_ENERGY = BASE_PUMP_ENERGY, COLLECT_ENERGY = BASE_COLLECT_ENERGY, PREPARE_TICKS = BASE_PREPARE_TICKS, RECOVER_TICKS = BASE_RECOVER_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;

	public static void configure(double energy, double time)
	{
		PREPARE_ENERGY = MachineSettings.energy(BASE_PREPARE_ENERGY, energy);
		RECOVER_ENERGY = MachineSettings.energy(BASE_RECOVER_ENERGY, energy);
		PUMP_ENERGY = MachineSettings.energy(BASE_PUMP_ENERGY, energy);
		COLLECT_ENERGY = MachineSettings.energy(BASE_COLLECT_ENERGY, energy);
		PREPARE_TICKS = MachineSettings.time(BASE_PREPARE_TICKS, time);
		RECOVER_TICKS = MachineSettings.time(BASE_RECOVER_TICKS, time);
		ENERGY_CAPACITY = MachineSettings.capacity(BASE_ENERGY_CAPACITY, energy);
	}

	public static final int BATCH = 12000, DEPLETED_CAPACITY = 16000;
	/** The rectifier's insulating oil reserve; it wears with the energy used (OilWear). */
	public static final int OIL_CAPACITY = 4000;
	// Provisional values
	public static final int LOWER_TICKS = 40;
	/** The pump drains 1000 mB a second; one deposit per 2000 mB of effluent with steel plates. */
	public static final int DRAIN_PER_TICK = 50, PUSH_PER_TICK = 100, DEPOSITS_PER_BATCH = BATCH / 2000;
	/** Milestones of the authored Blockbench collection cycle, at 20 ticks per second. */
	public static final int LIFT_START = 10, RAISED = 57, TRAY_IN = 117, CLEANED = 147, CLEANER_RETURN = 152,
			SCRAPED = 182, TRAY_HOME = 233, LOWER_START = 234, LOWERED = 280, TRAY_OUT = 299;
	/** The liquid's steps; LOWER (the plates going back into the full vat) shows as part of the preparation. */
	public static final int PHASE_FILL = 0, PHASE_PREPARE = 1, PHASE_RECOVER = 2, PHASE_DRAIN = 3, PHASE_LOWER = 4;
	/** The five steps the interface shows: fill, prepare, recover, drain, collect. */
	public static final int STEPS = 5, STEP_COLLECT = 4;
	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5,
			STATE_NO_PLATES = 6, STATE_NO_OIL = 7;
	public static final int SLOT_DEPOSIT = 0, SLOT_EFFLUENT_IN = 1, SLOT_EFFLUENT_OUT = 2, SLOT_DEPLETED_IN = 3, SLOT_DEPLETED_OUT = 4;
	/** The six electrode plates, left to right as seen from the front (the model's plate0 .. plate5). */
	public static final int SLOT_PLATE0 = 5, PLATES = 6, SLOTS = SLOT_PLATE0 + PLATES;

	/** The block this part replaced, put back on disassembly. */

	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			switch(slot)
			{
				case SLOT_EFFLUENT_IN:
					FluidStack in = FluidUtil.getFluidContained(stack);
					return in != null && in.getFluid() == INContent.fluidEffluent;
				case SLOT_DEPLETED_IN:
					FluidStack held = FluidUtil.getFluidContained(stack);
					return FluidUtil.getFluidHandler(stack) != null && (held == null || held.getFluid() == INContent.fluidDepletedEffluent);
				default:
					// the plate slots take electrode plates; outputs only take what the machine puts there
					return slot >= SLOT_PLATE0 && ItemElectrode.of(stack) != null;
			}
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return slot >= SLOT_PLATE0 ? 1 : 64;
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
	/** The vat: takes chemical effluent only while it fills; after the recovery it holds the depleted effluent. */
	final FluidTank vat = new FluidTank(BATCH)
	{
		@Override
		public boolean canFillFluidType(FluidStack f)
		{
			return f != null && f.getFluid() == INContent.fluidEffluent;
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
	final FluidTank oil = new FluidTank(OIL_CAPACITY)
	{
		{ setCanDrain(false); }
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && fluid.getFluid() == immersiveatomic.common.INPlantFluids.insulatingOil;
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final OilWear oilWear = new OilWear();
	final FluidTank depleted = new FluidTank(DEPLETED_CAPACITY)
	{
		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	int phase = PHASE_FILL, phaseTicks;
	int[] batchPlateTiers = new int[0];
	/** The collect's tick count: -1 with the platform down, up to TRAY_OUT (plates up and clean, waiting for the vat). */
	int collect = -1;
	/** Deposits the plates hold, set at the end of the recovery by their materials, given at the end of the collect. */
	int batchDeposits;
	int state = STATE_IDLE;
	/** What happened this tick, for the state: something moved, something lacked power, an output was full. */
	boolean progressed, noPower, outputFull, noPlates, noOil, collecting;
	boolean legacyLayout;
	boolean redstoneInverted;
	/** Vat level last tick, to tell when the port is filling it (the pump runs); ticks since it last rose. */
	int lastVat, sinceFilled = FILL_GRACE;
	/** Pipes and buckets fill in spurts: the filling counts as running this long after the level last rose. */
	static final int FILL_GRACE = 20;
	boolean pumping;
	int sentPhase = -1, sentVat = -1, sentCollect = -2, sentPlates = -1;
	boolean panelPowered, sentPowered;
	boolean sentRunning, sentPumping, sentDepleted, sentCollecting;

	// ---------- client ----------
	public int clientPhase = PHASE_FILL, clientPhaseTicks, clientVat, clientCollect = -1;
	public boolean clientRunning, clientPumping, clientCollecting, clientPowered;
	/** The material of each plate slot (0 empty, else ItemElectrode.tier), for the renderer. */
	public int[] clientPlates = new int[PLATES];
	/** Whether the vat holds the depleted effluent (after the recovery) rather than the chemical effluent. */
	public boolean clientDepleted;
	final PumpSound pump = new PumpSound();
	/** The pump stands at the right end, by the depleted effluent port (lower half of the IE pump). */
	static final int PUMP_DX = -2, PUMP_DY = 0, PUMP_DZ = 0;
	/** The plates' hum comes from the power controller, at the back (middle light engineering block). */
	final LoopSound plates = new LoopSound(() -> INSounds.soundMePlatesStart, () -> INSounds.soundMePlatesLoop, () -> INSounds.soundMePlatesStop, PLATES_LOOP_DELAY);
	static final int CABINET_DX = -1, CABINET_DY = 2, CABINET_DZ = 0;
	/** The loop comes in as the 2 s start ends. */
	static final int PLATES_LOOP_DELAY = 40;
	/** The transformer hums from its own middle, at the back, while the plates are under current. */
	final LoopSound transformer = new LoopSound(() -> INSounds.soundMeTransformerStart, () -> INSounds.soundMeTransformerLoop, () -> INSounds.soundMeTransformerStop, 32);
	static final int TRANSFORMER_DX = 0, TRANSFORMER_DY = 1, TRANSFORMER_DZ = -1;
	/** The collect's movements, in order: when each starts (ticks) and its one clip; the next one to play. */
	static final int[] MOVES = {LIFT_START, RAISED, TRAY_IN, CLEANER_RETURN, SCRAPED, LOWER_START};
	int nextMove;
	/** The platform's way down (the LOWER step) plays once. */
	boolean playedLower;

	public TileMetalExtractor()
	{
		vat.setCanDrain(false);
		depleted.setCanFill(false);
		depleted.setCanDrain(true);
	}


	/** The deposit port: only gives the deposit out. */
	class DepositPort implements IItemHandler
	{
		@Override
		public int getSlots()
		{
			return 1;
		}

		@Override
		public ItemStack getStackInSlot(int i)
		{
			return inventory.getStackInSlot(SLOT_DEPOSIT);
		}

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			return stack;
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return inventory.extractItem(SLOT_DEPOSIT, amount, simulate);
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

	final DepositPort depositPort = new DepositPort();
	final IItemHandler platePort = new IItemHandler()
	{
		@Override public int getSlots() { return PLATES; }
		@Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(SLOT_PLATE0 + slot); }
		@Override public int getSlotLimit(int slot) { return 1; }
		@Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
		@Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
		{
			return phase == PHASE_FILL && (collect < 0 || collect >= TRAY_OUT)
					? inventory.insertItem(SLOT_PLATE0 + slot, stack, simulate) : stack;
		}
	};

	@Override
	public boolean isMaster()
	{
		return !legacyLayout && super.isMaster();
	}

	boolean hasLegacyInventory()
	{
		return legacyLayout && dx == 1 && dy == 0 && dz == -2;
	}

	private void restoreLegacyPart()
	{
		if(originalState == null)
			return;
		if(hasLegacyInventory())
			dropContents();
		IBlockState restored = originalState;
		NBTTagCompound tileData = originalNbt;
		BlockMetalExtractor.restoreOldPart(world, pos, restored);
		TileEntity tile = world.getTileEntity(pos);
		if(tile != null && tileData != null)
		{
			tile.readFromNBT(tileData);
			tile.markDirty();
		}
	}

	@Override
	public String boundsName()
	{
		return "metal_extractor";
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		boolean right;
		if(cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
			right = port == MetalExtractorStructure.PORT_EFFLUENT || port == MetalExtractorStructure.PORT_DEPLETED || port == MetalExtractorStructure.PORT_OIL;
		else if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
			right = port == MetalExtractorStructure.PORT_DEPOSIT || port == MetalExtractorStructure.PORT_PLATES;
		else if(cap == CapabilityEnergy.ENERGY)
			right = port == MetalExtractorStructure.PORT_ENERGY;
		else
			return false;
		if(!right)
			return false;
		EnumFacing face = port == MetalExtractorStructure.PORT_ENERGY ? EnumFacing.UP : portWorldFace();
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
			TileMetalExtractor m = getMaster();
			if(m != null)
			{
				if(cap == CapabilityEnergy.ENERGY)
					return CapabilityEnergy.ENERGY.cast(m.energy);
				if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
					return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(getPort() == MetalExtractorStructure.PORT_PLATES ? m.platePort : m.depositPort);
				return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(getPort() == MetalExtractorStructure.PORT_OIL ? m.oil : getPort() == MetalExtractorStructure.PORT_EFFLUENT ? m.vat : m.depleted);
			}
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire): the master, the output ports and the animated parts stay
		if(legacyLayout)
		{
			if(!world.isRemote)
				restoreLegacyPart();
			return;
		}
		if(TickRetire.idle(this, world.isRemote ? isMaster() || isPumpPart() || isCabinetPart() || isTransformerPart() : isMaster() || getPort() == MetalExtractorStructure.PORT_DEPLETED || getPort() == MetalExtractorStructure.PORT_DEPOSIT))
			return;
		if(world.isRemote)
		{
			if(isMaster())
				updateClient();
			else if(isPumpPart())
			{
				TileMetalExtractor m = getMaster();
				pump.update(this, m != null && m.clientPumping);
			}
			else if(isCabinetPart())
			{
				TileMetalExtractor m = getMaster();
				plates.update(this, m != null && m.clientCurrentOn());
			}
			else if(isTransformerPart())
			{
				TileMetalExtractor m = getMaster();
				transformer.update(this, m != null && m.clientCurrentOn());
			}
			return;
		}
		int port = getPort();
		if(port == MetalExtractorStructure.PORT_DEPLETED)
			pushDepleted();
		else if(port == MetalExtractorStructure.PORT_DEPOSIT && world.getTotalWorldTime() % 8 == 0)
			pushDeposit();
		if(isMaster())
		{
			handleContainers();
			int previousEnergy = energy.getEnergyStored();
			process();
			int worn = oilWear.use(previousEnergy - energy.getEnergyStored(), oil.getFluidAmount());
			if(worn > 0)
				oil.drainInternal(worn, true);
			// Operation already powers the panel. Charge its standby draw when no machinery spent energy.
			panelPowered = energy.getEnergyStored() < previousEnergy;
			if(!panelPowered && energy.use(PANEL_ENERGY))
			{
				panelPowered = true;
				markDirty();
			}
			sync();
		}
	}

	// ---------- the batch ----------
	void process()
	{
		int before = state;
		sinceFilled = vat.getFluidAmount() > lastVat ? 0 : Math.min(FILL_GRACE, sinceFilled + 1);
		boolean filling = sinceFilled < FILL_GRACE && phase == PHASE_FILL;
		lastVat = vat.getFluidAmount();
		// The pump only runs to take the liquid out of the vat (the effluent comes in by the port's own pressure)
		pumping = false;
		collecting = false;
		progressed = filling;
		noPower = outputFull = noPlates = noOil = false;
		if(world.isBlockPowered(getTriggerPos()) != redstoneInverted)
		{
			state = STATE_DISABLED;
			if(state != before)
				markDirty();
			return;
		}
		// The plates' cleaning runs beside the liquid's step
		if(collect >= 0 && collect < TRAY_OUT)
			collectTick();
		switch(phase)
		{
			case PHASE_FILL:
				// The plates go back down only into a full vat, once they are clean, and a batch needs all six
				if(vat.getFluidAmount() >= BATCH && (collect < 0 || collect >= TRAY_OUT))
				{
					if(!platesReady())
						noPlates = true;
					else if(oil.getFluidAmount() <= 0)
						noOil = true;
					else
					{
						collect = -1;
						next(PHASE_PREPARE);
					}
				}
				break;
			case PHASE_LOWER:
				if(step(COLLECT_ENERGY, LOWER_TICKS))
				{
					collect = -1;
					next(PHASE_PREPARE);
				}
				break;
			case PHASE_PREPARE:
				if(oil.getFluidAmount() <= 0)
					noOil = true;
				else if(step(PREPARE_ENERGY, PREPARE_TICKS))
					next(PHASE_RECOVER);
				break;
			case PHASE_RECOVER:
				if(oil.getFluidAmount() <= 0)
					noOil = true;
				else if(step(Math.round(RECOVER_ENERGY * energyFactor()), RECOVER_TICKS))
				{
					batchPlateTiers = installedPlateTiers();
					finishPlates();
					// The metals are on the plates: what is left is depleted effluent; it drains while they are cleaned
					vat.setFluid(new FluidStack(INContent.fluidDepletedEffluent, vat.getFluidAmount()));
					next(PHASE_DRAIN);
					collect = 0;
				}
				break;
			case PHASE_DRAIN:
				drain();
				break;
		}
		if(progressed)
			state = STATE_RUNNING;
		else if(noPower)
			state = STATE_NO_POWER;
		else if(outputFull)
			state = STATE_OUTPUT_FULL;
		else if(noPlates)
			state = STATE_NO_PLATES;
		else if(noOil)
			state = STATE_NO_OIL;
		else
			state = phase == PHASE_FILL ? STATE_NO_INPUT : STATE_IDLE;
		if(state != before)
			markDirty();
	}

	// ---------- the electrode plates ----------
	boolean platesReady()
	{
		for(int i = 0; i < PLATES; i++)
			if(ItemElectrode.of(inventory.getStackInSlot(SLOT_PLATE0 + i)) == null)
				return false;
		return true;
	}

	/** The recovery's energy for the plates in place: the average of their materials' (1 = steel). */
	float energyFactor()
	{
		float sum = 0;
		int n = 0;
		for(int i = 0; i < PLATES; i++)
		{
			ItemElectrode e = ItemElectrode.of(inventory.getStackInSlot(SLOT_PLATE0 + i));
			if(e != null)
			{
				sum += e.energy;
				n++;
			}
		}
		return n == 0 ? 1 : sum / n;
	}

	/** End of the recovery: the deposit the plates hold (by their materials), and one batch of wear on each. */
	void finishPlates()
	{
		float yield = 0;
		for(int i = 0; i < PLATES; i++)
		{
			int slot = SLOT_PLATE0 + i;
			ItemStack plate = inventory.getStackInSlot(slot).copy();
			ItemElectrode e = ItemElectrode.of(plate);
			if(e == null)
				continue;
			yield += e.yield * DEPOSITS_PER_BATCH / PLATES;
			if(ItemElectrode.wear(plate))
			{
				inventory.setStackInSlot(slot, ItemStack.EMPTY);
				world.playSound(null, pos, net.minecraft.init.SoundEvents.ENTITY_ITEM_BREAK, net.minecraft.util.SoundCategory.BLOCKS, 0.8F, 0.8F);
			}
			else
				inventory.setStackInSlot(slot, plate);
		}
		batchDeposits = Math.round(yield);
	}

	/** 0 empty, else the plate's material tier, per plate slot. */
	int[] plateTiers()
	{
		return collect >= 0 && collect < TRAY_OUT && batchPlateTiers.length == PLATES ? batchPlateTiers : installedPlateTiers();
	}

	int[] installedPlateTiers()
	{
		int[] t = new int[PLATES];
		for(int i = 0; i < PLATES; i++)
		{
			ItemElectrode e = ItemElectrode.of(inventory.getStackInSlot(SLOT_PLATE0 + i));
			t[i] = e == null ? 0 : e.tier;
		}
		return t;
	}

	/** One tick of the cleaning; the deposit goes to its slot as the tray slides back (it waits there for room). */
	void collectTick()
	{
		ItemStack deposit = new ItemStack(INContent.itemMixedDeposit, Math.max(1, batchDeposits));
		if(collect == SCRAPED && batchDeposits > 0 && !canOutput(SLOT_DEPOSIT, deposit))
		{
			outputFull = true;
			return;
		}
		if(!energy.use(COLLECT_ENERGY))
		{
			noPower = true;
			return;
		}
		if(collect == SCRAPED && batchDeposits > 0)
		{
			output(SLOT_DEPOSIT, deposit);
			batchDeposits = 0;
		}
		collect++;
		collecting = progressed = true;
		markDirty();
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

	/** The pump empties the vat into the depleted effluent tank; once empty, the vat can fill again. */
	void drain()
	{
		if(vat.getFluidAmount() <= 0)
		{
			vat.setFluid(null);
			next(PHASE_FILL);
			return;
		}
		int move = Math.min(DRAIN_PER_TICK, Math.min(vat.getFluidAmount(), depleted.getCapacity() - depleted.getFluidAmount()));
		if(move <= 0)
		{
			outputFull = true;
			return;
		}
		if(!energy.use(PUMP_ENERGY))
		{
			noPower = true;
			return;
		}
		depleted.fillInternal(new FluidStack(INContent.fluidDepletedEffluent, move), true);
		vat.drainInternal(move, true);
		pumping = progressed = true;
	}

	void next(int phase)
	{
		this.phase = phase;
		phaseTicks = 0;
		markDirty();
	}

	// ---------- containers and ports ----------
	/** Bucket slots, like IE's: effluent containers are emptied into the vat (while it fills), empty ones take the depleted effluent. */
	void handleContainers()
	{
		ItemStack in = inventory.getStackInSlot(SLOT_EFFLUENT_IN);
		if(!in.isEmpty() && phase == PHASE_FILL)
		{
			FluidActionResult r = FluidUtil.tryEmptyContainer(ItemHandlerHelper.copyStackWithSize(in, 1), vat, Integer.MAX_VALUE, null, false);
			if(r.isSuccess() && canOutput(SLOT_EFFLUENT_OUT, r.getResult()))
			{
				r = FluidUtil.tryEmptyContainer(ItemHandlerHelper.copyStackWithSize(in, 1), vat, Integer.MAX_VALUE, null, true);
				output(SLOT_EFFLUENT_OUT, r.getResult());
				in.shrink(1);
				inventory.setStackInSlot(SLOT_EFFLUENT_IN, in);
			}
		}
		in = inventory.getStackInSlot(SLOT_DEPLETED_IN);
		if(!in.isEmpty() && depleted.getFluidAmount() > 0)
		{
			FluidActionResult r = FluidUtil.tryFillContainer(ItemHandlerHelper.copyStackWithSize(in, 1), depleted, Integer.MAX_VALUE, null, false);
			if(r.isSuccess() && canOutput(SLOT_DEPLETED_OUT, r.getResult()))
			{
				r = FluidUtil.tryFillContainer(ItemHandlerHelper.copyStackWithSize(in, 1), depleted, Integer.MAX_VALUE, null, true);
				output(SLOT_DEPLETED_OUT, r.getResult());
				in.shrink(1);
				inventory.setStackInSlot(SLOT_DEPLETED_IN, in);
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

	/** The depleted effluent port empties its tank into whatever accepts fluid on its face. */
	void pushDepleted()
	{
		TileMetalExtractor m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null || m.depleted.getFluidAmount() <= 0)
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null || !out.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite()))
			return;
		IFluidHandler target = out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		FluidStack offer = m.depleted.drainInternal(PUSH_PER_TICK, false);
		int taken = offer == null ? 0 : target.fill(offer, true);
		if(taken > 0)
			m.depleted.drainInternal(taken, true);
	}

	/** The deposit port hands the deposit to whatever takes items on its face (conveyor, hopper, chest). */
	void pushDeposit()
	{
		TileMetalExtractor m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null || m.inventory.getStackInSlot(SLOT_DEPOSIT).isEmpty())
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null || !out.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite()))
			return;
		IItemHandler target = out.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		ItemStack one = m.inventory.extractItem(SLOT_DEPOSIT, 1, true);
		if(ItemHandlerHelper.insertItem(target, one, true).isEmpty())
			ItemHandlerHelper.insertItem(target, m.inventory.extractItem(SLOT_DEPOSIT, 1, false), false);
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
		if(getPort() != MetalExtractorStructure.PORT_REDSTONE)
			return false;
		TileMetalExtractor m = getMaster();
		if(m == null)
			return false;
		if(!world.isRemote)
		{
			m.toggleRedstone();
			player.sendStatusMessage(new TextComponentTranslation(m.redstoneInverted ? "chat.immersiveatomic.redstone.inverted" : "chat.immersiveatomic.redstone.normal"), false);
		}
		return true;
	}

	/** The containers in the slots and the deposit drop; fluids and energy are lost. */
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

	// ---------- the moving parts, shared by the renderer and the interface ----------
	static float smooth(float x)
	{
		x = Math.max(0, Math.min(1, x));
		return x * x * (3 - 2 * x);
	}

	/**
	 * How far up the platform is: 0 down in the vat (as modelled), 1 raised. It rises as the collect starts, stays up
	 * (also while the vat fills again) and goes down in the LOWER step. {@code c} is the collect's tick count (-1 none).
	 */
	public static float lift(int phase, float t, float c)
	{
		if(phase == PHASE_LOWER)
			return 1 - smooth(t / LOWER_TICKS);
		if(c < RAISED)
			return smooth((c - LIFT_START) / (RAISED - LIFT_START));
		return c < LOWER_START ? 1 : 1 - smooth((c - LOWER_START) / (LOWERED - LOWER_START));
	}

	/** How far the tray is in under the plates: 0 tucked under the controller (as modelled), 1 in. */
	public static float tray(float c)
	{
		if(c < RAISED || c >= TRAY_HOME)
			return 0;
		if(c < TRAY_IN)
			return smooth((c - RAISED) / (TRAY_IN - RAISED));
		if(c < SCRAPED)
			return 1;
		return 1 - smooth((c - SCRAPED) / (TRAY_HOME - SCRAPED));
	}

	/** How far the cleaner has gone down the plates and back: 0 at their top (as modelled), 1 at their bottom. */
	public static float cleaner(float c)
	{
		if(c < TRAY_IN || c >= SCRAPED)
			return 0;
		if(c < CLEANED)
			return smooth((c - TRAY_IN) / (CLEANED - TRAY_IN));
		return 1 - smooth((c - CLEANER_RETURN) / (SCRAPED - CLEANER_RETURN));
	}

	/** While the cleaner goes down scraping: where it is (0 top, 1 bottom); -1 otherwise. */
	public static float scraper(float c)
	{
		return c >= TRAY_IN && c < CLEANED ? cleaner(c) : -1;
	}

	/** How thick the metal on the plates is, 0..1: it grows while recovering and goes under the cleaner. */
	public static float coat(int phase, float t, float c)
	{
		if(phase == PHASE_RECOVER)
			return Math.min(1, t / RECOVER_TICKS);
		return c >= 0 && c < CLEANED ? 1 : 0;
	}

	/** Length of each timed step, in ticks (the fill and the drain go by the liquid). */
	public static int phaseLength(int phase)
	{
		switch(phase)
		{
			case PHASE_PREPARE: return PREPARE_TICKS;
			case PHASE_RECOVER: return RECOVER_TICKS;
			case PHASE_LOWER: return LOWER_TICKS;
			default: return 0;
		}
	}

	// ---------- for the interface ----------
	public IItemHandler getInventory()
	{
		return inventory;
	}

	/**
	 * vat, vat holds depleted effluent (0/1), depleted tank, energy, phase, phase ticks, state, redstone mode,
	 * collect ticks + 1 (0 = platform down), collecting this tick (0/1), insulating oil.
	 */
	public int[] guiValues()
	{
		FluidStack f = vat.getFluid();
		return new int[]{vat.getFluidAmount(), f != null && f.getFluid() == INContent.fluidDepletedEffluent ? 1 : 0, depleted.getFluidAmount(),
				energy.getEnergyStored(), phase, phaseTicks, state, redstoneInverted ? 1 : 0, collect + 1, collecting ? 1 : 0, oil.getFluidAmount()};
	}

	// ---------- saving and syncing ----------
	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		readPart(nbt);
		legacyLayout = nbt.getInteger("layout") < 1;
		originalState = nbt.hasKey("originalState") ? Block.getStateById(nbt.getInteger("originalState")) : null;
		originalNbt = nbt.hasKey("originalNbt") ? nbt.getCompoundTag("originalNbt") : null;
		if(nbt.hasKey("machine"))
		{
			NBTTagCompound m = nbt.getCompoundTag("machine");
			NBTTagCompound inv = m.getCompoundTag("inventory");
			inv.setInteger("Size", SLOTS);
			inventory.deserializeNBT(inv);
			vat.readFromNBT(m.getCompoundTag("vat"));
			depleted.readFromNBT(m.getCompoundTag("depleted"));
			oil.readFromNBT(m.getCompoundTag("oil"));
			oilWear.energy = m.getInteger("oilWear");
			energy.set(m.getInteger("energy"));
			phase = m.getInteger("phase");
			phaseTicks = m.getInteger("phaseTicks");
			collect = m.hasKey("collect") ? m.getInteger("collect") : -1;
			batchDeposits = m.getInteger("batchDeposits");
			batchPlateTiers = m.getIntArray("batchPlateTiers");
			// The plates only go down into a full vat
			if(phase == PHASE_LOWER && vat.getFluidAmount() < BATCH)
				phase = PHASE_FILL;
			state = m.getInteger("state");
			redstoneInverted = m.getBoolean("redstoneInverted");
			lastVat = vat.getFluidAmount();
		}
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		writePart(nbt);
		if(!legacyLayout)
			nbt.setInteger("layout", 1);
		if(originalState != null)
			nbt.setInteger("originalState", Block.getStateId(originalState));
		if(originalNbt != null)
			nbt.setTag("originalNbt", originalNbt);
		if(isMaster() || hasLegacyInventory())
		{
			NBTTagCompound m = new NBTTagCompound();
			m.setTag("inventory", inventory.serializeNBT());
			m.setTag("vat", vat.writeToNBT(new NBTTagCompound()));
			m.setTag("depleted", depleted.writeToNBT(new NBTTagCompound()));
			m.setTag("oil", oil.writeToNBT(new NBTTagCompound()));
			m.setInteger("oilWear", oilWear.energy);
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("phase", phase);
			m.setInteger("phaseTicks", phaseTicks);
			m.setInteger("collect", collect);
			m.setInteger("batchDeposits", batchDeposits);
			m.setIntArray("batchPlateTiers", batchPlateTiers);
			m.setInteger("state", state);
			m.setBoolean("redstoneInverted", redstoneInverted);
			nbt.setTag("machine", m);
		}
		return nbt;
	}

	/** The client needs the part (which block of the structure, how it is turned) and, on the master, the batch. */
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
		if(!legacyLayout)
			nbt.setInteger("layout", 1);
		if(isMaster())
		{
			FluidStack f = vat.getFluid();
			nbt.setInteger("phase", phase);
			nbt.setInteger("phaseTicks", phaseTicks);
			nbt.setBoolean("running", state == STATE_RUNNING);
			nbt.setBoolean("powered", panelPowered);
			nbt.setBoolean("pumping", pumping);
			nbt.setInteger("vat", vat.getFluidAmount());
			nbt.setBoolean("depleted", f != null && f.getFluid() == INContent.fluidDepletedEffluent);
			nbt.setInteger("collect", collect);
			nbt.setBoolean("collecting", collecting);
			nbt.setIntArray("plates", plateTiers());
		}
	}

	void readClient(NBTTagCompound nbt)
	{
		readPart(nbt);
		legacyLayout = nbt.getInteger("layout") < 1;
		if(!nbt.hasKey("phase"))
			return;
		int p = nbt.getInteger("phase");
		// The client counts the ticks of a step itself; the server's count only corrects it on a new step or a drift
		if(p != clientPhase || Math.abs(nbt.getInteger("phaseTicks") - clientPhaseTicks) > 4)
			clientPhaseTicks = nbt.getInteger("phaseTicks");
		clientPhase = p;
		clientRunning = nbt.getBoolean("running");
		clientPowered = nbt.getBoolean("powered");
		clientPumping = nbt.getBoolean("pumping");
		clientVat = nbt.getInteger("vat");
		clientDepleted = nbt.getBoolean("depleted");
		int c = nbt.getInteger("collect");
		if(c < 0 || clientCollect < 0 || Math.abs(c - clientCollect) > 4)
			clientCollect = c;
		clientCollecting = nbt.getBoolean("collecting");
		if(nbt.getIntArray("plates").length == PLATES)
			clientPlates = nbt.getIntArray("plates");
	}

	/**
	 * Sent when the step, the running, the pump or the cleaning change, the vat moves 250 mB, and every 2 s during a
	 * timed step or the cleaning.
	 */
	void sync()
	{
		boolean running = state == STATE_RUNNING;
		boolean dep = vat.getFluid() != null && vat.getFluid().getFluid() == INContent.fluidDepletedEffluent;
		boolean collectChanged = (collect < 0) != (sentCollect < 0) || collect >= TRAY_OUT && sentCollect < TRAY_OUT;
		int[] tiers = plateTiers();
		int plates = 0;
		for(int t : tiers)
			plates = plates * 4 + t;
		if(phase != sentPhase || panelPowered != sentPowered || running != sentRunning || pumping != sentPumping || dep != sentDepleted || Math.abs(vat.getFluidAmount() - sentVat) >= 250
				|| vat.getFluidAmount() != sentVat && (vat.getFluidAmount() == 0 || vat.getFluidAmount() == BATCH)
				|| collectChanged || collecting != sentCollecting || plates != sentPlates
				|| world.getTotalWorldTime() % 40 == 0 && (phaseLength(phase) > 0 || collecting))
		{
			sentCollect = collect;
			sentCollecting = collecting;
			sentPlates = plates;
			sentPhase = phase;
			sentRunning = running;
			sentPowered = panelPowered;
			sentPumping = pumping;
			sentDepleted = dep;
			sentVat = vat.getFluidAmount();
			IBlockState st = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, st, st, 2);
		}
	}

	void updateClient()
	{
		if(clientRunning && clientPhaseTicks < phaseLength(clientPhase))
			clientPhaseTicks++;
		if(clientCollecting && clientCollect >= 0 && clientCollect < TRAY_OUT)
			clientCollect++;
		// Each movement of the collect plays its clip once as it starts (not the ones long past, when the chunk loads late)
		if(clientCollect < 0)
			nextMove = 0;
		else if(clientCollecting)
			while(nextMove < MOVES.length && clientCollect >= MOVES[nextMove])
			{
				if(clientCollect - MOVES[nextMove] <= 2)
					LoopSound.play(this, moveSound(nextMove));
				nextMove++;
			}
		if(clientPhase == PHASE_LOWER && !playedLower && clientPhaseTicks < 10)
			LoopSound.play(this, INSounds.soundMePlatformDown);
		playedLower = clientPhase == PHASE_LOWER;
	}

	static net.minecraft.util.SoundEvent moveSound(int move)
	{
		switch(move)
		{
			case 0: return INSounds.soundMePlatformUp;
			case 1: return INSounds.soundMeTrayIn;
			case 2: return INSounds.soundMeCleanerDown;
			case 3: return INSounds.soundMeCleanerUp;
			case 4: return INSounds.soundMeTrayOut;
			default: return INSounds.soundMePlatformDown;
		}
	}

	// ---------- client: sound ----------
	/** Ticks to drain one batch. */
	static int batchDrainTicks()
	{
		return BATCH / DRAIN_PER_TICK;
	}

	/** Energy of one batch: prepare, recover, the pump draining, the cleaning, the plates going back down. */
	public static int batchEnergy(immersiveatomic.common.item.ItemElectrode plate)
	{
		return PREPARE_ENERGY * PREPARE_TICKS + Math.round(RECOVER_ENERGY * plate.energy) * RECOVER_TICKS
				+ PUMP_ENERGY * batchDrainTicks() + COLLECT_ENERGY * (TRAY_OUT + LOWER_TICKS);
	}

	/** Ticks of one batch, the fill aside: prepare, recover, drain and cleaning together, the plates going down. */
	public static int batchTicks()
	{
		return PREPARE_TICKS + RECOVER_TICKS + Math.max(batchDrainTicks(), TRAY_OUT)
				+ LOWER_TICKS;
	}

	boolean isPumpPart()
	{
		return dx == PUMP_DX && dy == PUMP_DY && dz == PUMP_DZ;
	}

	boolean isCabinetPart()
	{
		return dx == CABINET_DX && dy == CABINET_DY && dz == CABINET_DZ;
	}

	boolean isTransformerPart()
	{
		return dx == TRANSFORMER_DX && dy == TRANSFORMER_DY && dz == TRANSFORMER_DZ;
	}

	/** Client, on the master: whether the plates are under current. */
	boolean clientCurrentOn()
	{
		return clientRunning && (clientPhase == PHASE_PREPARE || clientPhase == PHASE_RECOVER);
	}

	/** IE's looping tile sound asks this every 2 s and ends the loop when it is false. */
	@Override
	public boolean shoudlPlaySound(String sound)
	{
		if(isPumpPart())
			return pump.shouldPlay(this, sound);
		if(isTransformerPart())
			return transformer.shouldPlay(this, sound);
		return isCabinetPart() && plates.shouldPlay(this, sound);
	}

	void stopSound()
	{
		if(world == null || !world.isRemote)
			return;
		if(isPumpPart())
			pump.stop(this);
		else if(isCabinetPart())
			plates.stop(this);
		else if(isTransformerPart())
			transformer.stop(this);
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

	/** The master draws the whole machine; the platform's connectors stand almost a block above the structure. */
	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		return isMaster() ? new AxisAlignedBB(pos.add(-4, -1, -4), pos.add(5, 7, 5)) : super.getRenderBoundingBox();
	}
}
