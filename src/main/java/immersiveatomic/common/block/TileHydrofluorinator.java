package immersiveatomic.common.block;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IASounds;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.multiblock.HydrofluorinatorStructure;
import immersiveatomic.common.multiblock.MultiblockHydrofluorinator;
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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * One part of a formed Hydrofluorinator (23/12/2026): uranium dioxide powder and hydrofluoric acid in, green salt and dilute acid out.
 *
 * The heat: with something to do, the heaters take half a minute to bring the reactors up, and only then does the machine
 * work. Without power, or with nothing to do, they cool four times as slowly; the cycle waits where it was and goes on once
 * the heat that was lost is back. What a cycle takes stays in the slot and the tank until it ends. It shares its acid with a
 * Fluorination Unit beside it (see {@link TileRowMachine}).
 */
public class TileHydrofluorinator extends TileRowMachine implements ITickable, IHammerInteraction, ISoundTile
{
	/** Base numbers, scaled by the config (configure, called by MachineSettings). */
	static final int BASE_ENERGY = 128, BASE_HOLD_ENERGY = 16, BASE_CYCLE_TICKS = 200, BASE_ENERGY_CAPACITY = 16000;
	public static int ENERGY = BASE_ENERGY, HOLD_ENERGY = BASE_HOLD_ENERGY, CYCLE_TICKS = BASE_CYCLE_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY, TANK_CAPACITY = 16000, PUSH_PER_TICK = 100, IDLE_ENERGY = 1;
	public static final int ACID_PER_CYCLE = 1000, DILUTE_PER_CYCLE = 500;

