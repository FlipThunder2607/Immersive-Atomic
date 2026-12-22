package immersiveatomic.common.block;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import immersiveatomic.common.IAAssembly;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAFuel;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.PelletPressRecipe;
import immersiveatomic.common.PressLot;
import immersiveatomic.common.item.ItemGraded;
import immersiveatomic.common.item.ItemPowderDrum;
import immersiveatomic.common.item.ItemStationModule;
import immersiveatomic.common.multiblock.FuelLineStructure;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * The Pellet Press' master and parts (09/12/2026): enriched powder, loose or in drums, becomes green pellets with the fuel die, and
 * silicon becomes wafers with the wafer die ({@link PelletPressRecipe}). It works in lots of up to 64 products ({@link PressLot}), in
 * one of two modes: precise (slow, nothing lost) or fast (three times the pace, a quarter of the product lost, twice the wear). The
 * mode chosen counts from the next lot on. The two modules (press actuator, pick-and-place) double the pace and are what opens a
 * drum; without them only loose material goes in. They wear with the material worked, half as much with lubricating oil.
 * The die only changes with the machine empty. Without power, paused or stopped by redstone, the lot waits where it is. Amounts,
 * energy and times are provisional.
 */
public class TilePelletPress extends TileFuelLine implements ITickable, IHammerInteraction
{
	static final int BASE_PRECISE_ENERGY = 64, BASE_FAST_ENERGY = 256, BASE_ENERGY_CAPACITY = 64000;
	/** Energy per tick with the modules; without them, half the pace takes half. */
	public static int PRECISE_ENERGY = BASE_PRECISE_ENERGY, FAST_ENERGY = BASE_FAST_ENERGY, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;
	private static double timeModifier = 1;

