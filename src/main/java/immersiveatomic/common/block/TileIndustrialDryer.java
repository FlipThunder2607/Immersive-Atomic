package immersiveatomic.common.block;

import java.util.function.Supplier;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IASounds;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.item.ItemConcentrateDrum;
import immersiveatomic.common.multiblock.IndustrialDryerStructure;
import immersiveatomic.common.multiblock.MultiblockIndustrialDryer;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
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
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * One part of a formed Industrial Dryer (redone 24/12/2026): wet concentrate in, yellowcake and part of its water out.
 *
 * The chamber's heat is kept between batches: it only dries hot, heats up first when it is not, and cools slowly while it stands. The
 * heaters run on energy, or on steam while there is any. Stripping solution, if there is any, washes the vapour's dust back: every
 * FINES_EVERY washed batches give one more yellowcake. Without power the batch waits where it was; it is never lost.
 *
 * The drums: a conveyor takes the empty ones under the filling hood, where they take the yellowcake, and on, full, to the other end.
 */
public class TileIndustrialDryer extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	public static final int WET_PER_BATCH = 8, YELLOWCAKE_PER_BATCH = 8, WATER_PER_BATCH = 750, SOLUTION_PER_BATCH = 500, STEAM_PER_TICK = 1;
	/** Washed batches whose dust makes one more yellowcake. */
	public static final int FINES_EVERY = 4;
	/** Base numbers, scaled by the config (configure, called by MachineSettings): the motors, all the time; and the heaters, heating up and holding the heat. */
	static final int BASE_MOTOR_ENERGY = 8, BASE_HEAT_ENERGY = 64, BASE_HOLD_ENERGY = 16, BASE_HEAT_TICKS = 200, BASE_DRY_TICKS = 1800, BASE_ENERGY_CAPACITY = 16000;
	public static int MOTOR_ENERGY = BASE_MOTOR_ENERGY, HEAT_ENERGY = BASE_HEAT_ENERGY, HOLD_ENERGY = BASE_HOLD_ENERGY, HEAT_TICKS = BASE_HEAT_TICKS, DRY_TICKS = BASE_DRY_TICKS,
			ENERGY_CAPACITY = BASE_ENERGY_CAPACITY, WATER_CAPACITY = 16000, PUSH_PER_TICK = 100, IDLE_ENERGY = 1;
	public static final int SUPPLY_CAPACITY = 4000, LOAD_TICKS = 80, DISCHARGE_TICKS = 320, COOL_TICKS = 2400;

	public static void configure(IAConfig.CycleMachine c)
	{
		MOTOR_ENERGY = MachineSettings.energy(BASE_MOTOR_ENERGY, c.energyModifier);
		HEAT_ENERGY = MachineSettings.energy(BASE_HEAT_ENERGY, c.energyModifier);
		HOLD_ENERGY = MachineSettings.energy(BASE_HOLD_ENERGY, c.energyModifier);
		HEAT_TICKS = MachineSettings.time(BASE_HEAT_TICKS, c.timeModifier);
		DRY_TICKS = MachineSettings.time(BASE_DRY_TICKS, c.timeModifier);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, c.energyModifier);
		WATER_CAPACITY = c.tankCapacity;
		PUSH_PER_TICK = c.outputRate;
		IDLE_ENERGY = c.idleEnergy;
	}

	/** Ticks of a batch in a hot chamber. */
	public static int batchTicks()
	{
		return LOAD_TICKS + DRY_TICKS + DISCHARGE_TICKS;
	}

	/** Chamber temperature, °C: at rest, and drying. */
	public static final int COLD = 20, HOT = 140;
	public static final int PHASE_LOAD = 0, PHASE_DRY = 1, PHASE_DISCHARGE = 2;
	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5, STATE_HEATING = 6;
	/** The drums: waiting on the conveyor (empty ones, up to a stack, or a partly filled one, which is topped up), under the hood, full. */
	public static final int SLOT_WET = 0, SLOT_YELLOWCAKE = 1, SLOT_DRUM_EMPTY = 2, SLOT_DRUM_FILLING = 3, SLOT_DRUM_FULL = 4, SLOTS = 5;
	/** The drum at the hood: none, on its way there, under it, taking yellowcake, on its way out. */
	public static final int DRUM_NONE = 0, DRUM_ARRIVING = 1, DRUM_FILLING = 2, DRUM_POURING = 3, DRUM_LEAVING = 4;
	/** While it pours, one yellowcake goes into the drum every DRUM_POUR_EVERY ticks. */
	public static final int DRUM_ARRIVE_TICKS = 80, DRUM_LEAVE_TICKS = 30, DRUM_POUR_EVERY = 8;

	@Override
	protected Layout layout()
	{
		return MultiblockIndustrialDryer.instance;
	}

	@Override
	public TileIndustrialDryer getMaster()
	{
		return (TileIndustrialDryer)master();
	}

	@Override
	public String boundsName()
	{
		return "industrial_dryer";
	}

	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return slot == SLOT_WET ? stack.getItem() == IAContent.itemWetConcentrate : slot == SLOT_DRUM_EMPTY && ItemConcentrateDrum.canTakeMore(stack);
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

	/** A tank that marks the machine to be saved; with a fluid, it takes only that one in (by name: it may be another mod's) and gives none back. */
	class Tank extends FluidTank
	{
		final Supplier<Fluid> only;

		Tank(int capacity, Supplier<Fluid> only)
		{
			super(capacity);
			this.only = only;
			setCanFill(only != null);
			setCanDrain(only == null);
		}

		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return canFill() && fluid.getFluid().getName().equals(only.get().getName());
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	}

	final Tank water = new Tank(WATER_CAPACITY, null), steam = new Tank(SUPPLY_CAPACITY, () -> IAContent.fluidSteam), solution = new Tank(SUPPLY_CAPACITY, () -> IAContent.fluidStrippingSolution);
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	int phase = PHASE_LOAD, phaseTicks, state = STATE_IDLE;
	/** The chamber's heat, 0 to 1. */
	float heat;
	/** Whether the batch under way is washed, and the washed batches whose dust is still in the scrubber. */
	boolean washing;
	int fines;
	/** This tick: whether there was any energy (the lamps), and whether the heaters ran on it. */
	boolean fed, electric;
	boolean redstoneInverted;
	int drumState = DRUM_NONE, drumTicks;
	int sent = -1;

	// ---------- client ----------
	public int clientState, clientPhase, clientDrum;
	public boolean clientPowered, clientHeating;
	/** The step whose one-off sound (load, discharge) was last heard; -1 until the server's first word. */
	int heardPhase = -1;
	/** The fan's turn and speed, and the heaters' glow, 0 to 1. */
	public float turn, speed, glow;
	private AxisAlignedBB renderBox;

	/** Where each sound plays: the elevator's foot, a heater, the middle of the chamber, the filling hood. */
	static final int[] FEED_PART = {0, 0, -1}, HEATER_PART = {-5, 0, 1}, CHAMBER_PART = {-3, 1, 1}, HOOD_PART = {-2, 0, 5};
	/** The loops come in as their starts end (heaters 1.5 s, paddles 3 s). */
	final LoopSound heaterSound = new LoopSound(() -> IASounds.soundDryerHeatStart, () -> IASounds.soundDryerHeatLoop, () -> IASounds.soundDryerHeatStop, 86);
	final LoopSound paddleSound = new LoopSound(() -> IASounds.soundDryerDryStart, () -> IASounds.soundDryerDryLoop, () -> IASounds.soundDryerDryStop, 69);
	final LoopSound fillSound = new LoopSound(() -> IASounds.soundDryerFillStart, () -> IASounds.soundDryerFillLoop, () -> IASounds.soundDryerFillStop, 10);

	// ---------- ports ----------
	/** An item port: one slot, in or out. */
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

	/** The yellowcake's port: the full drums first, then the loose yellowcake, but that only while there are no drums to put it in. */
	class YellowcakePort extends ItemPort
	{
		YellowcakePort()
		{
			super(SLOT_YELLOWCAKE, false);
		}

		@Override
		public int getSlots()
		{
			return 2;
		}

		@Override
		public ItemStack getStackInSlot(int i)
		{
			return i == 0 ? beltPort.getStackInSlot(0) : drumsInUse() ? ItemStack.EMPTY : super.getStackInSlot(0);
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return i == 0 ? beltPort.extractItem(0, amount, simulate) : drumsInUse() ? ItemStack.EMPTY : super.extractItem(0, amount, simulate);
		}
	}

	final ItemPort wetPort = new ItemPort(SLOT_WET, true), drumPort = new ItemPort(SLOT_DRUM_EMPTY, true), beltPort = new ItemPort(SLOT_DRUM_FULL, false), yellowcakePort = new YellowcakePort();

	boolean drumsInUse()
	{
		return !inventory.getStackInSlot(SLOT_DRUM_EMPTY).isEmpty() || !inventory.getStackInSlot(SLOT_DRUM_FILLING).isEmpty();
	}

	ItemPort itemPort(int port)
	{
		switch(port)
		{
			case IndustrialDryerStructure.PORT_WET: return wetPort;
			case IndustrialDryerStructure.PORT_DRUM: return drumPort;
			case IndustrialDryerStructure.PORT_YELLOWCAKE: return yellowcakePort;
			case IndustrialDryerStructure.PORT_BELT: return beltPort;
			default: return null;
		}
	}

	FluidTank portTank(int port)
	{
		switch(port)
		{
			case IndustrialDryerStructure.PORT_WATER: return water;
			case IndustrialDryerStructure.PORT_STEAM: return steam;
			case IndustrialDryerStructure.PORT_SOLUTION: return solution;
			default: return null;
		}
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		if(cap == CapabilityEnergy.ENERGY)          // the socket on the cabinet's roof
			return port == IndustrialDryerStructure.PORT_ENERGY && (side == null || side == EnumFacing.UP);
		return (cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && portTank(port) != null || cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && itemPort(port) != null)
				&& (side == null || side == portWorldFace());
	}

	@Override
	public boolean hasCapability(Capability<?> cap, EnumFacing side)
	{
		return portServes(cap, side) && getMaster() != null || super.hasCapability(cap, side);
	}

	@Override
	public <T> T getCapability(Capability<T> cap, EnumFacing side)
	{
		TileIndustrialDryer m = portServes(cap, side) ? getMaster() : null;
		if(m == null)
			return super.getCapability(cap, side);
		if(cap == CapabilityEnergy.ENERGY)
			return CapabilityEnergy.ENERGY.cast(m.energy);
		return cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(m.itemPort(getPort()))
				: CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.portTank(getPort()));
	}

	static boolean isOutlet(int port)
	{
		return port == IndustrialDryerStructure.PORT_WATER || port == IndustrialDryerStructure.PORT_YELLOWCAKE || port == IndustrialDryerStructure.PORT_BELT;
	}

	/** The output ports push into what stands in front of them: a pipe, a chest, a conveyor. */
	void push()
	{
		TileIndustrialDryer m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null)
			return;
		ItemPort items = m.itemPort(getPort());
		if(items == null ? m.water.getFluidAmount() <= 0 : items.extractItem(0, 1, true).isEmpty() && (items.getSlots() < 2 || items.extractItem(1, 1, true).isEmpty()))
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null)
			return;
		if(items == null)
		{
			IFluidHandler target = out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
			int taken = target == null ? 0 : target.fill(m.water.drainInternal(PUSH_PER_TICK, false), true);
			if(taken > 0)
				m.water.drainInternal(taken, true);
			return;
		}
		IItemHandler target = out.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
		for(int i = 0; target != null && i < items.getSlots(); i++)
		{
			ItemStack one = items.extractItem(i, 1, true);
			if(!one.isEmpty() && ItemHandlerHelper.insertItem(target, one, true).isEmpty())
			{
				ItemHandlerHelper.insertItem(target, items.extractItem(i, 1, false), false);
				return;
			}
		}
	}

	// ---------- each tick ----------
	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire)
		boolean outlet = isOutlet(getPort());
		if(TickRetire.idle(this, isMaster() || (world.isRemote ? isPart(HEATER_PART) || isPart(CHAMBER_PART) || isPart(HOOD_PART) : outlet)))
			return;
		if(world.isRemote)
		{
			TileIndustrialDryer m = getMaster();
			if(isMaster())
				updateClient();
			else if(isPart(HEATER_PART))
				heaterSound.update(this, m != null && m.clientHeating && (m.clientState == STATE_HEATING || m.clientState == STATE_RUNNING));
			else if(isPart(CHAMBER_PART))
				paddleSound.update(this, m != null && m.clientWorking() && m.clientPhase == PHASE_DRY);
			else if(isPart(HOOD_PART))
				fillSound.update(this, m != null && m.clientDrum == DRUM_POURING);
			return;
		}
		if(outlet && world.getTotalWorldTime() % (getPort() == IndustrialDryerStructure.PORT_WATER ? 1 : 8) == 0)
			push();
		if(isMaster())
		{
			process();
			loadDrums();
			if(sent != clientKey())
			{
				sent = clientKey();
				IBlockState st = world.getBlockState(pos);
				world.notifyBlockUpdate(pos, st, st, 2);
			}
		}
	}

	/** What the client is told of, all in one number: it changes only from step to step. */
	private int clientKey()
	{
		return ((((state * 4 + phase) * 8 + drumState) * 4 + drumsWaiting()) * 2 + (fed ? 1 : 0)) * 2 + (electric ? 1 : 0);
	}

	// ---------- the batch ----------
	/** The chamber heats up on its own, with nothing in yet, and stays hot while it waits: it is ready when the concentrate comes. */
	void process()
	{
		int before = state;
		fed = energy.getEnergyStored() > 0;
		electric = false;
		boolean worked = false;
		if(signalled() != redstoneInverted)
			state = STATE_DISABLED;
		else if(phase != PHASE_LOAD || phaseTicks > 0 || canStart())
		{
			boolean drying = phase == PHASE_DRY;
			worked = drying ? dry() : energy.use(MOTOR_ENERGY);
			state = !worked ? STATE_NO_POWER : drying && heat < 1 ? STATE_HEATING : STATE_RUNNING;
			if(worked && !drying)
				move();
		}
		else        // canStart() set the state
		{
			float hotter = hotter(heat, HEAT_TICKS);
			boolean heating = hotter < 1, hasSteam = heating && steam.getFluidAmount() >= STEAM_PER_TICK;
			worked = energy.use(hasSteam ? IDLE_ENERGY : heating ? HEAT_ENERGY : HOLD_ENERGY);
			if(worked)
			{
				if(hasSteam)
					steam.drainInternal(STEAM_PER_TICK, true);
				electric = !hasSteam;
				heat = hotter;
				if(heating)
					state = STATE_HEATING;
			}
			else
				state = STATE_NO_POWER;
		}
		if(!worked)
		{
			heat = Math.max(0, heat - 1F / COOL_TICKS);
			if(state != STATE_NO_POWER)
				energy.use(IDLE_ENERGY);
		}
		if(state != before || worked || heat > 0)
			markDirty();
	}

	/** Whether the batch to load would be washed: only then can it bring one more yellowcake. */
	private boolean canWash()
	{
		return solution.getFluidAmount() >= SOLUTION_PER_BATCH;
	}

	/** A batch starts only with room for all it gives, so it never stops half way; it sets the state when it cannot. */
	boolean canStart()
	{
		int cakes = YELLOWCAKE_PER_BATCH + (fines + (canWash() ? 1 : 0) >= FINES_EVERY ? 1 : 0);
		if(inventory.getStackInSlot(SLOT_WET).getCount() < WET_PER_BATCH)
			state = STATE_NO_INPUT;
		else if(water.getCapacity() - water.getFluidAmount() < WATER_PER_BATCH || inventory.getStackInSlot(SLOT_YELLOWCAKE).getCount() + cakes > 64)
			state = STATE_OUTPUT_FULL;
		else
			return true;
		return false;
	}

	/** A tick of loading (the batch and its wash are taken at the start) or of discharging (the yellowcake is there at the end). */
	private void move()
	{
		if(phase == PHASE_LOAD && phaseTicks == 0)
		{
			inventory.extractItem(SLOT_WET, WET_PER_BATCH, false);
			washing = canWash();
			if(washing)
				solution.drainInternal(SOLUTION_PER_BATCH, true);
		}
		if(++phaseTicks < (phase == PHASE_LOAD ? LOAD_TICKS : DISCHARGE_TICKS))
			return;
		if(phase == PHASE_DISCHARGE)
		{
			int extra = fines >= FINES_EVERY ? 1 : 0;
			fines -= extra * FINES_EVERY;
			inventory.setStackInSlot(SLOT_YELLOWCAKE, new ItemStack(IAContent.itemYellowcake, inventory.getStackInSlot(SLOT_YELLOWCAKE).getCount() + YELLOWCAKE_PER_BATCH + extra));
		}
		phase = phase == PHASE_LOAD ? PHASE_DRY : PHASE_LOAD;
		phaseTicks = 0;
	}

	/** A tick of heating up, or of drying once hot; false without the power for it. With steam the energy only turns the motors. */
	private boolean dry()
	{
		float hotter = hotter(heat, HEAT_TICKS);
		boolean cold = hotter < 1, hasSteam = steam.getFluidAmount() >= STEAM_PER_TICK;
		if(!energy.use(MOTOR_ENERGY + (hasSteam ? 0 : cold ? HEAT_ENERGY : HOLD_ENERGY)))
			return false;
		if(hasSteam)
			steam.drainInternal(STEAM_PER_TICK, true);
		electric = !hasSteam;
		heat = hotter;
		if(cold)
			return true;
		// the water comes evenly as it dries
		int out = WATER_PER_BATCH * (phaseTicks + 1) / DRY_TICKS - WATER_PER_BATCH * phaseTicks / DRY_TICKS;
		if(out > 0)
			water.fillInternal(new FluidStack(FluidRegistry.WATER, out), true);
		if(++phaseTicks >= DRY_TICKS)
		{
			if(washing)
				fines++;
			washing = false;
			phase = PHASE_DISCHARGE;
			phaseTicks = 0;
		}
		return true;
	}

	@Override
	public float arrowDone()
	{
		return ((phase == PHASE_LOAD ? 0 : phase == PHASE_DRY ? LOAD_TICKS : LOAD_TICKS + DRY_TICKS) + phaseTicks) / (float)batchTicks();
	}

	// ---------- the drums ----------
	/** Drums the client shows waiting on the conveyor: there is room for two. */
	private int drumsWaiting()
	{
		return Math.min(2, inventory.getStackInSlot(SLOT_DRUM_EMPTY).getCount());
	}

	void loadDrums()
	{
		ItemStack drum = inventory.getStackInSlot(SLOT_DRUM_FILLING);
		if(drumState == DRUM_LEAVING)
		{
			if(++drumTicks >= DRUM_LEAVE_TICKS)
				drumState = DRUM_NONE;
			return;
		}
		if(drum.isEmpty())
		{
			drumState = DRUM_NONE;
			if(inventory.getStackInSlot(SLOT_DRUM_EMPTY).isEmpty())
				return;
			inventory.setStackInSlot(SLOT_DRUM_FILLING, inventory.extractItem(SLOT_DRUM_EMPTY, 1, false));
			drumState = DRUM_ARRIVING;
			drumTicks = 0;
			return;
		}
		if(drumState == DRUM_ARRIVING && ++drumTicks < DRUM_ARRIVE_TICKS)
			return;
		if(drumState != DRUM_POURING)
			drumState = DRUM_FILLING;
		int n = ItemConcentrateDrum.contents(drum);
		if(n >= TileConcentrateDrum.CAPACITY)
		{
			drumState = DRUM_FILLING;
			if(!inventory.getStackInSlot(SLOT_DRUM_FULL).isEmpty())
				return;
			inventory.setStackInSlot(SLOT_DRUM_FULL, drum);
			inventory.setStackInSlot(SLOT_DRUM_FILLING, ItemStack.EMPTY);
			world.playSound(null, partPos(HOOD_PART), SoundEvents.BLOCK_METAL_PLACE, SoundCategory.BLOCKS, .7F, .6F);
			drumState = DRUM_LEAVING;
			drumTicks = 0;
			return;
		}
		if(inventory.getStackInSlot(SLOT_YELLOWCAKE).isEmpty())
		{
			drumState = DRUM_FILLING;
			return;
		}
		if(drumState != DRUM_POURING)
		{
			drumState = DRUM_POURING;
			drumTicks = 0;
		}
		if(drumTicks++ % DRUM_POUR_EVERY != 0)
			return;
		inventory.extractItem(SLOT_YELLOWCAKE, 1, false);
		inventory.setStackInSlot(SLOT_DRUM_FILLING, ItemConcentrateDrum.withContents(n + 1));
	}

	/** The drums' places along the conveyor (the model's X): under the hood, the two that wait; where they come in and go out; their step a tick. */
	static final float[] DRUM_AT = {-59, -6, 46};
	static final float DRUM_IN = 64.5F, DRUM_OUT = -65.5F, DRUM_STEP = 1.55F, DRUM_GAP = 15;
	/** Client: the drums on the conveyor, the first one the furthest along, now and a tick ago; the one that leaves (NaN: none). */
	final float[] drumX = new float[3], drumWas = new float[3];
	int drums;
	float leaving = Float.NaN, leavingWas;
	int clientWaiting;
	public boolean beltRuns;

	/** How many drums show, and the first one's place: the hood's stays free while no drum is on its way there. */
	private int drumsShown()
	{
		return clientWaiting + firstPlace(1, 0);
	}

	private int firstPlace(int atHood, int behind)
	{
		return clientDrum == DRUM_NONE || clientDrum == DRUM_LEAVING ? behind : atHood;
	}

	private void moveDrums()
	{
		System.arraycopy(drumX, 0, drumWas, 0, drums);
		leavingWas = leaving;
		beltRuns = false;
		if(!Float.isNaN(leaving))
		{
			beltRuns = true;
			leaving -= DRUM_STEP;
			if(leaving <= DRUM_OUT)
				leaving = Float.NaN;
		}
		int shown = Math.min(3, drumsShown());
		drums = Math.min(drums, shown);
		if(drums < shown && (drums == 0 || drumX[drums - 1] <= DRUM_IN - DRUM_GAP))
			drumX[drums] = drumWas[drums++] = DRUM_IN;
		for(int i = 0; i < drums; i++)
		{
			float to = DRUM_AT[Math.min(2, i + firstPlace(0, 1))];
			if(drumX[i] > to)
			{
				drumX[i] = Math.max(to, drumX[i] - DRUM_STEP);
				beltRuns = true;
			}
		}
	}

	/** The drums to draw, by their place along the conveyor (NaN: none there); the last one is on its way out. */
	public static final int DRUMS_SHOWN = 4;

	public float drumAt(int i, float partialTicks)
	{
		if(i == 3)
			return leavingWas + (leaving - leavingWas) * partialTicks;
		return i < drums ? drumWas[i] + (drumX[i] - drumWas[i]) * partialTicks : Float.NaN;
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		TileIndustrialDryer m = getPort() == IndustrialDryerStructure.PORT_REDSTONE ? getMaster() : null;
		if(m == null)
			return false;
		if(!world.isRemote)
		{
			m.redstoneInverted = !m.redstoneInverted;
			m.markDirty();
			player.sendStatusMessage(new TextComponentTranslation(m.redstoneInverted ? "chat.immersiveatomic.redstone.inverted" : "chat.immersiveatomic.redstone.normal"), false);
		}
		return true;
	}

	/** Whether there is a batch in the chamber. */
	boolean loaded()
	{
		return phase != PHASE_LOAD || phaseTicks > 0;
	}

	/** The items drop, the batch in the chamber too, still wet; fluids and energy are lost. */
	@Override
	public void dropContents()
	{
		if(loaded())
			Block.spawnAsEntity(world, pos, new ItemStack(IAContent.itemWetConcentrate, WET_PER_BATCH));
		phase = PHASE_LOAD;
		phaseTicks = 0;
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

	/** Water, steam, stripping solution, energy, and the chamber's heat in thousandths. */
	public int[] guiValues()
	{
		return new int[]{water.getFluidAmount(), steam.getFluidAmount(), solution.getFluidAmount(), energy.getEnergyStored(), Math.round(heat * 1000)};
	}

	// ---------- client ----------
	/** The motors turn: on a batch, also while the chamber heats up with one inside. */
	private boolean clientWorking()
	{
		return clientState == STATE_RUNNING || clientState == STATE_HEATING && clientPhase == PHASE_DRY;
	}

	private void updateClient()
	{
		boolean working = clientWorking();
		speed = working ? Math.min(1, speed + .04F) : Math.max(0, speed - .04F);
		turn = (turn + speed / 10) % 1;
		glow = clientHeating ? Math.min(1, glow + .025F) : Math.max(0, glow - .0125F);
		moveDrums();
		immersiveatomic.client.ChimneyEffects.dryer(this, working && clientPhase == PHASE_DRY, clientDrum == DRUM_POURING);
		if(!working || heardPhase == clientPhase)
			return;
		heardPhase = clientPhase;
		if(clientPhase == PHASE_LOAD)
			playAt(FEED_PART, IASounds.soundDryerLoad);
		else if(clientPhase == PHASE_DISCHARGE)
			playAt(HOOD_PART, IASounds.soundDryerDischarge);
	}

	private BlockPos partPos(int[] part)
	{
		return layout().toWorld(getTriggerPos(), facing, mirrored, part[0], part[1], part[2]);
	}

	private void playAt(int[] part, SoundEvent sound)
	{
		BlockPos p = partPos(part);
		world.playSound(p.getX() + .5, p.getY() + .5, p.getZ() + .5, sound, SoundCategory.BLOCKS, 1, 1, false);
	}

	/** World point of a point of the Blockbench model, in its units. */
	public Vec3d modelPoint(double x, double y, double z)
	{
		int turns = layout().turns(facing);
		int[] ex = layout().rotate(1, 0, turns, mirrored), ez = layout().rotate(0, 1, turns, mirrored);
		double u = (z + 48) / 16 - 5.5, v = (72 - x) / 16 - 3.5;       // from the trigger's middle, reference orientation
		BlockPos t = getTriggerPos();
		return new Vec3d(t.getX() + .5 + ex[0] * u + ez[0] * v, t.getY() + y / 16 - 1, t.getZ() + .5 + ex[1] * u + ez[1] * v);
	}

	/** IE's looping tile sound asks this every 2 s and ends the loop when it is false. */
	@Override
	public boolean shoudlPlaySound(String sound)
	{
		LoopSound s = ownSound();
		return s != null && s.shouldPlay(this, sound);
	}

	private LoopSound ownSound()
	{
		return isPart(HEATER_PART) ? heaterSound : isPart(CHAMBER_PART) ? paddleSound : isPart(HOOD_PART) ? fillSound : null;
	}

	private void stopSound()
	{
		LoopSound s = world != null && world.isRemote ? ownSound() : null;
		if(s != null)
			s.stop(this);
	}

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
			inventory.deserializeNBT(m.getCompoundTag("inventory"));
			readTank(water, m.getCompoundTag("water"));
			readTank(steam, m.getCompoundTag("steam"));
			readTank(solution, m.getCompoundTag("solution"));
			energy.set(m.getInteger("energy"));
			phase = m.getInteger("phase");
			phaseTicks = m.getInteger("phaseTicks");
			state = m.getInteger("state");
			heat = m.getFloat("heat");
			washing = m.getBoolean("washing");
			fines = m.getInteger("fines");
			redstoneInverted = m.getBoolean("redstoneInverted");
			drumState = m.getInteger("drumState");
			drumTicks = m.getInteger("drumTicks");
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
			m.setTag("water", water.writeToNBT(new NBTTagCompound()));
			m.setTag("steam", steam.writeToNBT(new NBTTagCompound()));
			m.setTag("solution", solution.writeToNBT(new NBTTagCompound()));
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("phase", phase);
			m.setInteger("phaseTicks", phaseTicks);
			m.setInteger("state", state);
			m.setFloat("heat", heat);
			m.setBoolean("washing", washing);
			m.setInteger("fines", fines);
			m.setBoolean("redstoneInverted", redstoneInverted);
			m.setInteger("drumState", drumState);
			m.setInteger("drumTicks", drumTicks);
			nbt.setTag("machine", m);
		}
		return nbt;
	}

	void writeClient(NBTTagCompound nbt)
	{
		writePart(nbt);
		if(!isMaster())
			return;
		nbt.setByte("state", (byte)state);
		nbt.setByte("phase", (byte)phase);
		nbt.setByte("drum", (byte)drumState);
		nbt.setByte("waiting", (byte)drumsWaiting());
		nbt.setBoolean("powered", fed);
		nbt.setBoolean("heating", electric);
	}

	void readClient(NBTTagCompound nbt, boolean loaded)
	{
		readPart(nbt);
		renderBox = null;
		if(!isMaster())
			return;
		clientState = nbt.getByte("state");
		clientPhase = nbt.getByte("phase");
		clientWaiting = nbt.getByte("waiting");
		clientPowered = nbt.getBoolean("powered");
		clientHeating = nbt.getBoolean("heating");
		int drum = nbt.getByte("drum");
		if(!loaded && drum == DRUM_LEAVING && clientDrum != DRUM_LEAVING && drums > 0)
		{
			leaving = leavingWas = drumX[0];
			drums--;
			System.arraycopy(drumX, 1, drumX, 0, drums);
			System.arraycopy(drumWas, 1, drumWas, 0, drums);
		}
		clientDrum = drum;
		if(loaded)
		{
			// just come into sight: each drum in its place, and no sound of a step already under way
			heardPhase = clientWorking() ? clientPhase : -1;
			drums = Math.min(3, drumsShown());
			for(int i = 0; i < drums; i++)
				drumX[i] = drumWas[i] = DRUM_AT[Math.min(2, i + firstPlace(0, 1))];
		}
	}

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
		readClient(nbt, true);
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
		readClient(pkt.getNbtCompound(), false);
		if(ox != dx || oy != dy || oz != dz || of != facing || om != mirrored)
			world.markBlockRangeForRenderUpdate(pos, pos);
	}

	/** The master's box covers the whole machine. */
	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		if(!isMaster())
			return super.getRenderBoundingBox();
		if(renderBox == null)
			renderBox = new AxisAlignedBB(layout().toWorld(getTriggerPos(), facing, mirrored, IndustrialDryerStructure.SHAPE.minDx, IndustrialDryerStructure.SHAPE.minDy, IndustrialDryerStructure.SHAPE.minDz),
					layout().toWorld(getTriggerPos(), facing, mirrored, IndustrialDryerStructure.SHAPE.maxDx, IndustrialDryerStructure.SHAPE.maxDy, IndustrialDryerStructure.SHAPE.maxDz)).grow(1);
		return renderBox;
	}
}