	public static void configure(IAConfig.CycleMachine c)
	{
		ENERGY = MachineSettings.energy(BASE_ENERGY, c.energyModifier);
		HOLD_ENERGY = MachineSettings.energy(BASE_HOLD_ENERGY, c.energyModifier);
		CYCLE_TICKS = MachineSettings.time(BASE_CYCLE_TICKS, c.timeModifier);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, c.energyModifier);
		TANK_CAPACITY = c.tankCapacity;
		PUSH_PER_TICK = c.outputRate;
		IDLE_ENERGY = c.idleEnergy;
	}

	/** The reactors' heat: up in half a minute, a step lost every so many ticks (two minutes to go cold). */
	public static final int HEAT_TICKS = 600, COOL_EVERY = 4;
	/** As the interface shows it, in degrees. */
	public static final int COLD = 20, HOT = 450;

	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5, STATE_HEATING = 6;
	public static final int SLOT_POWDER = 0, SLOT_SALT = 1, SLOTS = 2;
	/** The client hears of a change at most this often, and of the heat in this many steps. */
	static final int SYNC_TICKS = 5, HEAT_STEPS = 50;

	@Override
	int place()
	{
		return HYDROFLUORINATION;
	}

	/** The Fluorination Unit's acid tank, when it stands beside; or null. */
	FluidTank acidBeside()
	{
		TileRowMachine m = beside(1);
		return m == null ? null : ((TileFluorinationUnit)m).acid;
	}

	@Override
	protected Layout layout()
	{
		return MultiblockHydrofluorinator.instance;
	}

	@Override
	public TileHydrofluorinator getMaster()
	{
		return (TileHydrofluorinator)master();
	}

	@Override
	public String boundsName()
	{
		return "hydrofluorinator";
	}

	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return slot == SLOT_POWDER && stack.getItem() == IAContent.itemUraniumDioxide;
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
	final FluidTank acid = new FluidTank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && fluid.getFluid().getName().equals(IAContent.fluidHydrofluoricAcid.getName());
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final FluidTank dilute = new FluidTank(TANK_CAPACITY)
	{
		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	int progress, state = STATE_IDLE;
	/** 0 (cold) to HEAT_TICKS, and the ticks since the last step down. */
	int heat, cooling;
	/** Whether there was any energy this tick: the lamps. */
	boolean fed;
	boolean redstoneInverted;
	long sent = -1;

	// ---------- client ----------
	public int clientState;
	public boolean clientPowered;
	/** The heat (0 to 1): as the server says, and as drawn, easing; this tick's and the last one's. */
	public float clientHeat, heatShown, heatLast;
	private AxisAlignedBB renderBox;

	/** Where the sounds play: the heaters in the upper reactor, the bucket elevator by its foot (the reactors' in the master). */
	static final int[] HEATER_PART = {-5, 7, 1}, ELEVATOR_PART = {-5, 1, -3};
	final LoopSound heaterSound = new LoopSound(() -> IASounds.soundHydrofluorinator[0][0], () -> IASounds.soundHydrofluorinator[0][1], () -> IASounds.soundHydrofluorinator[0][2], 80);
	final LoopSound elevatorSound = new LoopSound(() -> IASounds.soundHydrofluorinator[1][0], () -> IASounds.soundHydrofluorinator[1][1], () -> IASounds.soundHydrofluorinator[1][2], 50);
	final LoopSound reactorSound = new LoopSound(() -> IASounds.soundHydrofluorinator[2][0], () -> IASounds.soundHydrofluorinator[2][1], () -> IASounds.soundHydrofluorinator[2][2], 50).volume(LoopSound.BIG);

	public TileHydrofluorinator()
	{
		acid.setCanDrain(false);
		dilute.setCanFill(false);
	}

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

	final ItemPort powderPort = new ItemPort(SLOT_POWDER, true), saltPort = new ItemPort(SLOT_SALT, false);

	ItemPort itemPort(int port)
	{
		return port == HydrofluorinatorStructure.PORT_POWDER ? powderPort : port == HydrofluorinatorStructure.PORT_SALT ? saltPort : null;
	}

	FluidTank portTank(int port)
	{
		return port == HydrofluorinatorStructure.PORT_ACID ? acid : port == HydrofluorinatorStructure.PORT_DILUTE ? dilute : null;
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		if(cap == CapabilityEnergy.ENERGY)          // the socket on the cabinet's roof
			return port == HydrofluorinatorStructure.PORT_ENERGY && (side == null || side == EnumFacing.UP);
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
		TileHydrofluorinator m = portServes(cap, side) ? getMaster() : null;
		if(m == null)
			return super.getCapability(cap, side);
		if(cap == CapabilityEnergy.ENERGY)
			return CapabilityEnergy.ENERGY.cast(m.energy);
		return cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(m.itemPort(getPort()))
				: CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.portTank(getPort()));
	}

	static boolean isOutlet(int port)
	{
		return port == HydrofluorinatorStructure.PORT_DILUTE || port == HydrofluorinatorStructure.PORT_SALT;
	}

	/** The output ports push into what stands in front of them. */
	void push()
	{
		TileHydrofluorinator m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null)
			return;
		ItemPort items = m.itemPort(getPort());
		ItemStack one = items == null ? ItemStack.EMPTY : items.extractItem(0, 1, true);
		if(items == null ? m.dilute.getFluidAmount() <= 0 : one.isEmpty())
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null)
			return;
		if(items == null)
		{
			IFluidHandler target = out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
			int taken = target == null ? 0 : target.fill(m.dilute.drainInternal(PUSH_PER_TICK, false), true);
			if(taken > 0)
				m.dilute.drainInternal(taken, true);
			return;
		}
		IItemHandler target = out.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
		if(target != null && ItemHandlerHelper.insertItem(target, one, true).isEmpty())
			ItemHandlerHelper.insertItem(target, items.extractItem(0, 1, false), false);
	}

	// ---------- each tick ----------
	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire)
		boolean outlet = isOutlet(getPort());
		if(TickRetire.idle(this, isMaster() || (world.isRemote ? isPart(HEATER_PART) || isPart(ELEVATOR_PART) : outlet)))
			return;
		if(world.isRemote)
		{
			TileHydrofluorinator m = getMaster();
			boolean working = m != null && m.clientState == STATE_RUNNING;
			if(isMaster())
			{
				reactorSound.update(this, working);
				heatLast = heatShown;
				heatShown += MathHelper.clamp(clientHeat - heatShown, -.004F, .004F);
			}
			else if(isPart(HEATER_PART))
				heaterSound.update(this, working || m != null && m.clientState == STATE_HEATING);
			else if(isPart(ELEVATOR_PART))
				elevatorSound.update(this, working);
			return;
		}
		if(outlet && world.getTotalWorldTime() % (getPort() == HydrofluorinatorStructure.PORT_DILUTE ? 1 : 8) == 0)
			push();
		if(isMaster())
		{
			FluidTank shared = world.getTotalWorldTime() % LOOK_EVERY == 0 ? acidBeside() : null;
			if(shared != null)
				level(acid, shared);
			process();
			if(world.getTotalWorldTime() % SYNC_TICKS == 0 && sent != clientKey())
			{
				sent = clientKey();
				IBlockState st = world.getBlockState(pos);
				world.notifyBlockUpdate(pos, st, st, 2);
			}
		}
	}

	private int heatStep()
	{
		return heat * HEAT_STEPS / HEAT_TICKS;
	}

	/** What the client is told of, all in one number. */
	private long clientKey()
	{
		return heatStep() << 4 | (fed ? 1 : 0) << 3 | state;
	}

	/** The reactors heat up on their own, with nothing in yet, and stay hot while they wait: they are ready when the powder comes. */
	void process()
	{
		int before = state;
		fed = energy.getEnergyStored() > 0;
		boolean heated = false;
		if(signalled() != redstoneInverted)
			state = STATE_DISABLED;
		else
		{
			boolean heating = heat + 1 < HEAT_TICKS;
			if(heating || canWork())
			{
				heated = energy.use(ENERGY);
				state = !heated ? STATE_NO_POWER : heating ? STATE_HEATING : STATE_RUNNING;
			}
			else if(!(heated = energy.use(HOLD_ENERGY)))        // canWork() set the state
				state = STATE_NO_POWER;
			if(heated)
				heat = Math.min(HEAT_TICKS, heat + 1);
			if(state == STATE_RUNNING)
				cycle();
		}
		if(heated)
			cooling = 0;
		else
		{
			if(state != STATE_NO_POWER)
				energy.use(IDLE_ENERGY);
			if(heat > 0 && ++cooling >= COOL_EVERY)
			{
				cooling = 0;
				heat--;
			}
		}
		if(state != before || heated || heat > 0)
			markDirty();
	}

	private BlockPos at(int[] part)
	{
		return layout().toWorld(getTriggerPos(), facing, mirrored, part[0], part[1], part[2]);
	}

	static ItemStack salt()
	{
		return new ItemStack(IAContent.itemGreenSalt);
	}

	/** A cycle needs its powder and acid, and room for its salt and dilute acid; it sets the state when it cannot. */
	boolean canWork()
	{
		boolean powder = !inventory.getStackInSlot(SLOT_POWDER).isEmpty();
		if(!powder)
			progress = 0;             // taken out half way: the next one starts anew
		if(!powder || amount(acid, acidBeside()) < ACID_PER_CYCLE)
			state = STATE_NO_INPUT;
		else if(dilute.getCapacity() - dilute.getFluidAmount() < DILUTE_PER_CYCLE || !fits(SLOT_SALT, salt()))
			state = STATE_OUTPUT_FULL;
		else
			return true;
		return false;
	}

	/** Everything stays in its slot and tank until the cycle ends: nothing is held out of sight. */
	void cycle()
	{
		if(++progress < CYCLE_TICKS)
			return;
		progress = 0;
		ItemStack powder = inventory.getStackInSlot(SLOT_POWDER).copy();
		powder.shrink(1);
		inventory.setStackInSlot(SLOT_POWDER, powder);
		take(ACID_PER_CYCLE, acid, acidBeside());
		dilute.fillInternal(new FluidStack(IAContent.fluidDiluteHydrofluoricAcid, DILUTE_PER_CYCLE), true);
		add(SLOT_SALT, salt());
	}

	boolean fits(int slot, ItemStack stack)
	{
		ItemStack in = inventory.getStackInSlot(slot);
		return in.isEmpty() || ItemHandlerHelper.canItemStacksStack(in, stack) && in.getCount() + stack.getCount() <= in.getMaxStackSize();
	}

	void add(int slot, ItemStack stack)
	{
		ItemStack in = inventory.getStackInSlot(slot).copy();
		if(in.isEmpty())
			in = stack.copy();
		else
			in.grow(stack.getCount());
		inventory.setStackInSlot(slot, in);
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		TileHydrofluorinator m = getPort() == HydrofluorinatorStructure.PORT_REDSTONE ? getMaster() : null;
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

	@Override
	public float arrowDone()
	{
		return progress / (float)CYCLE_TICKS;
	}

	/** The items drop, fluids and energy are lost. */
	@Override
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

	/** Acid, dilute acid, energy, the heat in thousandths. */
	public int[] guiValues()
	{
		return new int[]{acid.getFluidAmount(), dilute.getFluidAmount(), energy.getEnergyStored(), heat * 1000 / HEAT_TICKS};
	}

	// ---------- sounds ----------
	/** IE's looping tile sound asks this every 2 s and ends the loop when it is false. */
	@Override
	public boolean shoudlPlaySound(String sound)
	{
		LoopSound s = ownSound();
		return s != null && s.shouldPlay(this, sound);
	}

	private LoopSound ownSound()
	{
		return isMaster() ? reactorSound : isPart(HEATER_PART) ? heaterSound : isPart(ELEVATOR_PART) ? elevatorSound : null;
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
			readTank(acid, m.getCompoundTag("acid"));
			readTank(dilute, m.getCompoundTag("dilute"));
			energy.set(m.getInteger("energy"));
			progress = m.getInteger("progress");
			state = m.getInteger("state");
			heat = m.getInteger("heat");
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
			m.setTag("acid", acid.writeToNBT(new NBTTagCompound()));
			m.setTag("dilute", dilute.writeToNBT(new NBTTagCompound()));
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("progress", progress);
			m.setInteger("state", state);
			m.setInteger("heat", heat);
			m.setBoolean("redstoneInverted", redstoneInverted);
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
		nbt.setByte("heat", (byte)heatStep());
		nbt.setBoolean("powered", fed);
	}

	void readClient(NBTTagCompound nbt, boolean loaded)
	{
		readPart(nbt);
		renderBox = null;
		if(!isMaster())
			return;
		clientState = nbt.getByte("state");
		clientHeat = nbt.getByte("heat") / (float)HEAT_STEPS;
		clientPowered = nbt.getBoolean("powered");
		if(loaded)
			heatShown = heatLast = clientHeat;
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
			renderBox = new AxisAlignedBB(at(new int[]{HydrofluorinatorStructure.SHAPE.minDx, HydrofluorinatorStructure.SHAPE.minDy, HydrofluorinatorStructure.SHAPE.minDz}),
					at(new int[]{HydrofluorinatorStructure.SHAPE.maxDx, HydrofluorinatorStructure.SHAPE.maxDy, HydrofluorinatorStructure.SHAPE.maxDz})).grow(1);
		return renderBox;
	}
}
