package immersiveatomic.common.block;

import java.util.Random;
import java.util.function.Supplier;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.IASounds;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.OilWear;
import immersiveatomic.common.item.ItemUHPElectrode;
import immersiveatomic.common.multiblock.FluorinationUnitStructure;
import immersiveatomic.common.multiblock.MultiblockFluorinationUnit;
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
 * One part of a formed Fluorination Unit (23/12/2026): green salt and hydrofluoric acid in, natural uranium hexafluoride and hydrogen
 * out, and now and then fluorination ash. The fluorine for it is made on the spot, in three cells with a graphite electrode each.
 *
 * The fluorine charge: with acid, oil and an electrode the cells fill the machine with fluorine, faster the more electrodes are
 * fitted, and only then can the flame burn. They do so without salt too, and hold it on little power while the machine waits (25/12/2026).
 * Without power or one of those, or switched off, it goes slowly down; the cycle waits where it was. What a cycle takes stays in the
 * slot and the tank until it ends.
 *
 * In the row (see {@link TileRowMachine}) it shares the acid with the Hydrofluorinator, and its hydrogen goes back to the Reduction Unit.
 */
public class TileFluorinationUnit extends TileRowMachine implements ITickable, IHammerInteraction, ISoundTile
{
	/** Base numbers, scaled by the config (configure, called by MachineSettings). */
	static final int BASE_ENERGY = 512, BASE_HOLD_ENERGY = 64, BASE_CYCLE_TICKS = 200, BASE_ENERGY_CAPACITY = 32000;
	public static int ENERGY = BASE_ENERGY, HOLD_ENERGY = BASE_HOLD_ENERGY, CYCLE_TICKS = BASE_CYCLE_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY, TANK_CAPACITY = 16000, OIL_CAPACITY = 4000,
			PUSH_PER_TICK = 100, IDLE_ENERGY = 1;
	public static double OIL_WEAR = 1;
	public static final int ACID_PER_CYCLE = 500, HEXAFLUORIDE_PER_CYCLE = 1000, HYDROGEN_PER_CYCLE = 125, CYCLES_PER_ASH = 4;

