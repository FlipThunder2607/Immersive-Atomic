package immersiveatomic.common.block;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.IARawMaterials;
import immersiveatomic.common.IASounds;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.multiblock.MultiblockDistiller;
import immersiveatomic.common.multiblock.DistillerStructure;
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
 * One part of a formed Distiller (25/12/2026). What stands in its feed tank says what it makes: water gives distilled water, and one salt every
 * so many batches; bleached oil, stripped with steam, gives insulating oil.
 *
 * The boiler works hot, and keeps the heat between batches: working holds it, standing loses it slowly. Its heaters run on energy; on water, steam in
 * the tank does their work instead. What a batch takes stays in the tanks until it ends; without power it waits where it was.
 */
public class TileDistiller extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	public static final int WATER_PER_BATCH = 1000, DISTILLED_PER_BATCH = 900, OIL_PER_BATCH = 500, INSULATING_PER_BATCH = 450;
	/** The steam an oil batch takes at its end; on water, what a tick takes in place of the heaters. */
	public static final int STEAM_PER_BATCH = 200, STEAM_PER_TICK = 1;
	/** Base numbers, scaled by the config (configure, called by MachineSettings). */
	static final int BASE_ENERGY = 128, BASE_HOLD_ENERGY = 16, BASE_WATER_TICKS = 100, BASE_OIL_TICKS = 400, BASE_HEAT_TICKS = 600, BASE_ENERGY_CAPACITY = 16000;
	public static int ENERGY = BASE_ENERGY, HOLD_ENERGY = BASE_HOLD_ENERGY, WATER_TICKS = BASE_WATER_TICKS, OIL_TICKS = BASE_OIL_TICKS, HEAT_TICKS = BASE_HEAT_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY,
			TANK_CAPACITY = 16000, STEAM_CAPACITY = 4000, PUSH_PER_TICK = 100, IDLE_ENERGY = 1;
	/** On water, its energy per tick while steam heats it, and the batches that give one salt. */
	public static int STEAM_ENERGY = 32, SALT_EVERY = 4;
	/** From hot to cold, standing. */
	public static final int COOL_TICKS = 2400;
	/** The boiler's temperature, °C: cold, boiling water, and stripping the oil. */
	public static final int COLD = 20, WATER_HOT = 100, OIL_HOT = 240;

	public static void configure(IAConfig.Distiller c)
	{
		ENERGY = MachineSettings.energy(BASE_ENERGY, c.energyModifier);
		HOLD_ENERGY = MachineSettings.energy(BASE_HOLD_ENERGY, c.energyModifier);
		WATER_TICKS = MachineSettings.time(BASE_WATER_TICKS, c.timeModifier);
		OIL_TICKS = MachineSettings.time(BASE_OIL_TICKS, c.timeModifier);
		HEAT_TICKS = MachineSettings.time(BASE_HEAT_TICKS, c.timeModifier);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, c.energyModifier);
		TANK_CAPACITY = c.tankCapacity;
		STEAM_CAPACITY = c.steamTankCapacity;
		PUSH_PER_TICK = c.outputRate;
		IDLE_ENERGY = c.idleEnergy;
		STEAM_ENERGY = MachineSettings.energy(ENERGY, c.steamEnergy);
		SALT_EVERY = c.saltEvery;
	}

	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5, STATE_HEATING = 6;
	public static final int SLOT_SALT = 0, SLOTS = 1;
	/** The client hears of a change at most this often. */
	static final int SYNC_TICKS = 5;
	/** The bin's heap grows up to so much salt; the client is told of the heat in so many steps. */
	static final int HEAP_FULL = 16, HEAT_STEPS = 100;

	@Override
	protected Layout layout()
	{
		return MultiblockDistiller.instance;
	}

	@Override
	public TileDistiller getMaster()
	{
		return (TileDistiller)master();
	}

	@Override
	public String boundsName()
	{
		return "distiller";
	}

	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		/** Only the machine fills it. */
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return false;
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
		{
			return stack;
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			markDirty();
		}
	};
	/** Water or bleached oil: whichever is in decides, until it is used up. */
	final FluidTank feed = new Tank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && (fluid.getFluid() == FluidRegistry.WATER || IAContent.isFluid(fluid.getFluid(), IAPlantFluids.bleachedOil));
		}

		/** What is left of the other feed, too little for a batch, is let go: it would keep the tank from ever changing. */
		@Override
		public int fill(FluidStack fluid, boolean doFill)
		{
			if(canFillFluidType(fluid) && getFluid() != null && fluid.getFluid() != getFluid().getFluid() && getFluidAmount() < (onOil() ? OIL_PER_BATCH : WATER_PER_BATCH))
			{
				if(!doFill)
					return Math.min(fluid.amount, getCapacity());
				setFluid(null);
			}
			return super.fill(fluid, doFill);
		}
	};
	final FluidTank steam = new Tank(STEAM_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && IAContent.isFluid(fluid.getFluid(), IAContent.fluidSteam);
		}
	};
	final FluidTank distillate = new Tank(TANK_CAPACITY);

	{
		feed.setCanDrain(false);
		steam.setCanDrain(false);
		distillate.setCanFill(false);
	}

	class Tank extends FluidTank
	{
		Tank(int capacity)
		{
			super(capacity);
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	}

	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	int progress, state = STATE_IDLE;
	/** Batches of water since the last salt. */
	int saltDue;
	/** The boiler's heat, 0 to 1: it works at 1. */
	float heat;
	/** Whether there was any energy this tick: the lamps. */
	boolean fed;
	/** Whether steam does the heaters' work: they are silent then. */
	boolean steamed;
	boolean redstoneInverted;
	int sent = -1;

	// ---------- client ----------
	public int clientState;
	public boolean clientPowered, clientOil, clientSteamed;
	/** The bin's salt and the boiler's heat, 0 to 1, as last told, and as drawn, easing. */
	public float clientHeap, clientHeat, shownHeap, shownHeat, shownAt;
	private AxisAlignedBB renderBox;
	/** Where the sounds play: the heaters, the pump and the salt screw's motor (the boiling's in the master, by the column). */
	static final int[] HEATER_PART = {-1, 0, 1}, PUMP_PART = {-4, 0, 1}, SCREW_PART = {-4, 1, 3};
	final LoopSound boilSound = loops(0), heaterSound = loops(1), pumpSound = loops(2), screwSound = loops(3);

	private static LoopSound loops(int i)
	{
		return new LoopSound(() -> IASounds.soundDistiller[i][0], () -> IASounds.soundDistiller[i][1], () -> IASounds.soundDistiller[i][2], 50);
	}

	/** Client: hot and working. On short power the boiler loses a hair of heat now and then. */
	public boolean clientMaking()
	{
		return clientState == STATE_RUNNING && clientHeat > .98F;
	}

	// ---------- ports ----------
	/** The salt's port only gives. */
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
			return stack;
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return inventory.extractItem(i, amount, simulate);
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
	};

	FluidTank portTank(int port)
	{
		return port == DistillerStructure.PORT_FEED ? feed : port == DistillerStructure.PORT_STEAM ? steam : port == DistillerStructure.PORT_DISTILLATE ? distillate : null;
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		if(cap == CapabilityEnergy.ENERGY)          // the socket on the cabinet's roof
			return port == DistillerStructure.PORT_ENERGY && (side == null || side == EnumFacing.UP);
		return (cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && portTank(port) != null || cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && port == DistillerStructure.PORT_SALT)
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
		TileDistiller m = portServes(cap, side) ? getMaster() : null;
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
		TileDistiller m = getMaster();
		EnumFacing face = portWorldFace();
		boolean salt = getPort() == DistillerStructure.PORT_SALT;
		if(m == null || face == null || (salt ? m.inventory.getStackInSlot(SLOT_SALT).isEmpty() : m.distillate.getFluidAmount() <= 0))
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null)
			return;
		if(salt)
		{
			IItemHandler target = out.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
			if(target != null && ItemHandlerHelper.insertItem(target, m.inventory.extractItem(SLOT_SALT, 1, true), true).isEmpty())
				ItemHandlerHelper.insertItem(target, m.inventory.extractItem(SLOT_SALT, 1, false), false);
			return;
		}
		IFluidHandler target = out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
		int taken = target == null ? 0 : target.fill(m.distillate.drainInternal(PUSH_PER_TICK, false), true);
		if(taken > 0)
			m.distillate.drainInternal(taken, true);
	}

	// ---------- each tick ----------
	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire)
		boolean outlet = getPort() == DistillerStructure.PORT_DISTILLATE || getPort() == DistillerStructure.PORT_SALT;
		if(TickRetire.idle(this, isMaster() || (world.isRemote ? isPart(HEATER_PART) || isPart(PUMP_PART) || isPart(SCREW_PART) : outlet)))
			return;
		if(world.isRemote)
		{
			// it grows by steps: the heaters hum, and once hot the boiler boils, the pump runs, and on water the screw carries the salt
			TileDistiller m = getMaster();
			if(isMaster())
				boilSound.update(this, clientMaking());
			else if(isPart(HEATER_PART))
				heaterSound.update(this, m != null && (m.clientState == STATE_RUNNING || m.clientState == STATE_HEATING) && !m.clientSteamed);
			else if(isPart(PUMP_PART))
				pumpSound.update(this, m != null && m.clientMaking());
			else if(isPart(SCREW_PART))
				screwSound.update(this, m != null && m.clientMaking() && !m.clientOil);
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

	private int heap()
	{
		return Math.min(HEAP_FULL, inventory.getStackInSlot(SLOT_SALT).getCount());
	}

	/** What the client is told of, all in one number. */
	private int clientKey()
	{
		return ((((int)(heat * HEAT_STEPS) * 32 + heap()) * 2 + (fed ? 1 : 0)) * 4 + (onOil() ? 2 : 0) + (steamed ? 1 : 0)) * 8 + state;
	}

	/** The boiler heats up on its own, with nothing in yet, and stays hot while it waits: it is ready when the feed comes. */
	void process()
	{
		int before = state;
		fed = energy.getEnergyStored() > 0;
		boolean worked = false;
		if(signalled() != redstoneInverted)
			state = STATE_DISABLED;
		else
		{
			float hotter = hotter(heat, HEAT_TICKS);
			boolean heating = hotter < 1;
			if(heating || canWork())
			{
				steamed = feed.getFluidAmount() > 0 && !onOil() && steam.getFluidAmount() >= STEAM_PER_TICK;
				worked = energy.use(steamed ? STEAM_ENERGY : ENERGY);
				if(worked && steamed)
					steam.drainInternal(STEAM_PER_TICK, true);
				state = !worked ? STATE_NO_POWER : heating ? STATE_HEATING : STATE_RUNNING;
			}
			else if(!(worked = energy.use(HOLD_ENERGY)))        // canWork() set the state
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

	private boolean onOil()
	{
		return feed.getFluid() != null && IAContent.isFluid(feed.getFluid().getFluid(), IAPlantFluids.bleachedOil);
	}

	/** A batch needs its feed, on oil its steam, and room for all it gives; it sets the state when it cannot. */
	boolean canWork()
	{
		boolean oil = onOil();
		FluidStack made = distillate.getFluid();
		if(feed.getFluidAmount() < (oil ? OIL_PER_BATCH : WATER_PER_BATCH) || oil && steam.getFluidAmount() < STEAM_PER_BATCH)
			state = STATE_NO_INPUT;
		else if(made != null && !IAContent.isFluid(made.getFluid(), oil ? IAPlantFluids.insulatingOil : IAPlantFluids.distilledWater)      // the other product still in the tank
				|| distillate.getCapacity() - distillate.getFluidAmount() < (oil ? INSULATING_PER_BATCH : DISTILLED_PER_BATCH)
				|| !oil && saltDue + 1 >= SALT_EVERY && inventory.getStackInSlot(SLOT_SALT).getCount() >= 64)
			state = STATE_OUTPUT_FULL;
		else
			return true;
		return false;
	}

	/** A tick of the batch. */
	private void work()
	{
		boolean oil = onOil();
		if(++progress < (oil ? OIL_TICKS : WATER_TICKS))
			return;
		progress = 0;
		feed.drainInternal(oil ? OIL_PER_BATCH : WATER_PER_BATCH, true);
		distillate.fillInternal(oil ? new FluidStack(IAPlantFluids.insulatingOil, INSULATING_PER_BATCH) : new FluidStack(IAPlantFluids.distilledWater, DISTILLED_PER_BATCH), true);
		if(oil)
			steam.drainInternal(STEAM_PER_BATCH, true);
		else if(++saltDue >= SALT_EVERY)
		{
			saltDue = 0;
			inventory.setStackInSlot(SLOT_SALT, new ItemStack(IARawMaterials.itemSalt, inventory.getStackInSlot(SLOT_SALT).getCount() + 1));
		}
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		TileDistiller m = getPort() == DistillerStructure.PORT_REDSTONE ? getMaster() : null;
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
		return progress / (float)(onOil() ? OIL_TICKS : WATER_TICKS);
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

	/** The feed, whether it is oil, the steam, the distillate, whether that is oil, energy, and the heat in thousandths. */
	public int[] guiValues()
	{
		FluidStack made = distillate.getFluid();
		return new int[]{feed.getFluidAmount(), onOil() ? 1 : 0, steam.getFluidAmount(), distillate.getFluidAmount(), made != null && IAContent.isFluid(made.getFluid(), IAPlantFluids.insulatingOil) ? 1 : 0,
				energy.getEnergyStored(), (int)(heat * 1000)};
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
			readTank(feed, m.getCompoundTag("feed"));
			readTank(steam, m.getCompoundTag("steam"));
			readTank(distillate, m.getCompoundTag("distillate"));
			saltDue = m.getInteger("saltDue");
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
			m.setTag("feed", feed.writeToNBT(new NBTTagCompound()));
			m.setTag("steam", steam.writeToNBT(new NBTTagCompound()));
			m.setTag("distillate", distillate.writeToNBT(new NBTTagCompound()));
			m.setInteger("saltDue", saltDue);
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("progress", progress);
			m.setFloat("heat", heat);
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
		nbt.setByte("heap", (byte)heap());
		nbt.setBoolean("oil", onOil());
		nbt.setBoolean("steamed", steamed);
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
		clientHeap = nbt.getByte("heap") / (float)HEAP_FULL;
		clientOil = nbt.getBoolean("oil");
		clientSteamed = nbt.getBoolean("steamed");
		clientHeat = nbt.getByte("heat") / (float)HEAT_STEPS;
		clientPowered = nbt.getBoolean("powered");
		if(loaded)
		{
			shownHeap = clientHeap;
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
			renderBox = new AxisAlignedBB(layout().toWorld(getTriggerPos(), facing, mirrored, DistillerStructure.SHAPE.minDx, DistillerStructure.SHAPE.minDy, DistillerStructure.SHAPE.minDz),
					layout().toWorld(getTriggerPos(), facing, mirrored, DistillerStructure.SHAPE.maxDx, DistillerStructure.SHAPE.maxDy, DistillerStructure.SHAPE.maxDz)).grow(1);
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
		return isMaster() ? boilSound : isPart(HEATER_PART) ? heaterSound : isPart(PUMP_PART) ? pumpSound : isPart(SCREW_PART) ? screwSound : null;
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
