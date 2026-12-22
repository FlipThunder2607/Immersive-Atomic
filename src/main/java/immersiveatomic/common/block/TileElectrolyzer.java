package immersiveatomic.common.block;

import immersiveatomic.common.MachineSettings;

import immersiveatomic.common.INSounds;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.INContent;
import immersiveatomic.common.INPlantFluids;
import immersiveatomic.common.OilWear;
import immersiveatomic.common.multiblock.ElectrolyzerStructure;
import immersiveatomic.common.multiblock.MultiblockChemicalProcessor;
import immersiveatomic.common.multiblock.MultiblockElectrolyzer;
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
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * One part of a formed Electrolyzer: which template block it replaced and how the structure is turned. The master part
 * also holds the machine; the port parts hand their capability, on their own face only, to the master (see
 * {@link ElectrolyzerStructure#PORTS}).
 *
 * Water electrolysis in cycles of 12.5 s: a cycle starts with its water (or steam, which takes less power: part of the
 * energy to split it is already in it) and room for its hydrogen; while it runs it draws power (the rectifier feeding
 * the cell stacks): the water splits in the cells, the hydrogen and the oxygen rise to their separators and into their
 * tanks. The hydrogen's tank full stops the machine; the oxygen's tank full lifts its relief valve and the oxygen is
 * vented (a sound and a puff). On water (not steam) each cycle also leaves a little heavy water; with its tank full the
 * surplus is lost and the machine goes on. The transformer-rectifier stands in insulating oil, which wears with the energy
 * used ({@link OilWear}): without oil the machine stops. Without power the cycle waits; a redstone signal stops it (the hammer inverts that).
 */
public class TileElectrolyzer extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	/** The structure, from ElectrolyzerStructure and MultiblockElectrolyzer (TileMachinePart). */
	static final Layout LAYOUT = new Layout()
	{
		@Override public char get(int dx, int dy, int dz) { return ElectrolyzerStructure.get(dx, dy, dz); }
		@Override public int portAt(int dx, int dy, int dz) { return ElectrolyzerStructure.portAt(dx, dy, dz); }
		@Override public int[] portFace(int dx, int dy, int dz) { return ElectrolyzerStructure.portFace(dx, dy, dz); }
		@Override public int[] rotate(int dx, int dz, int turns, boolean mirror) { return ElectrolyzerStructure.rotate(dx, dz, turns, mirror); }
		@Override public int turns(EnumFacing facing) { return MultiblockElectrolyzer.turns(facing); }
		@Override public BlockPos toWorld(BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz) { return MultiblockElectrolyzer.toWorld(trigger, facing, mirror, dx, dy, dz); }
		@Override public ItemStack stackFor(char c) { return MultiblockElectrolyzer.stackFor(c); }
		@Override public int[] master() { return new int[]{ElectrolyzerStructure.MASTER_DX, ElectrolyzerStructure.MASTER_DY, ElectrolyzerStructure.MASTER_DZ}; }
	};

	@Override
	protected Layout layout()
	{
		return LAYOUT;
	}

	public TileElectrolyzer getMaster()
	{
		return oldLayout ? null : (TileElectrolyzer)master();
	}

	/** The structure's version: 2 = the 9 x 5 x 5 build of 21/12/2026. A part of an older one comes apart (comeApart). */
	static final int LAYOUT_VERSION = 2;
	boolean oldLayout;

	// Balance (21/12/2026): between II's Electrolyzer (750 mB in 4 s, ~2 IF/t) and IT's crucible battery (500 mB in 12.5 s, 2048 IF/t): IT's speed at half its power
	/** Base numbers, scaled by the config's energy and time modifiers (configure, called by MachineSettings). */
	static final int BASE_ENERGY_PER_TICK = 1024, BASE_ENERGY_PER_TICK_STEAM = 768, BASE_CYCLE_TICKS = 250, BASE_ENERGY_CAPACITY = 32000;
	public static int ENERGY_PER_TICK = BASE_ENERGY_PER_TICK, ENERGY_PER_TICK_STEAM = BASE_ENERGY_PER_TICK_STEAM, CYCLE_TICKS = BASE_CYCLE_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;

	public static void configure(double energy, double time)
	{
		ENERGY_PER_TICK = MachineSettings.energy(BASE_ENERGY_PER_TICK, energy);
		ENERGY_PER_TICK_STEAM = MachineSettings.energy(BASE_ENERGY_PER_TICK_STEAM, energy);
		CYCLE_TICKS = MachineSettings.time(BASE_CYCLE_TICKS, time);
		ENERGY_CAPACITY = MachineSettings.capacity(BASE_ENERGY_CAPACITY, energy);
	}

	public static final int WATER_PER_CYCLE = 500, H2_PER_CYCLE = 1000, O2_PER_CYCLE = 500, HEAVY_WATER_PER_CYCLE = 5;
	/** Its control systems (panels, manometers) while it is not running (the user, 21/11/2026, as the other line 2 machines). */
	public static final int IDLE_PER_TICK = 1;
	public static final int WATER_CAPACITY = 16000, H2_CAPACITY = 16000, O2_CAPACITY = 16000, OIL_CAPACITY = 4000, HEAVY_WATER_CAPACITY = 4000, PUSH_PER_TICK = 200;
	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5, STATE_NO_OIL = 6;
	/** Each tank has its container slots: in (full or empty container) and out. */
	public static final int SLOT_WATER_IN = 0, SLOT_WATER_OUT = 1, SLOT_H2_IN = 2, SLOT_H2_OUT = 3, SLOT_O2_IN = 4, SLOT_O2_OUT = 5, SLOTS = 6;
	/** How long (ticks) the oxygen's relief valve stays open after it vents: the interface shows it. */
	public static final int VENT_TICKS = 40;


	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			switch(slot)
			{
				case SLOT_WATER_IN:
					FluidStack w = FluidUtil.getFluidContained(stack);
					return w != null && isFeed(w);
				case SLOT_H2_IN:
					return TileHFKiln.emptyOr(stack, INContent.fluidHydrogen);
				case SLOT_O2_IN:
					return TileHFKiln.emptyOr(stack, INContent.fluidOxygen);
				default:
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
	/** Water or steam (by name: either may be another mod's), one at a time. */
	final FluidTank water = new FluidTank(WATER_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && isFeed(fluid) && (getFluid() == null || getFluid().getFluid().getName().equals(fluid.getFluid().getName()));
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final FluidTank h2 = tank(H2_CAPACITY), o2 = tank(O2_CAPACITY), heavyWater = tank(HEAVY_WATER_CAPACITY);
	/** The transformer-rectifier's insulating oil. */
	final FluidTank oil = new FluidTank(OIL_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && fluid.getFluid() == INPlantFluids.insulatingOil;
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final OilWear oilWear = new OilWear();
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	/** Ticks into the current cycle; 0 = no cycle running. */
	int progress;
	int state = STATE_IDLE;
	boolean redstoneInverted;
	/** Ticks left of the oxygen relief valve's last opening. */
	int venting;
	/** Whether the cycle running now is on steam. */
	boolean onSteam;

	/** Where each sound plays (template offsets): the rectifier, the cell stacks (the master), the circulation pump, the
	 * water feed (the water port). */
	static final int[] RECTIFIER_PART = {-1, 0, 0}, PUMP_PART = {0, 0, 7}, FEED_PART = {-3, -1, 0};
	final LoopSound rectifier = new LoopSound(() -> INSounds.soundElectrolyzerRectifierStart, () -> INSounds.soundElectrolyzerRectifierLoop, () -> INSounds.soundElectrolyzerRectifierStop, 32);
	final LoopSound cells = new LoopSound(() -> INSounds.soundElectrolyzerCellsStart, () -> INSounds.soundElectrolyzerCellsLoop, () -> INSounds.soundElectrolyzerCellsStop, 36);
	final LoopSound pump = new LoopSound(() -> INSounds.soundElectrolyzerPumpStart, () -> INSounds.soundElectrolyzerPumpLoop, () -> INSounds.soundElectrolyzerPumpStop, 28);
	final LoopSound feed = new LoopSound(() -> INSounds.soundElectrolyzerFeedStart, () -> INSounds.soundElectrolyzerFeedLoop, () -> INSounds.soundElectrolyzerFeedStop, 20);

	/** Running, as last sent to the clients (server), or as received (client): lights the panel's lamps. */
	boolean sentRunning, clientRunning, sentPowered, clientPowered;

	public TileElectrolyzer()
	{
		water.setCanDrain(false);
		h2.setCanFill(false);
		o2.setCanFill(false);
		heavyWater.setCanFill(false);
		oil.setCanDrain(false);
	}

	FluidTank tank(int capacity)
	{
		return new FluidTank(capacity)
		{
			@Override
			protected void onContentsChanged()
			{
				markDirty();
			}
		};
	}

	public static boolean isFeed(FluidStack f)
	{
		String n = f.getFluid().getName();
		return "water".equals(n) || "steam".equals(n);
	}

	static boolean isSteam(FluidStack f)
	{
		return f != null && "steam".equals(f.getFluid().getName());
	}


	// ---------- the part ----------

	@Override
	public String boundsName()
	{
		return "electrolyzer";
	}

	/** The tank behind a fluid port, null for the other parts. */
	static FluidTank portTank(TileElectrolyzer m, int port)
	{
		switch(port)
		{
			case ElectrolyzerStructure.PORT_WATER: return m.water;
			case ElectrolyzerStructure.PORT_OIL: return m.oil;
			case ElectrolyzerStructure.PORT_HYDROGEN: return m.h2;
			case ElectrolyzerStructure.PORT_OXYGEN: return m.o2;
			case ElectrolyzerStructure.PORT_HEAVY_WATER: return m.heavyWater;
			default: return null;
		}
	}

	boolean isOutputPort()
	{
		int port = getPort();
		return port == ElectrolyzerStructure.PORT_HYDROGEN || port == ElectrolyzerStructure.PORT_OXYGEN || port == ElectrolyzerStructure.PORT_HEAVY_WATER;
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		boolean right;
		if(cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
			right = portTank(this, port) != null;
		else if(cap == CapabilityEnergy.ENERGY)
			right = port == ElectrolyzerStructure.PORT_ENERGY;
		else
			return false;
		if(!right)
			return false;
		if(port == ElectrolyzerStructure.PORT_ENERGY)
			return side == null || side == EnumFacing.UP;          // energy only through the cabinet's top (the model's power plate)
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
			TileElectrolyzer m = getMaster();
			if(m != null)
			{
				if(cap == CapabilityEnergy.ENERGY)
					return CapabilityEnergy.ENERGY.cast(m.energy);
				return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(portTank(m, getPort()));
			}
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void update()
	{
		if(oldLayout)
		{
			if(!world.isRemote)
				comeApart();
			return;
		}
		// parts with nothing to do on this side leave the tick list (TickRetire): the master, the output ports and the animated parts stay
		if(TickRetire.idle(this, world.isRemote ? isMaster() || isPart(RECTIFIER_PART) || isPart(PUMP_PART) || isPart(FEED_PART) : isMaster() || isOutputPort()))
			return;
		if(world.isRemote)
		{
			boolean on = running();
			if(isMaster())
				cells.update(this, on);
			else if(isPart(RECTIFIER_PART))
				rectifier.update(this, on);
			else if(isPart(PUMP_PART))
				pump.update(this, on);
			else if(isPart(FEED_PART))
				feed.update(this, on);
			return;
		}
		if(isOutputPort())
			push();
		if(isMaster())
		{
			handleContainers();
			process();
			if(state != STATE_RUNNING)
				energy.use(IDLE_PER_TICK);                   // its control systems, while it waits: the manometers and the red LED go dark when it runs out
			sync();
		}
	}

	// ---------- the electrolyzer ----------
	void process()
	{
		int before = state;
		if(venting > 0)
			venting--;
		if(world.isBlockPowered(getTriggerPos()) != redstoneInverted)
			state = STATE_DISABLED;
		else if(oil.getFluidAmount() <= 0)
			state = STATE_NO_OIL;
		else if(progress == 0 && !start())
		{
			// start() set the state
		}
		else if(!energy.use(onSteam ? ENERGY_PER_TICK_STEAM : ENERGY_PER_TICK))
			state = STATE_NO_POWER;
		else
		{
			state = STATE_RUNNING;
			int worn = oilWear.use(onSteam ? ENERGY_PER_TICK_STEAM : ENERGY_PER_TICK, oil.getFluidAmount());
			if(worn > 0)
				oil.drainInternal(worn, true);
			if(++progress >= CYCLE_TICKS)
			{
				h2.fillInternal(new FluidStack(INContent.fluidHydrogen, H2_PER_CYCLE), true);
				int o2Room = o2.getCapacity() - o2.getFluidAmount();
				if(o2Room < O2_PER_CYCLE)
					vent();
				o2.fillInternal(new FluidStack(INContent.fluidOxygen, Math.min(O2_PER_CYCLE, o2Room)), true);
				if(!onSteam)                                 // the steam left its deuterium behind in the boiler
					heavyWater.fillInternal(new FluidStack(INPlantFluids.heavyWater, HEAVY_WATER_PER_CYCLE), true);
				progress = 0;
			}
		}
		if(state != before)
			markDirty();
	}

	/** The oxygen tank is full: its relief valve lifts and the oxygen goes out to the air. */
	void vent()
	{
		venting = VENT_TICKS;
		BlockPos at = MultiblockElectrolyzer.toWorld(getTriggerPos(), facing, mirrored, 0, 3, 3);   // the oxygen separator's chimney
		world.playSound(null, at, INSounds.soundElectrolyzerVent, SoundCategory.BLOCKS, 0.8F, 1F);
	}

	/** Tells the clients when it starts or stops, so the lamps light and the sounds play. */
	void sync()
	{
		boolean on = state == STATE_RUNNING, powered = energy.getEnergyStored() > 0;
		if(on != sentRunning || powered != sentPowered)
		{
			sentRunning = on;
			sentPowered = powered;
			IBlockState st = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, st, st, 2);
		}
	}

	/** Whether it runs, as the client knows it. */
	public boolean running()
	{
		TileElectrolyzer m = getMaster();
		return m != null && m.clientRunning;
	}

	/** Whether it has power, as the client knows it (the panel's red LED and the manometers' light). */
	public boolean powered()
	{
		TileElectrolyzer m = getMaster();
		return m != null && m.clientPowered;
	}

	/** A cycle starts with its water (or steam) and room for its hydrogen; the water is used up as it starts. */
	boolean start()
	{
		if(water.getFluidAmount() < WATER_PER_CYCLE)
		{
			state = STATE_NO_INPUT;
			return false;
		}
		if(h2.getCapacity() - h2.getFluidAmount() < H2_PER_CYCLE)
		{
			state = STATE_OUTPUT_FULL;
			return false;
		}
		onSteam = isSteam(water.getFluid());
		if(energy.getEnergyStored() < (onSteam ? ENERGY_PER_TICK_STEAM : ENERGY_PER_TICK))
		{
			state = STATE_NO_POWER;
			return false;
		}
		water.drainInternal(WATER_PER_CYCLE, true);
		return true;
	}

	/** Water containers empty into the water tank; empty containers fill with hydrogen or oxygen. Each into its out slot. */
	void handleContainers()
	{
		empty(SLOT_WATER_IN, SLOT_WATER_OUT, water);
		fill(SLOT_H2_IN, SLOT_H2_OUT, h2);
		fill(SLOT_O2_IN, SLOT_O2_OUT, o2);
	}

	void empty(int inSlot, int outSlot, FluidTank tank)
	{
		ItemStack in = inventory.getStackInSlot(inSlot);
		if(in.isEmpty())
			return;
		FluidActionResult r = FluidUtil.tryEmptyContainer(ItemHandlerHelper.copyStackWithSize(in, 1), tank, Integer.MAX_VALUE, null, false);
		if(r.isSuccess() && canOutput(outSlot, r.getResult()))
		{
			r = FluidUtil.tryEmptyContainer(ItemHandlerHelper.copyStackWithSize(in, 1), tank, Integer.MAX_VALUE, null, true);
			output(outSlot, r.getResult());
			in.shrink(1);
			inventory.setStackInSlot(inSlot, in);
		}
	}

	void fill(int inSlot, int outSlot, FluidTank tank)
	{
		ItemStack in = inventory.getStackInSlot(inSlot);
		if(in.isEmpty() || tank.getFluidAmount() <= 0)
			return;
		FluidActionResult r = FluidUtil.tryFillContainer(ItemHandlerHelper.copyStackWithSize(in, 1), tank, Integer.MAX_VALUE, null, false);
		if(r.isSuccess() && canOutput(outSlot, r.getResult()))
		{
			r = FluidUtil.tryFillContainer(ItemHandlerHelper.copyStackWithSize(in, 1), tank, Integer.MAX_VALUE, null, true);
			output(outSlot, r.getResult());
			in.shrink(1);
			inventory.setStackInSlot(inSlot, in);
		}
	}

	void output(int slot, ItemStack stack)
	{
		if(stack.isEmpty())
			return;
		ItemStack out = inventory.getStackInSlot(slot);
		if(out.isEmpty())
			inventory.setStackInSlot(slot, stack.copy());
		else
		{
			out.grow(stack.getCount());
			inventory.setStackInSlot(slot, out);
		}
	}

	boolean canOutput(int slot, ItemStack stack)
	{
		ItemStack out = inventory.getStackInSlot(slot);
		return stack.isEmpty() || out.isEmpty() || ItemHandlerHelper.canItemStacksStack(out, stack) && out.getCount() + stack.getCount() <= out.getMaxStackSize();
	}

	/** The output ports push into what stands in front of them. */
	void push()
	{
		TileElectrolyzer m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null)
			return;
		FluidTank tank = portTank(m, getPort());
		if(tank.getFluidAmount() <= 0)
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
		if(getPort() != ElectrolyzerStructure.PORT_REDSTONE)
			return false;
		TileElectrolyzer m = getMaster();
		if(m == null)
			return false;
		if(!world.isRemote)
		{
			m.toggleRedstone();
			player.sendStatusMessage(new TextComponentTranslation(m.redstoneInverted ? "chat.immersiveatomic.redstone.inverted" : "chat.immersiveatomic.redstone.normal"), false);
		}
		return true;
	}

	/** A part of the old structure: gives back the block it replaced, and the items the machine held. */
	void comeApart()
	{
		boolean before = BlockElectrolyzer.disassembling;
		BlockElectrolyzer.disassembling = true;
		try
		{
			dropContents();
			if(originalState != null)
				MultiblockChemicalProcessor.restore(world, pos, originalState, originalNbt);
			else
				world.setBlockToAir(pos);
		}
		finally
		{
			BlockElectrolyzer.disassembling = before;
		}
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

	/** Water, water is steam, hydrogen, oxygen, energy, progress, state, redstone mode, venting, oil, heavy water (all below 32767). */
	public int[] guiValues()
	{
		return new int[]{water.getFluidAmount(), isSteam(water.getFluid()) ? 1 : 0, h2.getFluidAmount(), o2.getFluidAmount(),
				Math.min(32767, energy.getEnergyStored()), progress, state, redstoneInverted ? 1 : 0, venting,
				oil.getFluidAmount(), heavyWater.getFluidAmount()};
	}

	// ---------- saving and syncing ----------
	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		readPart(nbt);
		oldLayout = nbt.getInteger("layout") < LAYOUT_VERSION;
		originalState = nbt.hasKey("originalState") ? Block.getStateById(nbt.getInteger("originalState")) : null;
		originalNbt = nbt.hasKey("originalNbt") ? nbt.getCompoundTag("originalNbt") : null;
		if(nbt.hasKey("machine"))
		{
			NBTTagCompound m = nbt.getCompoundTag("machine");
			NBTTagCompound inv = m.getCompoundTag("inventory");
			inv.setInteger("Size", SLOTS);
			inventory.deserializeNBT(inv);
			water.readFromNBT(m.getCompoundTag("water"));
			h2.readFromNBT(m.getCompoundTag("h2"));
			o2.readFromNBT(m.getCompoundTag("o2"));
			oil.readFromNBT(m.getCompoundTag("oil"));
			heavyWater.readFromNBT(m.getCompoundTag("heavyWater"));
			oilWear.energy = m.getInteger("oilWear");
			energy.set(m.getInteger("energy"));
			progress = m.getInteger("progress");
			state = m.getInteger("state");
			redstoneInverted = m.getBoolean("redstoneInverted");
			onSteam = m.getBoolean("onSteam");
		}
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		writePart(nbt);
		if(!oldLayout)
			nbt.setInteger("layout", LAYOUT_VERSION);
		if(originalState != null)
			nbt.setInteger("originalState", Block.getStateId(originalState));
		if(originalNbt != null)
			nbt.setTag("originalNbt", originalNbt);
		if(isMaster() || oldLayout)
		{
			NBTTagCompound m = new NBTTagCompound();
			m.setTag("inventory", inventory.serializeNBT());
			m.setTag("water", water.writeToNBT(new NBTTagCompound()));
			m.setTag("h2", h2.writeToNBT(new NBTTagCompound()));
			m.setTag("o2", o2.writeToNBT(new NBTTagCompound()));
			m.setTag("oil", oil.writeToNBT(new NBTTagCompound()));
			m.setTag("heavyWater", heavyWater.writeToNBT(new NBTTagCompound()));
			m.setInteger("oilWear", oilWear.energy);
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("progress", progress);
			m.setInteger("state", state);
			m.setBoolean("redstoneInverted", redstoneInverted);
			m.setBoolean("onSteam", onSteam);
			nbt.setTag("machine", m);
		}
		return nbt;
	}

	/** The client needs the part (which block of the structure, how it is turned) and, on the master, whether it runs. */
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

	void writeClient(NBTTagCompound nbt)
	{
		writePart(nbt);
		if(isMaster())
		{
			nbt.setBoolean("running", state == STATE_RUNNING);
			nbt.setBoolean("powered", energy.getEnergyStored() > 0);
		}
	}

	void readClient(NBTTagCompound nbt)
	{
		readPart(nbt);
		clientRunning = nbt.getBoolean("running");
		clientPowered = nbt.getBoolean("powered");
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

	/** IE's looping tile sound asks this every 2 s and ends the loop when it is false. */
	@Override
	public boolean shoudlPlaySound(String sound)
	{
		if(isMaster())
			return cells.shouldPlay(this, sound);
		if(isPart(RECTIFIER_PART))
			return rectifier.shouldPlay(this, sound);
		if(isPart(PUMP_PART))
			return pump.shouldPlay(this, sound);
		return isPart(FEED_PART) && feed.shouldPlay(this, sound);
	}

	void stopSound()
	{
		if(world == null || !world.isRemote)
			return;
		if(isMaster())
			cells.stop(this);
		else if(isPart(RECTIFIER_PART))
			rectifier.stop(this);
		else if(isPart(PUMP_PART))
			pump.stop(this);
		else if(isPart(FEED_PART))
			feed.stop(this);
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

	/** The master's box covers the whole machine (any turn): 4 blocks each way, 1 down, 4 up. */
	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		return isMaster() ? new AxisAlignedBB(pos.add(-4, -1, -4), pos.add(5, 5, 5)) : super.getRenderBoundingBox();
	}
}