	public static void configure(IAConfig.FluorinationUnit c)
	{
		ENERGY = MachineSettings.energy(BASE_ENERGY, c.energyModifier);
		HOLD_ENERGY = MachineSettings.energy(BASE_HOLD_ENERGY, c.energyModifier);
		CYCLE_TICKS = MachineSettings.time(BASE_CYCLE_TICKS, c.timeModifier);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, c.energyModifier);
		TANK_CAPACITY = c.tankCapacity;
		OIL_CAPACITY = c.oilTankCapacity;
		PUSH_PER_TICK = c.outputRate;
		IDLE_ENERGY = c.idleEnergy;
		OIL_WEAR = c.oilWearModifier;
	}

	/** The fluorine charge: each electrode adds one a tick (ten seconds with three), one is lost a tick while the cells stand still. */
	public static final int CHARGE_FULL = 600, ELECTRODES = 3;
	/** The electrodes wear as the Acheson Furnace's: one step for so many ticks at work. */
	static final int WEAR_STEP = 20;

	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5, STATE_CHARGING = 6;
	/** The salt, the three electrodes, the ash. */
	public static final int SLOT_SALT = 0, SLOT_ELECTRODE = 1, SLOT_ASH = 4, SLOTS = 5;
	/** The client hears of a change at most this often, and of the charge in this many steps. */
	static final int SYNC_TICKS = 5, CHARGE_STEPS = 50;

	@Override
	int place()
	{
		return FLUORINATION;
	}

	@Override
	protected Layout layout()
	{
		return MultiblockFluorinationUnit.instance;
	}

	@Override
	public TileFluorinationUnit getMaster()
	{
		return (TileFluorinationUnit)master();
	}

	@Override
	public String boundsName()
	{
		return "fluorination_unit";
	}

	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return slot == SLOT_SALT ? stack.getItem() == IAContent.itemGreenSalt : slot < SLOT_ASH && isElectrode(stack);
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return slot >= SLOT_ELECTRODE && slot < SLOT_ASH ? 1 : super.getSlotLimit(slot);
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

	static boolean isElectrode(ItemStack stack)
	{
		return ItemUHPElectrode.isGraphite(stack);
	}

	/** One of the machine's tanks: for one fluid, by name (it may be another mod's). */
	class Tank extends FluidTank
	{
		private final Supplier<Fluid> only;

		Tank(int capacity, boolean in, Supplier<Fluid> only)
		{
			super(capacity);
			this.only = only;
			setCanFill(in);
			setCanDrain(!in);
		}

		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return canFill() && fluid != null && fluid.getFluid().getName().equals(only.get().getName());
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	}

	final FluidTank acid = new Tank(TANK_CAPACITY, true, () -> IAContent.fluidHydrofluoricAcid), oil = new Tank(OIL_CAPACITY, true, () -> IAPlantFluids.insulatingOil),
			hexafluoride = new Tank(TANK_CAPACITY, false, () -> IAContent.fluidUF6), hydrogen = new Tank(TANK_CAPACITY, false, () -> IAContent.fluidHydrogen);
	final OilWear oilWear = new OilWear();
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	int progress, state = STATE_IDLE;
	/** The fluorine charge, 0 to CHARGE_FULL; the ticks at work since the electrodes last wore; the cycles since the last ash. */
	int charge, worked, cycles;
	/** Whether there was any energy this tick: the lamps. */
	boolean fed;
	boolean redstoneInverted;
	long sent = -1;
	int signal = -1;

	// ---------- client ----------
	public int clientState;
	public boolean clientPowered;
	/** The electrodes that are in, a bit each. */
	public int clientElectrodes;
	/** The fluorine charge (0 to 1): as the server says, and as drawn, easing; this tick's and the last one's. */
	public float clientCharge, chargeShown, chargeLast;
	/** The flame zone's heat (0 to 1), as drawn. */
	public float flameShown, flameLast;
	private AxisAlignedBB renderBox;

	/** Where the sounds play: the cells, the bucket elevator by its foot (the flame's in the master). */
	static final int[] CELLS_PART = {-7, 2, -3}, ELEVATOR_PART = {-4, 1, -3};
	final LoopSound cellsSound = new LoopSound(() -> IASounds.soundFluorination[0][0], () -> IASounds.soundFluorination[0][1], () -> IASounds.soundFluorination[0][2], 60);
	/** The Hydrofluorinator's elevator, the same machine. */
	final LoopSound elevatorSound = new LoopSound(() -> IASounds.soundHydrofluorinator[1][0], () -> IASounds.soundHydrofluorinator[1][1], () -> IASounds.soundHydrofluorinator[1][2], 50);
	final LoopSound flameSound = new LoopSound(() -> IASounds.soundFluorination[1][0], () -> IASounds.soundFluorination[1][1], () -> IASounds.soundFluorination[1][2], 50).volume(LoopSound.BIG);

	// ---------- ports ----------
	/** The green salt's inlet, which also takes the electrodes to the cells that have none, one each. */
	class SaltPort implements IItemHandler
	{
		@Override public int getSlots() { return 1; }
		@Override public ItemStack getStackInSlot(int i) { return ItemStack.EMPTY; }
		@Override public ItemStack extractItem(int i, int amount, boolean simulate) { return ItemStack.EMPTY; }
		@Override public int getSlotLimit(int i) { return 64; }
		@Override public boolean isItemValid(int i, ItemStack stack) { return inventory.isItemValid(SLOT_SALT, stack) || isElectrode(stack); }

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			if(!isElectrode(stack))
				return inventory.insertItem(SLOT_SALT, stack, simulate);
			for(int e = 0; e < ELECTRODES && !stack.isEmpty(); e++)
				stack = inventory.insertItem(SLOT_ELECTRODE + e, stack, simulate);
			return stack;
		}
	}

	/** The ash's outlet. */
	class AshPort implements IItemHandler
	{
		@Override public int getSlots() { return 1; }
		@Override public ItemStack getStackInSlot(int i) { return inventory.getStackInSlot(SLOT_ASH); }
		@Override public ItemStack insertItem(int i, ItemStack stack, boolean simulate) { return stack; }
		@Override public ItemStack extractItem(int i, int amount, boolean simulate) { return inventory.extractItem(SLOT_ASH, amount, simulate); }
		@Override public int getSlotLimit(int i) { return 64; }
		@Override public boolean isItemValid(int i, ItemStack stack) { return false; }
	}

	final IItemHandler saltPort = new SaltPort(), ashPort = new AshPort();

	IItemHandler itemPort(int port)
	{
		return port == FluorinationUnitStructure.PORT_SALT ? saltPort : port == FluorinationUnitStructure.PORT_ASH ? ashPort : null;
	}

	FluidTank portTank(int port)
	{
		return port == FluorinationUnitStructure.PORT_ACID ? acid : port == FluorinationUnitStructure.PORT_OIL ? oil : port == FluorinationUnitStructure.PORT_HEXAFLUORIDE ? hexafluoride
				: port == FluorinationUnitStructure.PORT_HYDROGEN ? hydrogen : null;
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		if(cap == CapabilityEnergy.ENERGY)          // the socket on the cabinet's roof
			return port == FluorinationUnitStructure.PORT_ENERGY && (side == null || side == EnumFacing.UP);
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
		TileFluorinationUnit m = portServes(cap, side) ? getMaster() : null;
		if(m == null)
			return super.getCapability(cap, side);
		if(cap == CapabilityEnergy.ENERGY)
			return CapabilityEnergy.ENERGY.cast(m.energy);
		return cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(m.itemPort(getPort()))
				: CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.portTank(getPort()));
	}

	static boolean isOutlet(int port)
	{
		return port == FluorinationUnitStructure.PORT_HEXAFLUORIDE || port == FluorinationUnitStructure.PORT_HYDROGEN || port == FluorinationUnitStructure.PORT_ASH;
	}

	/** The Reduction Unit of a whole row, which the hydrogen goes back to; null in a shorter one. */
	TileReductionUnit reduction()
	{
		TileRowMachine middle = beside(-1), first = middle == null ? null : middle.beside(-1);
		return (TileReductionUnit)first;
	}

	/** The hydrogen its port may give away: all of it, or what is over half a tank when the reduction uses it. */
	int spareHydrogen()
	{
		return hydrogen.getFluidAmount() - (reduction() == null ? 0 : hydrogen.getCapacity() / 2);
	}

	/** The output ports push into what stands in front of them. */
	void push()
	{
		TileFluorinationUnit m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null)
			return;
		IItemHandler items = m.itemPort(getPort());
		if(items != null)
		{
			ItemStack one = items.extractItem(0, 1, true);
			TileEntity out = one.isEmpty() ? null : loadedTile(world, pos.offset(face));
			IItemHandler target = out == null ? null : out.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
			if(target != null && ItemHandlerHelper.insertItem(target, one, true).isEmpty())
				ItemHandlerHelper.insertItem(target, items.extractItem(0, 1, false), false);
			return;
		}
		FluidTank tank = m.portTank(getPort());
		int amount = tank.getFluidAmount() <= 0 ? 0 : Math.min(PUSH_PER_TICK, tank == m.hydrogen ? m.spareHydrogen() : tank.getFluidAmount());
		TileEntity out = amount <= 0 ? null : loadedTile(world, pos.offset(face));
		IFluidHandler target = out == null ? null : out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
		int taken = target == null ? 0 : target.fill(tank.drainInternal(amount, false), true);
		if(taken > 0)
			tank.drainInternal(taken, true);
	}

	// ---------- each tick ----------
	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire)
		boolean outlet = isOutlet(getPort());
		if(TickRetire.idle(this, isMaster() || (world.isRemote ? isPart(CELLS_PART) || isPart(ELEVATOR_PART) : outlet)))
			return;
		if(world.isRemote)
		{
			TileFluorinationUnit m = getMaster();
			boolean working = m != null && m.clientState == STATE_RUNNING;
			if(isMaster())
			{
				flameSound.update(this, working);
				chargeLast = chargeShown;
				chargeShown += MathHelper.clamp(clientCharge - chargeShown, -.01F, .01F);
				flameLast = flameShown;
				flameShown = MathHelper.clamp(flameShown + (working ? .02F : -.01F), 0, 1);
				if(working || clientState == STATE_CHARGING)
					immersiveatomic.client.FluorinationEffects.tick(this);
				immersiveatomic.client.ChimneyEffects.fluorination(this, exhaust(working ? 1 : clientState == STATE_CHARGING ? .25F * clientCharge : 0));
			}
			else if(isPart(CELLS_PART))
				cellsSound.update(this, working || m != null && m.clientState == STATE_CHARGING);
			else if(isPart(ELEVATOR_PART))
				elevatorSound.update(this, working);
			return;
		}
		if(outlet && world.getTotalWorldTime() % (getPort() == FluorinationUnitStructure.PORT_ASH ? 8 : 1) == 0)
			push();
		if(isMaster())
		{
			process();
			int now = chargeSignal();
			if(now != signal)
			{
				signal = now;
				world.updateComparatorOutputLevel(getTriggerPos(), getBlockType());
			}
			if(world.getTotalWorldTime() % SYNC_TICKS == 0 && sent != clientKey())
			{
				sent = clientKey();
				IBlockState st = world.getBlockState(pos);
				world.notifyBlockUpdate(pos, st, st, 2);
			}
		}
	}

	/** The comparator's: the fluorine charge, 15 when full. */
	int chargeSignal()
	{
		return charge * 15 / CHARGE_FULL;
	}

	private int chargeStep()
	{
		return charge * CHARGE_STEPS / CHARGE_FULL;
	}

	/** The electrodes that are in, a bit each. */
	int electrodes()
	{
		int bits = 0;
		for(int e = 0; e < ELECTRODES; e++)
			if(isElectrode(inventory.getStackInSlot(SLOT_ELECTRODE + e)))
				bits |= 1 << e;
		return bits;
	}

	/** What the client is told of, all in one number. */
	private long clientKey()
	{
		return chargeStep() << 7 | electrodes() << 4 | (fed ? 1 : 0) << 3 | state;
	}

	void process()
	{
		int before = state;
		fed = energy.getEnergyStored() > 0;
		boolean works = false, held = false;
		int in = Integer.bitCount(electrodes());
		if(signalled() != redstoneInverted)
			state = STATE_DISABLED;
		else
		{
			boolean can = canWork();              // sets the state when it cannot
			if(cellsReady() && (can || charge < CHARGE_FULL))
			{
				works = energy.use(ENERGY);
				// a tick that makes up a small loss still counts, or short power would never finish a cycle
				state = !works ? STATE_NO_POWER : can && charge + in >= CHARGE_FULL ? STATE_RUNNING : STATE_CHARGING;
			}
			else if(cellsReady() && !(held = energy.use(HOLD_ENERGY)))
				state = STATE_NO_POWER;
		}
		if(works)
		{
			int worn = oilWear.use(OilWear.scaled(ENERGY, OIL_WEAR), oil.getFluidAmount());
			if(worn > 0)
				oil.drainInternal(worn, true);
			wearElectrodes();
			charge = Math.min(CHARGE_FULL, charge + in);
			if(state == STATE_RUNNING)
				cycle();
		}
		else if(!held)
		{
			if(state != STATE_NO_POWER)
				energy.use(IDLE_ENERGY);
			if(charge > 0)
				charge--;
		}
		if(state != before || works || charge > 0)
			markDirty();
	}

	private void wearElectrodes()
	{
		if(++worked < WEAR_STEP)
			return;
		worked = 0;
		for(int e = 0; e < ELECTRODES; e++)
		{
			ItemStack stack = inventory.getStackInSlot(SLOT_ELECTRODE + e);
			if(isElectrode(stack) && stack.attemptDamageItem(WEAR_STEP, RANDOM, null))
				inventory.setStackInSlot(SLOT_ELECTRODE + e, ItemStack.EMPTY);
		}
	}

	private static final Random RANDOM = new Random();

	/** The Hydrofluorinator's acid tank, when it stands beside; or null. */
	FluidTank acidBeside()
	{
		TileRowMachine m = beside(-1);
		return m == null ? null : ((TileHydrofluorinator)m).acid;
	}

	private BlockPos at(int[] part)
	{
		return layout().toWorld(getTriggerPos(), facing, mirrored, part[0], part[1], part[2]);
	}

	static ItemStack ash()
	{
		return new ItemStack(IAContent.itemFluorinationAsh);
	}

	/** What the cells need to make fluorine and hold it. */
	private boolean cellsReady()
	{
		return amount(acid, acidBeside()) >= ACID_PER_CYCLE && oil.getFluidAmount() > 0 && electrodes() != 0;
	}

	/** A cycle needs its salt, acid, oil and at least one electrode, and room for what it makes; it sets the state when it cannot. */
	boolean canWork()
	{
		boolean salt = !inventory.getStackInSlot(SLOT_SALT).isEmpty();
		if(!salt)
			progress = 0;             // taken out half way: the next one starts anew
		if(!salt || !cellsReady())
			state = STATE_NO_INPUT;
		else if(hexafluoride.getCapacity() - hexafluoride.getFluidAmount() < HEXAFLUORIDE_PER_CYCLE || hydrogen.getCapacity() - hydrogen.getFluidAmount() < HYDROGEN_PER_CYCLE
				|| cycles + 1 >= CYCLES_PER_ASH && !fits(SLOT_ASH, ash()))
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
		ItemStack salt = inventory.getStackInSlot(SLOT_SALT).copy();
		salt.shrink(1);
		inventory.setStackInSlot(SLOT_SALT, salt);
		take(ACID_PER_CYCLE, acid, acidBeside());
		hexafluoride.fillInternal(new FluidStack(IAContent.fluidUF6, HEXAFLUORIDE_PER_CYCLE), true);
		hydrogen.fillInternal(new FluidStack(IAContent.fluidHydrogen, HYDROGEN_PER_CYCLE), true);
		if(++cycles >= CYCLES_PER_ASH)
		{
			cycles = 0;
			add(SLOT_ASH, ash());
		}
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
		TileFluorinationUnit m = getPort() == FluorinationUnitStructure.PORT_REDSTONE ? getMaster() : null;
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

	/** Acid, hexafluoride, hydrogen, oil, energy, the fluorine charge in thousandths. */
	public int[] guiValues()
	{
		return new int[]{acid.getFluidAmount(), hexafluoride.getFluidAmount(), hydrogen.getFluidAmount(), oil.getFluidAmount(), energy.getEnergyStored(), charge * 1000 / CHARGE_FULL};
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
		return isMaster() ? flameSound : isPart(CELLS_PART) ? cellsSound : isPart(ELEVATOR_PART) ? elevatorSound : null;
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
			readTank(hexafluoride, m.getCompoundTag("hexafluoride"));
			readTank(hydrogen, m.getCompoundTag("hydrogen"));
			readTank(oil, m.getCompoundTag("oil"));
			oilWear.energy = m.getInteger("oilWear");
			energy.set(m.getInteger("energy"));
			progress = m.getInteger("progress");
			state = m.getInteger("state");
			charge = m.getInteger("charge");
			worked = m.getInteger("worked");
			cycles = m.getInteger("cycles");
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
			m.setTag("hexafluoride", hexafluoride.writeToNBT(new NBTTagCompound()));
			m.setTag("hydrogen", hydrogen.writeToNBT(new NBTTagCompound()));
			m.setTag("oil", oil.writeToNBT(new NBTTagCompound()));
			m.setInteger("oilWear", oilWear.energy);
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("progress", progress);
			m.setInteger("state", state);
			m.setInteger("charge", charge);
			m.setInteger("worked", worked);
			m.setInteger("cycles", cycles);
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
		nbt.setByte("charge", (byte)chargeStep());
		nbt.setByte("electrodes", (byte)electrodes());
		nbt.setBoolean("powered", fed);
	}

	void readClient(NBTTagCompound nbt, boolean loaded)
	{
		readPart(nbt);
		renderBox = null;
		if(!isMaster())
			return;
		clientState = nbt.getByte("state");
		clientCharge = nbt.getByte("charge") / (float)CHARGE_STEPS;
		clientElectrodes = nbt.getByte("electrodes");
		clientPowered = nbt.getBoolean("powered");
		if(loaded)
			chargeShown = chargeLast = clientCharge;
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
			renderBox = new AxisAlignedBB(at(new int[]{FluorinationUnitStructure.SHAPE.minDx, FluorinationUnitStructure.SHAPE.minDy, FluorinationUnitStructure.SHAPE.minDz}),
					at(new int[]{FluorinationUnitStructure.SHAPE.maxDx, FluorinationUnitStructure.SHAPE.maxDy, FluorinationUnitStructure.SHAPE.maxDz})).grow(1);
		return renderBox;
	}
}