	public static void configure(IAConfig.PelletPress c)
	{
		double energy = c.energyModifier, time = c.timeModifier;
		PRECISE_ENERGY = MachineSettings.energy(BASE_PRECISE_ENERGY, energy);
		FAST_ENERGY = MachineSettings.energy(BASE_FAST_ENERGY, energy);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, energy);
		TANK_CAPACITY = c.tankCapacity;
		IDLE_PER_TICK = c.idleEnergy;
		PressLot.fastLoss = c.fastModeLoss;
		timeModifier = time;
	}

	public static int TANK_CAPACITY = 16000, IDLE_PER_TICK = 1;
	/** Loose material that comes in a piece at a time is waited for this long, so a conveyor does not start a lot of one. */
	static final int GATHER_TICKS = 40;
	public static final int SLOT_IN = 0, SLOT_DIE = 1, SLOT_PRESS = 2, SLOT_PICK = 3, SLOT_PRODUCT = 4, SLOT_DRUM = 5, SLOTS = 6;
	/** The Assembly Station's modules it works with (indexes into IAAssembly.itemModules), for SLOT_PRESS and SLOT_PICK. */
	static final int[] MODULES = {2, 5};
	/** A module's use, in wear points: a full lot in the precise mode without oil. */
	static final int WEAR_USE = 2 * PressLot.BOAT;
	/** What the console reports. */
	public static final int STATE_PAUSED = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_POWER = 3, STATE_NO_INPUT = 4, STATE_NO_DIE = 5, STATE_OTHER_DIE = 6,
			STATE_NO_MODULE = 7, STATE_PRODUCT_FULL = 8, STATE_DRUM_FULL = 9;

	// ---------- master only ----------
	/** The lot inside, one piece of its material and one of its product. */
	final PressLot lot = new PressLot();
	ItemStack lotInput = ItemStack.EMPTY, lotOutput = ItemStack.EMPTY;
	/** Pieces of material a full lot of this recipe holds. */
	int lotCapacity = 1;
	/** The lot's mode; it came in a drum; the empty drum has still to go out. */
	boolean lotFast, lotDrum, drumInside;
	/** The console's keys: run, the mode of the next lot, finish what is inside and stop. */
	boolean running = true, fast, emptying, redstoneInverted;
	int gathered, wear, state = STATE_NO_INPUT;

	public final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			switch(slot)
			{
			case SLOT_IN: return PelletPressRecipe.of(material(stack), ItemStack.EMPTY) != null;
			case SLOT_DIE: return PelletPressRecipe.ofDie(stack) != null;
			case SLOT_PRESS: case SLOT_PICK: return module(slot, stack) && !ItemStationModule.worn(stack);
			default: return false;
			}
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return slot >= SLOT_DIE && slot <= SLOT_PICK ? 1 : super.getSlotLimit(slot);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
		{
			return isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
		}

		/** The die stays while there is a lot inside. */
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate)
		{
			return slot == SLOT_DIE && lot.active() ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			if(slot == SLOT_IN)
				gathered = 0;
			markDirty();
		}
	};
	final FluidTank oil = new FluidTank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack f)
		{
			return f != null && (IAContent.isFluid(f.getFluid(), IAPlantFluids.lubricatingOil) || "lubricant".equals(f.getFluid().getName()));     // Immersive Petroleum's does the same
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);

	public TilePelletPress()
	{
		super(FuelLineStructure.PELLET_PRESS.kind());
		oil.setCanDrain(false);
	}

	/** What a stack brings into the machine: a drum's powder, or itself. */
	static ItemStack material(ItemStack stack)
	{
		return isDrum(stack) ? ItemGraded.withGrade(IAFuel.itemEnrichedUraniumDioxide, ItemGraded.grade(stack), 1) : stack;
	}

	static boolean isDrum(ItemStack stack)
	{
		return !stack.isEmpty() && stack.getItem() == IAFuel.itemEnrichedPowderDrum;
	}

	static boolean module(int slot, ItemStack stack)
	{
		return !stack.isEmpty() && stack.getItem() == IAAssembly.itemModules[MODULES[slot - SLOT_PRESS]];
	}

	boolean moduleReady(int slot)
	{
		ItemStack m = inventory.getStackInSlot(slot);
		return module(slot, m) && !ItemStationModule.worn(m);
	}

	boolean modulesReady()
	{
		return moduleReady(SLOT_PRESS) && moduleReady(SLOT_PICK);
	}

	public TilePelletPress getMaster()
	{
		return (TilePelletPress)master();
	}

	// ---------- the ports ----------
	/** The blue port: material, loose or in drums. */
	final IItemHandler inputPort = new IItemHandler()
	{
		@Override
		public int getSlots()
		{
			return 1;
		}

		@Override
		public ItemStack getStackInSlot(int i)
		{
			return inventory.getStackInSlot(SLOT_IN);
		}

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			return inventory.insertItem(SLOT_IN, stack, simulate);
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
	};

	/** The orange port: the products and the empty drums. */
	final IItemHandler outputPort = new IItemHandler()
	{
		@Override
		public int getSlots()
		{
			return 2;
		}

		@Override
		public ItemStack getStackInSlot(int i)
		{
			return inventory.getStackInSlot(SLOT_PRODUCT + i);
		}

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			return stack;
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return inventory.extractItem(SLOT_PRODUCT + i, amount, simulate);
		}

		@Override
		public int getSlotLimit(int i)
		{
			return 64;
		}
	};

	/** The grey port: modules that still work in, worn ones out. */
	final IItemHandler modulePort = new IItemHandler()
	{
		@Override
		public int getSlots()
		{
			return MODULES.length;
		}

		@Override
		public ItemStack getStackInSlot(int i)
		{
			return inventory.getStackInSlot(SLOT_PRESS + i);
		}

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			return inventory.insertItem(SLOT_PRESS + i, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return ItemStationModule.worn(inventory.getStackInSlot(SLOT_PRESS + i)) ? inventory.extractItem(SLOT_PRESS + i, amount, simulate) : ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int i)
		{
			return 1;
		}
	};

	/** The item handler of a port, or null. */
	IItemHandler items(int port)
	{
		return port == FuelLineStructure.PORT_ITEM_IN ? inputPort : port == FuelLineStructure.PORT_ITEM_OUT ? outputPort : port == FuelLineStructure.PORT_MODULES ? modulePort : null;
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		if(cap == CapabilityEnergy.ENERGY)
			return port == FuelLineStructure.PORT_ENERGY && (side == null || side == EnumFacing.UP);
		boolean right = cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? items(port) != null : cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && port == FuelLineStructure.PORT_FLUID;
		return right && (side == null || side == portWorldFace());
	}

	@Override
	public boolean hasCapability(Capability<?> cap, EnumFacing side)
	{
		return portServes(cap, side) && getMaster() != null || super.hasCapability(cap, side);
	}

	@Override
	public <T> T getCapability(Capability<T> cap, EnumFacing side)
	{
		TilePelletPress m = portServes(cap, side) ? getMaster() : null;
		if(m == null)
			return super.getCapability(cap, side);
		if(cap == CapabilityEnergy.ENERGY)
			return CapabilityEnergy.ENERGY.cast(m.energy);
		if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
			return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(m.items(getPort()));
		return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.oil);
	}

	// ---------- the process ----------
	@Override
	public void update()
	{
		boolean modules = getPort() == FuelLineStructure.PORT_MODULES;
		if(TickRetire.idle(this, !world.isRemote && (isMaster() || modules)) || world.isRemote)
			return;
		if(modules && world.getTotalWorldTime() % 20 == 0)
			swapModules();
		if(isMaster())
		{
			int before = state;
			stepped = 0;
			state = process();
			if(state != STATE_RUNNING)
				energy.use(IDLE_PER_TICK);
			if(state != before)
				markDirty();
			showLot();
		}
	}

	// ---------- what the client plays (RenderPelletPress): the lot's progress, sent when its pace changes and now and then ----------
	/** Half ticks of work this tick (0: it stood still). */
	int stepped;
	private int sentPace = -1, sentNeed = -1;
	private long sentAt;
	/** On the client: the lot as last heard of, its half ticks a tick (0: stopped), when it was heard of. */
	public int shownWork, shownNeed, shownRunning;
	public boolean shownDrum;
	public long shownAt;

	void showLot()
	{
		long now = world.getTotalWorldTime();
		if(stepped != sentPace || lot.need != sentNeed || now - sentAt >= 200)
		{
			sentPace = stepped;
			sentNeed = lot.need;
			sentAt = now;
			net.minecraft.block.state.IBlockState s = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, s, s, 2);
		}
	}

	/** The lot's work as the client reckons it now. */
	public float shownWork(float partialTicks)
	{
		float w = shownWork + shownRunning * (world.getTotalWorldTime() - shownAt + partialTicks);
		return Math.min(shownNeed, w);
	}

	private void writeShown(NBTTagCompound nbt)
	{
		if(isMaster())
			nbt.setIntArray("shown", new int[]{lot.active() ? lot.work : 0, lot.active() ? lot.need : 0, stepped,
					lotDrum ? 1 : 0});
	}

	private void readShown(NBTTagCompound nbt)
	{
		int[] v = nbt.getIntArray("shown");
		if(v.length < 4)
			return;
		shownWork = v[0];
		shownNeed = v[1];
		shownRunning = v[2];
		shownDrum = v[3] != 0;
		shownAt = world == null ? 0 : world.getTotalWorldTime();
	}

	@Override
	public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket()
	{
		net.minecraft.network.play.server.SPacketUpdateTileEntity p = super.getUpdatePacket();
		writeShown(p.getNbtCompound());
		return p;
	}

	@Override
	public void onDataPacket(net.minecraft.network.NetworkManager net, net.minecraft.network.play.server.SPacketUpdateTileEntity pkt)
	{
		super.onDataPacket(net, pkt);
		readShown(pkt.getNbtCompound());
	}

	@Override
	public NBTTagCompound getUpdateTag()
	{
		NBTTagCompound nbt = super.getUpdateTag();
		writeShown(nbt);
		return nbt;
	}

	@Override
	public void handleUpdateTag(NBTTagCompound nbt)
	{
		super.handleUpdateTag(nbt);
		readShown(nbt);
	}

	int process()
	{
		if(signalled() != redstoneInverted)
			return STATE_DISABLED;
		if(!running)
			return STATE_PAUSED;
		if(lot.active() && lot.done() && !unload())
			return lot.taken < lot.total ? STATE_PRODUCT_FULL : STATE_DRUM_FULL;
		if(!lot.active())
		{
			if(emptying)
			{
				running = emptying = false;
				markDirty();
				return STATE_PAUSED;
			}
			int wait = load();
			if(wait != STATE_RUNNING)
				return wait;
		}
		boolean modules = modulesReady();
		int cost = lotFast ? FAST_ENERGY : PRECISE_ENERGY;
		if(!energy.use(modules ? cost : (cost + 1) / 2))
			return STATE_NO_POWER;
		int finished = lot.step(stepped = modules ? 2 : 1);
		if(modules && finished > 0)
			wear(finished);
		if(drumInside && lot.stage() != PressLot.MIXING)
			dropDrum();
		markDirty();
		return STATE_RUNNING;
	}

	/** Starts the next lot: a drum (with the modules), or the loose material once it fills a lot or stops coming. */
	int load()
	{
		ItemStack in = inventory.getStackInSlot(SLOT_IN), die = inventory.getStackInSlot(SLOT_DIE);
		if(die.isEmpty())
			return STATE_NO_DIE;
		if(in.isEmpty())
			return STATE_NO_INPUT;
		ItemStack material = material(in);
		PelletPressRecipe r = PelletPressRecipe.of(material, die);
		if(r == null)
			return STATE_OTHER_DIE;
		boolean drum = isDrum(in);
		if(drum && !modulesReady())
			return STATE_NO_MODULE;
		int full = PressLot.capacity(r.output.getCount()), units = drum ? Math.max(1, ItemPowderDrum.powder(in)) : Math.min(full, in.getCount());
		if(!drum && units < full && ++gathered < GATHER_TICKS)
			return STATE_NO_INPUT;
		if(energy.getEnergyStored() < (fast ? FAST_ENERGY : PRECISE_ENERGY))
			return STATE_NO_POWER;
		lotInput = ItemHandlerHelper.copyStackWithSize(material, 1);
		lotOutput = r.result(material);
		lotCapacity = full;
		lotFast = fast;
		lotDrum = drumInside = drum;
		inventory.extractItem(SLOT_IN, drum ? 1 : units, false);
		lot.start(units, r.output.getCount(), MachineSettings.time(r.ticks, timeModifier), fast);
		return STATE_RUNNING;
	}

	/** The finished lot into the product slot, as much as fits, and the empty drum; true once the machine is empty. */
	boolean unload()
	{
		ItemStack have = inventory.getStackInSlot(SLOT_PRODUCT);
		int room = have.isEmpty() ? lotOutput.getMaxStackSize() : ItemHandlerHelper.canItemStacksStack(have, lotOutput) ? have.getMaxStackSize() - have.getCount() : 0;
		int out = Math.min(room, lot.total - lot.taken);
		if(out > 0)
		{
			inventory.setStackInSlot(SLOT_PRODUCT, ItemHandlerHelper.copyStackWithSize(lotOutput, have.getCount() + out));
			lot.taken += out;
		}
		if(drumInside)
			dropDrum();
		if(lot.taken < lot.total || drumInside)
			return false;
		clearLot();
		markDirty();
		return true;
	}

	/** The empty drum goes out when there is room for it. */
	void dropDrum()
	{
		ItemStack have = inventory.getStackInSlot(SLOT_DRUM), drum = new ItemStack(IAFuel.itemPowderDrum);
		if(have.getCount() >= drum.getMaxStackSize())
			return;
		inventory.setStackInSlot(SLOT_DRUM, ItemHandlerHelper.copyStackWithSize(drum, have.getCount() + 1));
		drumInside = false;
	}

	void clearLot()
	{
		lot.clear();
		lotInput = lotOutput = ItemStack.EMPTY;
		lotCapacity = 1;
		lotDrum = drumInside = lotFast = false;
	}

	/** So many pieces of material worked with the modules: their share of a full lot's wear and oil. */
	void wear(int finished)
	{
		int dose = (IAConfig.machines.pelletPress.oilPerLot * finished + lotCapacity - 1) / lotCapacity;
		boolean oiled = oil.getFluidAmount() >= dose;
		if(oiled)
			oil.drainInternal(dose, true);
		wear += PressLot.BOAT * finished / lotCapacity * (lotFast ? 2 : 1) * (oiled ? 1 : 2);
		for(; wear >= WEAR_USE; wear -= WEAR_USE)
			for(int slot = SLOT_PRESS; slot <= SLOT_PICK; slot++)
				if(moduleReady(slot))
				{
					ItemStack m = inventory.getStackInSlot(slot).copy();
					ItemStationModule.use(m);
					inventory.setStackInSlot(slot, m);
				}
	}

	/** The grey port and the chest in front of it: a worn module goes back, one that still works comes in. */
	void swapModules()
	{
		TilePelletPress m = getMaster();
		EnumFacing face = portWorldFace();
		TileEntity te = m == null || face == null ? null : loadedTile(world, pos.offset(face));
		IItemHandler chest = te == null ? null : te.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
		if(chest == null)
			return;
		for(int slot = SLOT_PRESS; slot <= SLOT_PICK; slot++)
		{
			ItemStack have = m.inventory.getStackInSlot(slot);
			if(!have.isEmpty() && ItemStationModule.worn(have))
				m.inventory.setStackInSlot(slot, have = ItemHandlerHelper.insertItem(chest, have.copy(), false));
			for(int i = 0; have.isEmpty() && i < chest.getSlots(); i++)
				if(module(slot, chest.getStackInSlot(i)) && !ItemStationModule.worn(chest.getStackInSlot(i)))
				{
					have = chest.extractItem(i, 1, false);
					m.inventory.setStackInSlot(slot, have);
				}
		}
	}

	// ---------- the console ----------
	public void toggleRunning()
	{
		running = !running;
		emptying = false;
		markDirty();
	}

	/** Precise or fast, from the next lot on. */
	public void swapMode()
	{
		fast = !fast;
		markDirty();
	}

	/** Finishes the lot inside, takes no other and stops, so the die can change; pressed again, it goes on as before. */
	public void empty()
	{
		emptying = !emptying && lot.active();
		running |= emptying;
		markDirty();
	}

	/** 0 dark (no power), 1 at work, 2 waiting for material, 3 stopped. */
	int signal()
	{
		return state == STATE_RUNNING ? 1 : energy.getEnergyStored() <= 0 ? 0 : state == STATE_NO_INPUT ? 2 : 3;
	}

	/** In ContainerPelletPress' order. */
	public int[] guiValues()
	{
		ItemStack in = inventory.getStackInSlot(SLOT_IN), graded = lot.active() ? lotInput : in;
		return new int[]{energy.getEnergyStored() & 0x7fff, energy.getEnergyStored() >> 15, state, running ? 1 : 0, fast ? 1 : 0, lot.active() ? lotFast ? 2 : 1 : 0, lot.active() ? lot.stage() : 0,
				lot.stageProgress(), lot.units, lot.unused(), lot.pressed() - lot.taken, lot.total, (lot.active() ? lotDrum : isDrum(in)) ? 1 : 0,
				graded.getItem() instanceof ItemGraded ? ItemGraded.grade(graded) + 1 : 0, oil.getFluidAmount(), emptying ? 1 : 0, signal()};
	}

	/** Hammer on the redstone port: invert the redstone control. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		TilePelletPress m = getPort() == FuelLineStructure.PORT_REDSTONE ? getMaster() : null;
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

	/** The items drop when it comes apart, with the lot: the products pressed, the material not used yet and the drum; oil and energy are lost. */
	public void dropContents()
	{
		if(lot.active())
		{
			drop(lotOutput, lot.pressed() - lot.taken);
			drop(lotInput, lot.unused());
			drop(new ItemStack(IAFuel.itemPowderDrum), drumInside ? 1 : 0);
			clearLot();
		}
		for(int i = 0; i < SLOTS; i++)
		{
			Block.spawnAsEntity(world, pos, inventory.getStackInSlot(i).copy());
			inventory.setStackInSlot(i, ItemStack.EMPTY);
		}
	}

	private void drop(ItemStack one, int count)
	{
		if(count > 0 && !one.isEmpty())
			Block.spawnAsEntity(world, pos, ItemHandlerHelper.copyStackWithSize(one, count));
	}

	// ---------- saving ----------
	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		if(!nbt.hasKey("machine"))
			return;
		NBTTagCompound m = nbt.getCompoundTag("machine");
		inventory.deserializeNBT(m.getCompoundTag("inventory"));
		readTank(oil, m.getCompoundTag("oil"));
		energy.set(m.getInteger("energy"));
		running = m.getBoolean("running");
		fast = m.getBoolean("fast");
		emptying = m.getBoolean("emptying");
		redstoneInverted = m.getBoolean("redstoneInverted");
		wear = m.getInteger("wear");
		state = m.getInteger("state");
		clearLot();
		int[] v = m.getIntArray("lot");
		ItemStack in = new ItemStack(m.getCompoundTag("lotInput")), out = new ItemStack(m.getCompoundTag("lotOutput"));
		if(v.length < 9 || in.isEmpty() || out.isEmpty())          // no lot, or one of an item that is gone
			return;
		lotInput = in;
		lotOutput = out;
		lot.units = v[0];
		lot.total = v[1];
		lot.work = v[2];
		lot.need = v[3];
		lot.taken = v[4];
		lotCapacity = Math.max(1, v[5]);
		lotFast = v[6] != 0;
		lotDrum = v[7] != 0;
		drumInside = v[8] != 0;
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		if(!isMaster())
			return nbt;
		NBTTagCompound m = new NBTTagCompound();
		m.setTag("inventory", inventory.serializeNBT());
		m.setTag("oil", oil.writeToNBT(new NBTTagCompound()));
		m.setInteger("energy", energy.getEnergyStored());
		m.setBoolean("running", running);
		m.setBoolean("fast", fast);
		m.setBoolean("emptying", emptying);
		m.setBoolean("redstoneInverted", redstoneInverted);
		m.setInteger("wear", wear);
		m.setInteger("state", state);
		if(lot.active())
		{
			m.setIntArray("lot", new int[]{lot.units, lot.total, lot.work, lot.need, lot.taken, lotCapacity, lotFast ? 1 : 0, lotDrum ? 1 : 0, drumInside ? 1 : 0});
			m.setTag("lotInput", lotInput.writeToNBT(new NBTTagCompound()));
			m.setTag("lotOutput", lotOutput.writeToNBT(new NBTTagCompound()));
		}
		nbt.setTag("machine", m);
		return nbt;
	}
}
