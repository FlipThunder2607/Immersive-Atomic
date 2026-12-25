package immersiveatomic.common.block;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.IASounds;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.multiblock.MultiblockDownsCell;
import immersiveatomic.common.multiblock.DownsCellStructure;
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
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;

/**
 * One part of a formed Downs Cell (24/12/2026): salt in, liquid sodium and chlorine out.
 *
 * The bath only works molten. The heat is kept between batches: the current itself holds it while the cell works, and it goes slowly while the
 * cell stands; cold, the same current first melts the salt. Calcium chloride is an optional flux: with it in its slot the bath melts at a lower
 * temperature, sooner and with less current, and one lasts several batches. What a batch takes stays in the slot until it ends; without power it waits where it was.
 */
public class TileDownsCell extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	public static final int SALT_PER_BATCH = 8, SODIUM_PER_BATCH = 1000, CHLORINE_PER_BATCH = 1000;
	/** Base numbers, scaled by the config (configure, called by MachineSettings). */
	static final int BASE_ENERGY = 256, BASE_HOLD_ENERGY = 32, BASE_BATCH_TICKS = 1200, BASE_MELT_TICKS = 600, BASE_ENERGY_CAPACITY = 16000;
	public static int ENERGY = BASE_ENERGY, HOLD_ENERGY = BASE_HOLD_ENERGY, BATCH_TICKS = BASE_BATCH_TICKS, MELT_TICKS = BASE_MELT_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY, TANK_CAPACITY = 16000, PUSH_PER_TICK = 100, IDLE_ENERGY = 1;
	/** With the flux: its energy per tick and melting time, and the batches one lasts. */
	public static int FLUX_ENERGY = 205, FLUX_MELT_TICKS = 300, FLUX_BATCHES = 8;
	/** From molten to cold, standing. */
	public static final int COOL_TICKS = 2400;
	/** The bath's temperature, °C: cold, molten, and molten with the flux. */
	public static final int COLD = 20, HOT = 800, FLUX_HOT = 600;

	public static void configure(IAConfig.DownsCell c)
	{
		ENERGY = MachineSettings.energy(BASE_ENERGY, c.energyModifier);
		HOLD_ENERGY = MachineSettings.energy(BASE_HOLD_ENERGY, c.energyModifier);
		BATCH_TICKS = MachineSettings.time(BASE_BATCH_TICKS, c.timeModifier);
		MELT_TICKS = MachineSettings.time(BASE_MELT_TICKS, c.timeModifier);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, c.energyModifier);
		TANK_CAPACITY = c.tankCapacity;
		PUSH_PER_TICK = c.outputRate;
		IDLE_ENERGY = c.idleEnergy;
		FLUX_ENERGY = MachineSettings.energy(ENERGY, c.fluxEnergy);
		FLUX_MELT_TICKS = MachineSettings.time(MELT_TICKS, c.fluxMelting);
		FLUX_BATCHES = c.fluxBatches;
	}

	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5, STATE_HEATING = 6;
	public static final int SLOT_SALT = 0, SLOT_FLUX = 1, SLOTS = 2;
	/** The client hears of a change at most this often. */
	static final int SYNC_TICKS = 5;
	/** The bath stands full from this much salt in the slot on; the client is told of the heat in so many steps. */
	static final int BATH_FULL = 32, HEAT_STEPS = 100;

	/** Any mod's salt, and any mod's calcium chloride. */
	static boolean fits(int slot, ItemStack stack)
	{
		if(!stack.isEmpty())
			for(int id : OreDictionary.getOreIDs(stack))
				if(OreDictionary.getOreName(id).equals(slot == SLOT_FLUX ? "dustCalciumChloride" : "dustSalt"))
					return true;
		return false;
	}

	@Override
	protected Layout layout()
	{
		return MultiblockDownsCell.instance;
	}

	@Override
	public TileDownsCell getMaster()
	{
		return (TileDownsCell)master();
	}

	@Override
	public String boundsName()
	{
		return "downs_cell";
	}

	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return fits(slot, stack);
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
	final FluidTank sodium = new Tank(), chlorine = new Tank();

	/** Only the machine fills it. */
	class Tank extends FluidTank
	{
		Tank()
		{
			super(TANK_CAPACITY);
			setCanFill(false);
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	}

	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	int progress, state = STATE_IDLE;
	/** Batches the flux in the slot has already served. */
	int fluxUsed;
	/** The bath's heat, 0 to 1: molten at 1. */
	float heat;
	/** Whether there was any energy this tick: the lamps. */
	boolean fed;
	boolean redstoneInverted;
	int sent = -1;

	// ---------- client ----------
	public int clientState;
	public boolean clientPowered;
	/** The bath's level and heat, 0 to 1, as last told, and as drawn, easing. */
	public float clientBath, clientHeat, shownBath, shownHeat, shownBubbles, shownAt;
	private AxisAlignedBB renderBox;
	/** Where the sounds play: the rectifier, the sodium's pump at the right end, the heat in the vat (the bath's in the master). */
	static final int[] RECTIFIER_PART = {-3, 1, 1}, PUMP_PART = {-2, 0, 8}, HEAT_PART = {-2, 0, 3};
	/** From this heat on the vat roars, also while it cools, as the Acheson's bed. */
	static final float ROAR = .35F;
	final LoopSound bathSound = new LoopSound(() -> IASounds.soundDownsCell[0][0], () -> IASounds.soundDownsCell[0][1], () -> IASounds.soundDownsCell[0][2], 50);
	final LoopSound rectifierSound = new LoopSound(() -> IASounds.soundDownsCell[1][0], () -> IASounds.soundDownsCell[1][1], () -> IASounds.soundDownsCell[1][2], 50);
	final LoopSound pumpSound = new LoopSound(() -> IASounds.soundDownsCell[2][0], () -> IASounds.soundDownsCell[2][1], () -> IASounds.soundDownsCell[2][2], 50);

	final LoopSound heatSound = new LoopSound(() -> IASounds.soundDownsCell[3][0], () -> IASounds.soundDownsCell[3][1], () -> IASounds.soundDownsCell[3][2], 50);

	/** Client: the salt molten and the current on. On short power the bath loses a hair of heat now and then. */
	public boolean clientMaking()
	{
		return clientState == STATE_RUNNING && clientHeat > .98F;
	}

	// ---------- ports ----------
	/** The salt's port only takes in: salt, and the flux in a slot of its own, so that a full stack of salt does not close the way to it. */
	final IItemHandler saltPort = new IItemHandler()
	{
		@Override
		public int getSlots()
		{
			return SLOTS;
		}

		@Override
		public ItemStack getStackInSlot(int i)
		{
			return inventory.getStackInSlot(i);
		}

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			return inventory.insertItem(i, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int i)
		{
			return 64;
		}

		@Override
		public boolean isItemValid(int i, ItemStack stack)
		{
			return fits(i, stack);
		}
	};

	FluidTank portTank(int port)
	{
		return port == DownsCellStructure.PORT_SODIUM ? sodium : port == DownsCellStructure.PORT_CHLORINE ? chlorine : null;
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		if(cap == CapabilityEnergy.ENERGY)          // the socket on the cabinet's roof
			return port == DownsCellStructure.PORT_ENERGY && (side == null || side == EnumFacing.UP);
		return (cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && portTank(port) != null || cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && port == DownsCellStructure.PORT_SALT)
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
		TileDownsCell m = portServes(cap, side) ? getMaster() : null;
		if(m == null)
			return super.getCapability(cap, side);
		if(cap == CapabilityEnergy.ENERGY)
			return CapabilityEnergy.ENERGY.cast(m.energy);
		return cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(m.saltPort)
				: CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.portTank(getPort()));
	}

	/** The output ports push into what stands in front of them. */
	void push()
	{
		TileDownsCell m = getMaster();
		EnumFacing face = portWorldFace();
		FluidTank tank = m == null ? null : m.portTank(getPort());
		if(tank == null || face == null || tank.getFluidAmount() <= 0)
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		IFluidHandler target = out == null ? null : out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
		int taken = target == null ? 0 : target.fill(tank.drainInternal(PUSH_PER_TICK, false), true);
		if(taken > 0)
			tank.drainInternal(taken, true);
	}

	// ---------- each tick ----------
	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire)
		boolean outlet = portTank(getPort()) != null;
		if(TickRetire.idle(this, isMaster() || (world.isRemote ? isPart(RECTIFIER_PART) || isPart(PUMP_PART) || isPart(HEAT_PART) : outlet)))
			return;
		if(world.isRemote)
		{
			// it grows by steps, as the Acheson: the current hums, the heat starts to roar, and once molten the bath bubbles, the loudest, and gives sodium to pump
			TileDownsCell m = getMaster();
			if(isMaster())
				bathSound.update(this, clientMaking());
			else if(isPart(RECTIFIER_PART))
				rectifierSound.update(this, m != null && (m.clientState == STATE_RUNNING || m.clientState == STATE_HEATING));
			else if(isPart(PUMP_PART))
				pumpSound.update(this, m != null && m.clientMaking());
			else if(isPart(HEAT_PART))
				heatSound.update(this, m != null && m.clientHeat > ROAR);
			return;
		}
		if(outlet)
			push();
		if(isMaster())
		{
			process();
			if(world.getTotalWorldTime() % SYNC_TICKS == 0 && sent != clientKey())
			{
				sent = clientKey();
				IBlockState st = world.getBlockState(pos);
				world.notifyBlockUpdate(pos, st, st, 2);
			}
		}
	}

	/** In steps of a batch; any salt at all shows. */
	private int bath()
	{
		return (Math.min(BATH_FULL, inventory.getStackInSlot(SLOT_SALT).getCount()) + SALT_PER_BATCH - 1) / SALT_PER_BATCH;
	}

	/** What the client is told of, all in one number. */
	private int clientKey()
	{
		return (((int)(heat * HEAT_STEPS) * 8 + bath()) * 2 + (fed ? 1 : 0)) * 8 + state;
	}

	/** It melts the salt itself, so it needs some to heat up; once molten the bath stays hot while the cell waits. */
	void process()
	{
		int before = state;
		fed = energy.getEnergyStored() > 0;
		boolean worked = false;
		if(signalled() != redstoneInverted)
			state = STATE_DISABLED;
		else
		{
			float hotter = hotter(heat, fluxed() ? FLUX_MELT_TICKS : MELT_TICKS);
			if(canWork())
			{
				worked = energy.use(fluxed() ? FLUX_ENERGY : ENERGY);
				state = !worked ? STATE_NO_POWER : hotter < 1 ? STATE_HEATING : STATE_RUNNING;
			}
			else if(hotter == 1 && !(worked = energy.use(HOLD_ENERGY)))        // canWork() set the state
				state = STATE_NO_POWER;
			if(worked)
				heat = hotter;
			if(state == STATE_RUNNING)
				work();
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

	/** A batch needs its salt, and room for all it gives; it sets the state when it cannot. */
	boolean canWork()
	{
		if(inventory.getStackInSlot(SLOT_SALT).getCount() < SALT_PER_BATCH)
		{
			progress = 0;             // taken out half way: the next one starts anew
			state = STATE_NO_INPUT;
		}
		else if(room(sodium) < SODIUM_PER_BATCH || room(chlorine) < CHLORINE_PER_BATCH)
			state = STATE_OUTPUT_FULL;
		else
			return true;
		return false;
	}

	private static int room(FluidTank tank)
	{
		return tank.getCapacity() - tank.getFluidAmount();
	}

	private boolean fluxed()
	{
		return !inventory.getStackInSlot(SLOT_FLUX).isEmpty();
	}

	private void take(int slot, int amount)
	{
		ItemStack s = inventory.getStackInSlot(slot).copy();
		s.shrink(amount);
		inventory.setStackInSlot(slot, s);
	}

	/** A tick of the batch. */
	private void work()
	{
		if(++progress < BATCH_TICKS)
			return;
		progress = 0;
		take(SLOT_SALT, SALT_PER_BATCH);
		if(fluxed() && ++fluxUsed >= FLUX_BATCHES)
		{
			fluxUsed = 0;
			take(SLOT_FLUX, 1);
		}
		sodium.fillInternal(new FluidStack(IAPlantFluids.liquidSodium, SODIUM_PER_BATCH), true);
		chlorine.fillInternal(new FluidStack(IAPlantFluids.chlorine, CHLORINE_PER_BATCH), true);
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		TileDownsCell m = getPort() == DownsCellStructure.PORT_REDSTONE ? getMaster() : null;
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
		return progress / (float)BATCH_TICKS;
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

	/** Sodium, chlorine, energy, and the heat in thousandths. */
	public int[] guiValues()
	{
		return new int[]{sodium.getFluidAmount(), chlorine.getFluidAmount(), energy.getEnergyStored(), (int)(heat * 1000)};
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
			NBTTagCompound items = m.getCompoundTag("inventory");
			items.setInteger("Size", SLOTS);              // saved before the flux: one slot
			inventory.deserializeNBT(items);
			fluxUsed = m.getInteger("fluxUsed");
			readTank(sodium, m.getCompoundTag("sodium"));
			readTank(chlorine, m.getCompoundTag("chlorine"));
			energy.set(m.getInteger("energy"));
			progress = m.getInteger("progress");
			heat = m.getFloat("heat");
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
			m.setTag("sodium", sodium.writeToNBT(new NBTTagCompound()));
			m.setTag("chlorine", chlorine.writeToNBT(new NBTTagCompound()));
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("progress", progress);
			m.setFloat("heat", heat);
			m.setInteger("fluxUsed", fluxUsed);
			m.setInteger("state", state);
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
		nbt.setByte("bath", (byte)bath());
		nbt.setByte("heat", (byte)(heat * HEAT_STEPS));
		nbt.setBoolean("powered", fed);
	}

	void readClient(NBTTagCompound nbt, boolean loaded)
	{
		readPart(nbt);
		renderBox = null;
		if(!isMaster())
			return;
		clientState = nbt.getByte("state");
		clientBath = nbt.getByte("bath") * SALT_PER_BATCH / (float)BATH_FULL;
		clientHeat = nbt.getByte("heat") / (float)HEAT_STEPS;
		clientPowered = nbt.getBoolean("powered");
		if(loaded)
		{
			shownBath = clientBath;
			shownHeat = clientHeat;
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
			renderBox = new AxisAlignedBB(layout().toWorld(getTriggerPos(), facing, mirrored, DownsCellStructure.SHAPE.minDx, DownsCellStructure.SHAPE.minDy, DownsCellStructure.SHAPE.minDz),
					layout().toWorld(getTriggerPos(), facing, mirrored, DownsCellStructure.SHAPE.maxDx, DownsCellStructure.SHAPE.maxDy, DownsCellStructure.SHAPE.maxDz)).grow(1);
		return renderBox;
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
		return isMaster() ? bathSound : isPart(RECTIFIER_PART) ? rectifierSound : isPart(PUMP_PART) ? pumpSound : isPart(HEAT_PART) ? heatSound : null;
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
}
