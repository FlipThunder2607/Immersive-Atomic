package immersiveatomic.common.block;

import immersiveatomic.common.IAConfig;
import immersiveatomic.common.MachineSettings;

import immersiveatomic.common.IASounds;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.multiblock.HFKilnStructure;
import immersiveatomic.common.multiblock.MultiblockHFKiln;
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
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;

/**
 * One part of a formed Hydrofluoric Acid Kiln: which template block it replaced and how the structure is turned. The
 * master part also holds the machine; the port parts hand their capability, on their own face only, to the master
 * (see {@link HFKilnStructure#PORTS}).
 *
 * A rotary kiln, in cycles of 10 s: a cycle starts with one fluorite dust and its sulfuric acid (and room for its
 * hydrofluoric acid and gypsum); while it runs it draws power (the coils and the motor turning the drum): the fluorite
 * reacts with the acid in the hot drum, the hydrofluoric acid gas goes up the gas line to the condenser and into its
 * tank, the gypsum comes out of the discharge head at the end. It also recovers the Hydrofluorinator's dilute acid (which
 * has a port of its own): the sulfuric acid holds its water back and hydrofluoric acid comes off, no fluorite and no
 * gypsum; that goes first, so the dilute tank does not stop the Hydrofluorinator.
 *
 * The drum works hot, as the Distiller's boiler: its coils heat it up before the first cycle (nothing is used up yet),
 * working holds the heat, standing loses it slowly. Without power the cycle waits; a redstone signal stops it (the hammer
 * inverts that).
 */
