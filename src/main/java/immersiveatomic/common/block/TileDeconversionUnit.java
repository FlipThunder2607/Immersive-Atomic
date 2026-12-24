package immersiveatomic.common.block;

import immersiveatomic.common.IAConfig;
import immersiveatomic.common.MachineSettings;

import immersiveatomic.common.IASounds;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.multiblock.DeconversionUnitStructure;
import immersiveatomic.common.multiblock.MachineStructure;
import immersiveatomic.common.multiblock.MultiblockDeconversionUnit;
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
import net.minecraft.util.math.Vec3d;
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
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * One part of a formed Deconversion Unit: which template block it replaced and how the structure is turned (see
 * {@link DeconversionUnitStructure}). The master part also holds the machine; the port parts hand their capability, on
 * their own face only, to the master.
 *
 * Cycles of 10 s: a cycle starts with its depleted uranium hexafluoride and steam (and room for its oxide and
 * hydrofluoric acid). The hexafluoride is hydrolysed with the steam in the reactor on the feed hood; the powder goes down
 * the rotary kiln through the electric furnace, where it becomes depleted uranium oxide, out of the discharge hood; the
 * hydrofluoric acid gas leaves through the candle filters and the condenser into its tank. It draws power while it runs
 * (the furnace and the kiln's motor); without power the cycle waits; a redstone signal stops it (the hammer inverts that).
 *
 * The filters breathe: every cycle leaves some oxide dust on the candles. Once they are full, steam blown back through them
 * shakes it off before the next cycle and gives one more oxide. Without the steam for that, over what the cycle itself needs,
 * or without room for the oxide, the machine goes on, only slower, until it can clean them.
 */
public class TileDeconversionUnit extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	@Override
	protected Layout layout()
	{
		return MultiblockDeconversionUnit.instance;
	}

	public TileDeconversionUnit getMaster()
	{
		return (TileDeconversionUnit)master();
	}

	/** 23/12/2026: one machine takes all the hexafluoride a Fluorination Unit gives. */
	/** Base numbers, scaled by the config's energy and time modifiers (configure, called by MachineSettings). */
	static final int BASE_ENERGY_PER_TICK = 192, BASE_CYCLE_TICKS = 200, BASE_ENERGY_CAPACITY = 32000;
	public static int ENERGY_PER_TICK = BASE_ENERGY_PER_TICK, CYCLE_TICKS = BASE_CYCLE_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;

	public static void configure(IAConfig.DeconversionUnit c)
	{
		double energy = c.energyModifier, time = c.timeModifier;
		ENERGY_PER_TICK = MachineSettings.energy(BASE_ENERGY_PER_TICK, energy);
		CYCLE_TICKS = MachineSettings.time(BASE_CYCLE_TICKS, time);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, energy);
		UF6_CAPACITY = STEAM_CAPACITY = HF_CAPACITY = c.tankCapacity;
		PUSH_PER_TICK = c.outputRate;
		IDLE_PER_TICK = c.idleEnergy;
		CLOGGED_TICKS = MachineSettings.time(CYCLE_TICKS, 1 + c.cloggedFilterSlowdown / 100D);
	}

	public static final int UF6_PER_CYCLE = 1000, STEAM_PER_CYCLE = 500, HF_PER_CYCLE = 600, OXIDE_PER_CYCLE = 2;
	/** The filters: full of dust after so many cycles; the steam that cleans them and the oxide it gives back. */
	public static final int DUST_FULL = 10, STEAM_PER_CLEANING = 250, OXIDE_PER_CLEANING = 1;
	/** A cycle with the filters full. */
	public static int CLOGGED_TICKS = 300;
	/** Its control systems (panel, instruments) while it is not running (the user, 14/11/2026). */
	public static int IDLE_PER_TICK = 1;
	public static int UF6_CAPACITY = 16000, STEAM_CAPACITY = 16000, HF_CAPACITY = 16000, PUSH_PER_TICK = 100;
	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5;
	/** The oxide out. Slots 1 to 6 were bucket slots, kept so that old machines give back what they held. */
	public static final int SLOT_OXIDE = 0, SLOTS = 7;


	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return false;   // the oxide only comes from the machine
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
	final FluidTank uf6 = inTank(UF6_CAPACITY, () -> IAContent.fluidUF6Depleted);
	final FluidTank steam = inTank(STEAM_CAPACITY, () -> IAContent.fluidSteam);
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
	/** The cycles of dust on the filters' candles, 0 to DUST_FULL. */
	int dust;
	int state = STATE_IDLE;
	boolean redstoneInverted;
	/** Where each sound plays (template offsets): the kiln (the master, in the furnace), the furnace's heating, the
	 * kiln's motor and gearbox (the base under them), the hydrolysis reactor, the candle filters. */
	static final int[] HEATER_PART = {-6, 2, 1}, DRIVE_PART = {-4, 1, 4}, REACTOR_PART = {-5, 6, -3}, FILTER_PART = {-3, 5, 1};
	/** The loops come in as their starts end; the drive keeps the HF Kiln's sound (motor and gears). */
	final LoopSound kilnSound = new LoopSound(() -> IASounds.soundDeconvKilnStart, () -> IASounds.soundDeconvKilnLoop, () -> IASounds.soundDeconvKilnStop, 40);
	final LoopSound drive = new LoopSound(() -> IASounds.soundKilnDriveStart, () -> IASounds.soundKilnDriveLoop, () -> IASounds.soundKilnDriveStop, 60);
	final LoopSound heater = new LoopSound(() -> IASounds.soundDeconvFurnaceStart, () -> IASounds.soundDeconvFurnaceLoop, () -> IASounds.soundDeconvFurnaceStop, 24);
	final LoopSound reactor = new LoopSound(() -> IASounds.soundDeconvReactorStart, () -> IASounds.soundDeconvReactorLoop, () -> IASounds.soundDeconvReactorStop, 30);
	final LoopSound filterSound = new LoopSound(() -> IASounds.soundDeconvFiltersStart, () -> IASounds.soundDeconvFiltersLoop, () -> IASounds.soundDeconvFiltersStop, 24);

	/** Client, master: the kiln's turn (degrees) and speed (0..1, easing up and down); the pinion and rollers follow it. */
	public float drumAngle, drumSpeed;
	/** The kiln's degrees per tick at full speed: one turn in 9 s. */
	public static final float DRUM_DEGREES_PER_TICK = 2.0F;

	/** Running, as last sent to the clients (server), or as received (client). */
	boolean sentRunning, clientRunning, sentPowered, clientPowered;

	/** The filters' dust: as last sent, as received, as drawn (RenderDeconversionUnit, easing); the ticks left of the steam blown back. */
	int sentDust, signal = -1;
	public int clientDust, blowing;
	public float shownDust, dustAt;
	public static final int BLOW_TICKS = 40;
	/** The condenser's chimney: how strong its haze is, easing. */
	private float exhaust;
	private AxisAlignedBB renderBox;

	public TileDeconversionUnit()
	{
		hf.setCanFill(false);
	}

	FluidTank inTank(int capacity, java.util.function.Supplier<Fluid> accepted)
	{
		FluidTank t = new FluidTank(capacity)
		{
			@Override
			public boolean canFillFluidType(FluidStack f)
			{
				return f != null && f.getFluid().getName().equals(accepted.get().getName());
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


	/** The oxide port gives the oxide out (nothing goes in). */
	final IItemHandler oxidePort = new IItemHandler()
	{
		@Override
		public int getSlots()
		{
			return 1;
		}

		@Override
		public ItemStack getStackInSlot(int i)
		{
			return inventory.getStackInSlot(SLOT_OXIDE);
		}

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			return stack;
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return inventory.extractItem(SLOT_OXIDE, amount, simulate);
		}

		@Override
		public int getSlotLimit(int i)
		{
			return 64;
		}
	};

	// ---------- the part ----------

	@Override
	public String boundsName()
	{
		return "deconversion_unit";
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		if(cap == CapabilityEnergy.ENERGY)          // the socket on the cabinet's roof
			return port == DeconversionUnitStructure.PORT_ENERGY && (side == null || side == EnumFacing.UP);
		boolean right;
		if(cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
			right = port == DeconversionUnitStructure.PORT_UF6 || port == DeconversionUnitStructure.PORT_STEAM || port == DeconversionUnitStructure.PORT_HF;
		else if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
			right = port == DeconversionUnitStructure.PORT_OXIDE;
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
			TileDeconversionUnit m = getMaster();
			if(m != null)
			{
				int port = getPort();
				if(cap == CapabilityEnergy.ENERGY)
					return CapabilityEnergy.ENERGY.cast(m.energy);
				if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
					return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(m.oxidePort);
				FluidTank t = port == DeconversionUnitStructure.PORT_UF6 ? m.uf6 : port == DeconversionUnitStructure.PORT_STEAM ? m.steam : m.hf;
				return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(t);
			}
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire): the master, the output ports and the animated parts stay
		if(TickRetire.idle(this, world.isRemote ? isMaster() || isPart(HEATER_PART) || isPart(DRIVE_PART) || isPart(REACTOR_PART) || isPart(FILTER_PART) : isMaster() || getPort() == DeconversionUnitStructure.PORT_HF || getPort() == DeconversionUnitStructure.PORT_OXIDE))
			return;
		if(world.isRemote)
		{
			boolean on = running();
			if(isMaster())
			{
				drumSpeed += ((on ? 1 : 0) - drumSpeed) * 0.04F;
				drumAngle = (drumAngle + drumSpeed * DRUM_DEGREES_PER_TICK) % (360 * 36);	// 36 turns bring the pinion (44:18) and the rollers (17:4) round whole, so nothing jumps
				kilnSound.update(this, on);
				exhaust += ((on ? 1 : 0) - exhaust) * 0.02F;
				immersiveatomic.client.DeconversionEffects.tick(this, exhaust, blowing > 0);
				if(blowing == BLOW_TICKS)                   // from between the two filters
					LoopSound.play(this, modelPoint(-3, 110, 25), IASounds.soundDeconvFiltersBlast, LoopSound.BIG);
				if(blowing > 0)
					blowing--;
			}
			else if(isPart(HEATER_PART))
				heater.update(this, on);
			else if(isPart(DRIVE_PART))
				drive.update(this, on);
			else if(isPart(REACTOR_PART))
				reactor.update(this, on);
			else if(isPart(FILTER_PART))
				filterSound.update(this, on);
			return;
		}
		if(getPort() == DeconversionUnitStructure.PORT_HF)
			push();
		else if(getPort() == DeconversionUnitStructure.PORT_OXIDE && world.getTotalWorldTime() % 8 == 0)
			pushOxide();
		if(isMaster())
		{
			process();
			if(state != STATE_RUNNING)
				energy.use(IDLE_PER_TICK);                   // its control systems, while it waits: the panel goes dark when it runs out
			sync();
			int now = dustSignal();
			if(now != signal)
			{
				signal = now;
				world.updateComparatorOutputLevel(getTriggerPos(), getBlockType());
			}
		}
	}

	// ---------- the process ----------
	void process()
	{
		int before = state;
		if(signalled() != redstoneInverted)
			state = STATE_DISABLED;
		else if(progress == 0 && !start())
		{
			// start() set the state
		}
		else if(!energy.use(ENERGY_PER_TICK))
			state = STATE_NO_POWER;
		else
		{
			state = STATE_RUNNING;
			if(++progress >= cycleTicks())
			{
				if(dust < DUST_FULL)
					dust++;
				hf.fillInternal(new FluidStack(IAContent.fluidHydrofluoricAcid, HF_PER_CYCLE), true);
				output(SLOT_OXIDE, new ItemStack(IAContent.itemDepletedUraniumOxide, OXIDE_PER_CYCLE));
				progress = 0;
			}
		}
		if(state != before)
			markDirty();
	}

	/** This cycle's length: the filters only change between two cycles. */
	int cycleTicks()
	{
		return dust >= DUST_FULL ? CLOGGED_TICKS : CYCLE_TICKS;
	}

	/** The comparator's: the dust on the filters, 15 when full. */
	int dustSignal()
	{
		return dust * 15 / DUST_FULL;
	}

	/** Tells the clients when the machine starts or stops (its sounds). */
	void sync()
	{
		boolean on = state == STATE_RUNNING, powered = energy.getEnergyStored() > 0;
		if(on != sentRunning || powered != sentPowered || dust != sentDust)
		{
			sentRunning = on;
			sentPowered = powered;
			sentDust = dust;
			IBlockState st = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, st, st, 2);
		}
	}

	/** Whether the machine has power, as the client knows it (the red LED and the manometers' light). */
	public boolean powered()
	{
		TileDeconversionUnit m = getMaster();
		return m != null && m.clientPowered;
	}

	/** Whether the machine runs, as the client knows it. */
	public boolean running()
	{
		TileDeconversionUnit m = getMaster();
		return m != null && m.clientRunning;
	}

	/** Whether the filters are full, as the client knows it (the yellow LED). */
	public boolean clogged()
	{
		return clientDust >= DUST_FULL;
	}

	/** A cycle starts with its hexafluoride and steam in and room for its acid and oxide; they are used up as it starts. */
	boolean start()
	{
		if(uf6.getFluidAmount() < UF6_PER_CYCLE || steam.getFluidAmount() < STEAM_PER_CYCLE)
		{
			state = STATE_NO_INPUT;
			return false;
		}
		if(hf.getCapacity() - hf.getFluidAmount() < HF_PER_CYCLE || !canOutput(SLOT_OXIDE, new ItemStack(IAContent.itemDepletedUraniumOxide, OXIDE_PER_CYCLE)))
		{
			state = STATE_OUTPUT_FULL;
			return false;
		}
		if(energy.getEnergyStored() < ENERGY_PER_TICK)
		{
			state = STATE_NO_POWER;
			return false;
		}
		if(dust >= DUST_FULL)
			clean();
		uf6.drainInternal(UF6_PER_CYCLE, true);
		steam.drainInternal(STEAM_PER_CYCLE, true);
		return true;
	}

	/** Blows the full filters clean, unless that would take the steam of the cycle about to start or the oxide has nowhere to go. */
	private void clean()
	{
		if(steam.getFluidAmount() < STEAM_PER_CYCLE + STEAM_PER_CLEANING || !canOutput(SLOT_OXIDE, new ItemStack(IAContent.itemDepletedUraniumOxide, OXIDE_PER_CYCLE + OXIDE_PER_CLEANING)))
			return;
		steam.drainInternal(STEAM_PER_CLEANING, true);
		output(SLOT_OXIDE, new ItemStack(IAContent.itemDepletedUraniumOxide, OXIDE_PER_CLEANING));
		dust = 0;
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
		TileDeconversionUnit m = getMaster();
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

	/** The oxide port hands the oxide on, one at a time, to a conveyor, chest or pipe at its face. */
	void pushOxide()
	{
		TileDeconversionUnit m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null || m.inventory.getStackInSlot(SLOT_OXIDE).isEmpty())
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null || !out.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite()))
			return;
		IItemHandler target = out.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		ItemStack one = m.inventory.extractItem(SLOT_OXIDE, 1, true);
		if(ItemHandlerHelper.insertItem(target, one, true).isEmpty())
			ItemHandlerHelper.insertItem(target, m.inventory.extractItem(SLOT_OXIDE, 1, false), false);
	}

	public void toggleRedstone()
	{
		redstoneInverted = !redstoneInverted;
		markDirty();
	}

	@Override
	public float arrowDone()
	{
		return progress / (float)cycleTicks();
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		if(getPort() != DeconversionUnitStructure.PORT_REDSTONE)
			return false;
		TileDeconversionUnit m = getMaster();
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

	/** Hexafluoride, steam, hydrofluoric acid, energy, progress, state, redstone mode. */
	public int[] guiValues()
	{
		return new int[]{uf6.getFluidAmount(), steam.getFluidAmount(), hf.getFluidAmount(), energy.getEnergyStored(), progress, state, redstoneInverted ? 1 : 0};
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
			readTank(uf6, m.getCompoundTag("uf6"));
			readTank(steam, m.getCompoundTag("steam"));
			readTank(hf, m.getCompoundTag("hf"));
			energy.set(m.getInteger("energy"));
			progress = m.getInteger("progress");
			dust = m.getInteger("dust");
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
			m.setTag("uf6", uf6.writeToNBT(new NBTTagCompound()));
			m.setTag("steam", steam.writeToNBT(new NBTTagCompound()));
			m.setTag("hf", hf.writeToNBT(new NBTTagCompound()));
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("progress", progress);
			m.setInteger("dust", dust);
			m.setInteger("state", state);
			m.setBoolean("redstoneInverted", redstoneInverted);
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
		blowing = 0;                 // only just loaded: nothing was blown clean now
		shownDust = clientDust;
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
			nbt.setByte("dust", (byte)dust);
		}
	}

	void readClient(NBTTagCompound nbt)
	{
		readPart(nbt);
		clientRunning = nbt.getBoolean("running");
		clientPowered = nbt.getBoolean("powered");
		int before = clientDust;
		clientDust = nbt.getByte("dust");
		if(clientDust < before)
			blowing = BLOW_TICKS;
		renderBox = null;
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
			return kilnSound.shouldPlay(this, sound);
		if(isPart(HEATER_PART))
			return heater.shouldPlay(this, sound);
		if(isPart(DRIVE_PART))
			return drive.shouldPlay(this, sound);
		if(isPart(FILTER_PART))
			return filterSound.shouldPlay(this, sound);
		return isPart(REACTOR_PART) && reactor.shouldPlay(this, sound);
	}

	void stopSound()
	{
		if(world == null || !world.isRemote)
			return;
		if(isMaster())
			kilnSound.stop(this);
		else if(isPart(HEATER_PART))
			heater.stop(this);
		else if(isPart(DRIVE_PART))
			drive.stop(this);
		else if(isPart(REACTOR_PART))
			reactor.stop(this);
		else if(isPart(FILTER_PART))
			filterSound.stop(this);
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

	private BlockPos at(int dx, int dy, int dz)
	{
		return layout().toWorld(getTriggerPos(), facing, mirrored, dx, dy, dz);
	}

	/** The world's point of one in the Blockbench model's units (16 to the block, the trigger's middle at 16, 24, 64), and a direction. */
	public Vec3d modelPoint(double x, double y, double z)
	{
		BlockPos t = getTriggerPos();
		return modelDirection(x - 16, y - 24, z - 64).add(t.getX() + .5, t.getY() + .5, t.getZ() + .5);
	}

	public Vec3d modelDirection(double x, double y, double z)
	{
		int turns = layout().turns(facing);
		int[] ex = layout().rotate(1, 0, turns, mirrored), ez = layout().rotate(0, 1, turns, mirrored);
		double u = z / 16, v = -x / 16;
		return new Vec3d(ex[0] * u + ez[0] * v, y / 16, ex[1] * u + ez[1] * v);
	}

	/** The master's box covers the whole machine. */
	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		if(!isMaster())
			return super.getRenderBoundingBox();
		MachineStructure s = DeconversionUnitStructure.SHAPE;
		if(renderBox == null)
			renderBox = new AxisAlignedBB(at(s.minDx, s.minDy, s.minDz), at(s.maxDx, s.maxDy, s.maxDz)).grow(1);
		return renderBox;
	}
}