public class TileHFKiln extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	@Override
	protected Layout layout()
	{
		return MultiblockHFKiln.instance;
	}

	public TileHFKiln getMaster()
	{
		return (TileHFKiln)master();
	}

	// Provisional values
	/** Base numbers, scaled by the config's energy and time modifiers (configure, called by MachineSettings). */
	static final int BASE_ENERGY_PER_TICK = 64, BASE_HOLD_ENERGY = 8, BASE_CYCLE_TICKS = 200, BASE_HEAT_TICKS = 600, BASE_ENERGY_CAPACITY = 16000;
	public static int ENERGY_PER_TICK = BASE_ENERGY_PER_TICK, HOLD_ENERGY = BASE_HOLD_ENERGY, CYCLE_TICKS = BASE_CYCLE_TICKS, HEAT_TICKS = BASE_HEAT_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;

	public static void configure(IAConfig.CycleMachine c)
	{
		double energy = c.energyModifier, time = c.timeModifier;
		ENERGY_PER_TICK = MachineSettings.energy(BASE_ENERGY_PER_TICK, energy);
		CYCLE_TICKS = MachineSettings.time(BASE_CYCLE_TICKS, time);
		HEAT_TICKS = MachineSettings.time(BASE_HEAT_TICKS, time);
		HOLD_ENERGY = MachineSettings.energy(BASE_HOLD_ENERGY, energy);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, energy);
		ACID_CAPACITY = HF_CAPACITY = c.tankCapacity;
		PUSH_PER_TICK = c.outputRate;
		IDLE_PER_TICK = c.idleEnergy;
	}

	/** From hot to cold, standing. */
	public static final int COOL_TICKS = 2400;
	/** The drum's temperature, °C: cold, and driving the acid off. */
	public static final int COLD = 20, HOT = 250;
	/** The client hears of the heat in so many steps, at most this often. */
	static final int HEAT_STEPS = 100, SYNC_TICKS = 5;

	public static final int ACID_PER_CYCLE = 500, HF_PER_CYCLE = 500, GYPSUM_PER_CYCLE = 1;
	/** A recovery cycle: less acid back than the Neutralizer's fluorite would give, for half the sulfuric acid. */
	public static final int DILUTE_PER_RECOVERY = 1000, ACID_PER_RECOVERY = 250, HF_PER_RECOVERY = 400;
	/** Its control systems (panel, instruments) while it is not running (the user, 14/11/2026). */
	public static int IDLE_PER_TICK = 1;
	public static int ACID_CAPACITY = 16000, HF_CAPACITY = 16000, PUSH_PER_TICK = 100;
	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5, STATE_HEATING = 6;
	/** Fluorite in, gypsum out. Slots 2 to 5 were bucket slots, kept so that old machines give back what they held. */
	public static final int SLOT_FLUORITE = 0, SLOT_GYPSUM = 1, SLOTS = 6;
	/** Fluorite in any mod's ground form (Immersive Intelligence's too). */
	public static final String FLUORITE = "dustFluorite";


	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return slot == SLOT_FLUORITE && isFluorite(stack);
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
	final FluidTank acid = new FluidTank(ACID_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && fluid.getFluid().getName().equals(IAContent.fluidSulfuricAcid.getName());
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final FluidTank dilute = new FluidTank(ACID_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && fluid.getFluid().getName().equals(IAContent.fluidDiluteHydrofluoricAcid.getName());
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final FluidTank hf = new FluidTank(HF_CAPACITY)
	{
		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	/** Ticks into the current cycle; 0 = no cycle running. */
	int progress;
	/** The drum's heat, 0 to 1: it works at 1. */
	float heat;
	/** What the current cycle makes: hydrofluoric acid out of the dilute acid, or out of fluorite. */
	boolean recovering;
	int state = STATE_IDLE;
	boolean redstoneInverted;
	/** Where each sound plays (template offsets): the gearbox beside the motor, a heating coil under the drum, one on the drum. */
	static final int[] DRIVE_PART = {-1, 0, -1}, HEATER_PART = {-3, 0, 2}, DRUM_PART = {-2, 1, 1};
	/** The loops come in as their starts end (drum and drive 3 s, heater 1 s). */
	final LoopSound drumSound = new LoopSound(() -> IASounds.soundKilnDrumStart, () -> IASounds.soundKilnDrumLoop, () -> IASounds.soundKilnDrumStop, 60);
	final LoopSound drive = new LoopSound(() -> IASounds.soundKilnDriveStart, () -> IASounds.soundKilnDriveLoop, () -> IASounds.soundKilnDriveStop, 60);
	final LoopSound heater = new LoopSound(() -> IASounds.soundKilnHeaterStart, () -> IASounds.soundKilnHeaterLoop, () -> IASounds.soundKilnHeaterStop, 20);

	/** Running, as last sent to the clients (server), or as received (client): the drum turns, heating up too. */
	int sentState;
	public int clientState;
	/** Energy in the buffer, as last sent / as received: the red LED and the gauge's light. */
	boolean sentPowered, clientPowered;
	/** The heat's step, as last sent; the heat as received, and as drawn, easing. */
	int sentHeat;
	public float clientHeat, shownHeat, shownAt;
	/** Client, master: the drum's turn (degrees) and speed (0..1, easing up and down); the gears and rollers follow it. */
	public float drumAngle, drumSpeed;
	/** The drum's degrees per tick at full speed: one turn in 12 s. */
	public static final float DRUM_DEGREES_PER_TICK = 1.5F;
	/** Whole turns of the drum, the pinion (44/16) and the rollers (17.6/4.8) alike: the angle starts over without a jump. */
	static final float ANGLE_WRAP = 4320;

	public TileHFKiln()
	{
		acid.setCanDrain(false);
		dilute.setCanDrain(false);
		hf.setCanFill(false);
	}

	public static boolean isFluorite(ItemStack stack)
	{
		if(stack.isEmpty())
			return false;
		for(int id : OreDictionary.getOreIDs(stack))
			if(FLUORITE.equals(OreDictionary.getOreName(id)))
				return true;
		return false;
	}


	/** The fluorite port takes fluorite into its slot; the gypsum port gives the gypsum out. */
	final IItemHandler fluoritePort = port(SLOT_FLUORITE, true), gypsumPort = port(SLOT_GYPSUM, false);

	IItemHandler port(int slot, boolean in)
	{
		return new IItemHandler()
		{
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
		};
	}

	// ---------- the part ----------

	@Override
	public String boundsName()
	{
		return "hf_kiln";
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		boolean right;
		if(cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
			right = port == HFKilnStructure.PORT_ACID || port == HFKilnStructure.PORT_DILUTE || port == HFKilnStructure.PORT_HF;
		else if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
			right = port == HFKilnStructure.PORT_FLUORITE || port == HFKilnStructure.PORT_GYPSUM;
		else if(cap == CapabilityEnergy.ENERGY)
			right = port == HFKilnStructure.PORT_ENERGY;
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
			TileHFKiln m = getMaster();
			if(m != null)
			{
				int port = getPort();
				if(cap == CapabilityEnergy.ENERGY)
					return CapabilityEnergy.ENERGY.cast(m.energy);
				if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
					return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(port == HFKilnStructure.PORT_FLUORITE ? m.fluoritePort : m.gypsumPort);
				return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(port == HFKilnStructure.PORT_ACID ? m.acid : port == HFKilnStructure.PORT_DILUTE ? m.dilute : m.hf);
			}
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire): the master, the output ports and the animated parts stay
		if(TickRetire.idle(this, world.isRemote ? isMaster() || isPart(DRIVE_PART) || isPart(HEATER_PART) || isPart(DRUM_PART) : isMaster() || getPort() == HFKilnStructure.PORT_HF))
			return;
		if(world.isRemote)
		{
			if(isMaster())
			{
				drumSpeed += ((clientState == STATE_RUNNING ? 1 : 0) - drumSpeed) * 0.04F;
				drumAngle = (drumAngle + drumSpeed * DRUM_DEGREES_PER_TICK) % ANGLE_WRAP;
			}
			if(isPart(DRIVE_PART))
				drive.update(this, clientState(STATE_RUNNING));
			else if(isPart(HEATER_PART))
				heater.update(this, clientState(STATE_RUNNING) || clientState(STATE_HEATING));
			else if(isPart(DRUM_PART))
				drumSound.update(this, clientState(STATE_RUNNING));
			return;
		}
		if(getPort() == HFKilnStructure.PORT_HF)
			push();
		if(isMaster())
		{
			process();
			sync();
		}
	}

	// ---------- the kiln ----------
	/** The drum heats up on its own, with nothing in yet, and stays hot while it waits: it is ready when the fluorite comes. */
	void process()
	{
		int before = state;
		boolean worked = false;
		if(signalled() != redstoneInverted)
			state = STATE_DISABLED;
		else
		{
			float hotter = hotter(heat, HEAT_TICKS);
			boolean heating = hotter < 1;
			if(heating || progress > 0 || canStart())
			{
				worked = energy.use(ENERGY_PER_TICK);
				state = !worked ? STATE_NO_POWER : heating ? STATE_HEATING : STATE_RUNNING;
			}
			else if(!(worked = energy.use(HOLD_ENERGY)))        // canStart() set the state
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
				energy.use(IDLE_PER_TICK);                   // its control systems: the panel goes dark when it runs out
		}
		if(state != before || worked || heat > 0)
			markDirty();
	}

	/** A tick of the cycle. */
	private void work()
	{
		if(progress == 0)
			start();
		if(++progress < CYCLE_TICKS)
			return;
		hf.fillInternal(new FluidStack(IAContent.fluidHydrofluoricAcid, recovering ? HF_PER_RECOVERY : HF_PER_CYCLE), true);
		if(!recovering)
			output(SLOT_GYPSUM, new ItemStack(IAContent.itemGypsum, GYPSUM_PER_CYCLE));
		progress = 0;
	}

	/** Tells the clients when the kiln changes state, and of its heat as it changes. */
	void sync()
	{
		boolean powered = energy.getEnergyStored() > 0;
		int step = (int)(heat * HEAT_STEPS);
		if(state != sentState || powered != sentPowered || step != sentHeat && world.getTotalWorldTime() % SYNC_TICKS == 0)
		{
			sentHeat = step;
			sentState = state;
			sentPowered = powered;
			IBlockState st = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, st, st, 2);
		}
	}

	/** Whether the kiln has power, as the client knows it (the red LED and the gauge's light). */
	public boolean powered()
	{
		TileHFKiln m = getMaster();
		return m != null && m.clientPowered;
	}

	private boolean clientState(int state)
	{
		TileHFKiln m = getMaster();
		return m != null && m.clientState == state;
	}

	private boolean canRecover()
	{
		return dilute.getFluidAmount() >= DILUTE_PER_RECOVERY && acid.getFluidAmount() >= ACID_PER_RECOVERY;
	}

	/** A cycle needs its materials in and room for what it makes; it sets the state when it cannot start. */
	boolean canStart()
	{
		boolean recover = canRecover();
		if(!recover && (!isFluorite(inventory.getStackInSlot(SLOT_FLUORITE)) || acid.getFluidAmount() < ACID_PER_CYCLE))
		{
			state = STATE_NO_INPUT;
			return false;
		}
		if(hf.getCapacity() - hf.getFluidAmount() < (recover ? HF_PER_RECOVERY : HF_PER_CYCLE) || !recover && !canOutput(SLOT_GYPSUM, new ItemStack(IAContent.itemGypsum, GYPSUM_PER_CYCLE)))
		{
			state = STATE_OUTPUT_FULL;
			return false;
		}
		return true;
	}

	/** The materials are used up as the cycle starts. Dilute acid goes before fluorite. */
	private void start()
	{
		recovering = canRecover();
		if(recovering)
			dilute.drainInternal(DILUTE_PER_RECOVERY, true);
		else
			inventory.extractItem(SLOT_FLUORITE, 1, false);
		acid.drainInternal(recovering ? ACID_PER_RECOVERY : ACID_PER_CYCLE, true);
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

	/** The hydrofluoric acid port pushes into what stands in front of it. */
	void push()
	{
		TileHFKiln m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null || m.hf.getFluidAmount() <= 0)
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null || !out.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite()))
			return;
		IFluidHandler target = out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		FluidStack offer = m.hf.drainInternal(PUSH_PER_TICK, false);
		int taken = offer == null ? 0 : target.fill(offer, true);
		if(taken > 0)
			m.hf.drainInternal(taken, true);
	}

	public void toggleRedstone()
	{
		redstoneInverted = !redstoneInverted;
		markDirty();
	}

	@Override
	public float arrowDone()
	{
		return progress / (float)CYCLE_TICKS;
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		if(getPort() != HFKilnStructure.PORT_REDSTONE)
			return false;
		TileHFKiln m = getMaster();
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

	/** Acid, hydrofluoric acid, energy, progress, state, redstone mode, dilute acid, heat in thousandths. */
	public int[] guiValues()
	{
		return new int[]{acid.getFluidAmount(), hf.getFluidAmount(), energy.getEnergyStored(), progress, state, redstoneInverted ? 1 : 0, dilute.getFluidAmount(), (int)(heat * 1000)};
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
			readTank(acid, m.getCompoundTag("acid"));
			readTank(dilute, m.getCompoundTag("dilute"));
			readTank(hf, m.getCompoundTag("hf"));
			energy.set(m.getInteger("energy"));
			progress = m.getInteger("progress");
			heat = m.getFloat("heat");
			recovering = m.getBoolean("recovering");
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
			m.setTag("acid", acid.writeToNBT(new NBTTagCompound()));
			m.setTag("dilute", dilute.writeToNBT(new NBTTagCompound()));
			m.setTag("hf", hf.writeToNBT(new NBTTagCompound()));
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("progress", progress);
			m.setFloat("heat", heat);
			m.setBoolean("recovering", recovering);
			m.setInteger("state", state);
			m.setBoolean("redstoneInverted", redstoneInverted);
			nbt.setTag("machine", m);
		}
		return nbt;
	}

	/** The client needs the part (which block of the structure, how it is turned) and, on the master, whether it runs and how hot it is. */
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
		shownHeat = clientHeat;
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
			nbt.setByte("state", (byte)state);
			nbt.setBoolean("powered", energy.getEnergyStored() > 0);
			nbt.setByte("heat", (byte)(heat * HEAT_STEPS));
		}
	}

	void readClient(NBTTagCompound nbt)
	{
		readPart(nbt);
		clientState = nbt.getByte("state");
		clientPowered = nbt.getBoolean("powered");
		clientHeat = nbt.getByte("heat") / (float)HEAT_STEPS;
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
		if(isPart(HEATER_PART))
			return heater.shouldPlay(this, sound);
		if(isPart(DRUM_PART))
			return drumSound.shouldPlay(this, sound);
		return isPart(DRIVE_PART) && drive.shouldPlay(this, sound);
	}

	void stopSound()
	{
		if(world == null || !world.isRemote)
			return;
		if(isPart(DRIVE_PART))
			drive.stop(this);
		else if(isPart(HEATER_PART))
			heater.stop(this);
		else if(isPart(DRUM_PART))
			drumSound.stop(this);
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

	/** The master's box covers the whole machine (any turn): 5 blocks each way, 2 down, 3 up (the elevator's top). */
	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		return isMaster() ? new AxisAlignedBB(pos.add(-5, -2, -5), pos.add(6, 4, 6)) : super.getRenderBoundingBox();
	}
}
