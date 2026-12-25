package immersiveatomic.common.block;

import immersiveatomic.common.IASounds;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.DrumCycle;
import immersiveatomic.common.IAAssembly;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAFuel;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.item.ItemGraded;
import immersiveatomic.common.item.ItemPowderDrum;
import immersiveatomic.common.item.ItemStationModule;
import immersiveatomic.common.multiblock.FuelLineStructure;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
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
 * The Reconversion Unit's master and parts (06/12/2026): enriched uranium hexafluoride + steam + hydrogen -> enriched uranium
 * dioxide powder + hydrofluoric acid, the grade kept. Two halves work side by side with the powder silo between them:
 * <ul>
 * <li>the reactors: one batch (CYCLE_TICKS) puts 4 powder into the silo (64, one grade at a time: it empties before another grade
 * starts);</li>
 * <li>the way out, chosen on the console: loose powder straight to the product slot, or the cabin, where the robotic arm and the
 * feeder (two of the Assembly Station's modules) open, fill, label and close a drum of 16 ({@link DrumCycle}).</li>
 * </ul>
 * The eject key, choosing loose powder or another grade in the silo let the drum go early, closed with what it has; it can go back
 * in. When the product does not fit, the closed drum waits inside. Each closed drum wears both modules once, half as much with
 * lubricating oil. Amounts, energy and times are provisional.
 */
public class TileReconversionUnit extends TileFuelLine implements ITickable, IHammerInteraction, ISoundTile
{
	static final int BASE_ENERGY_PER_TICK = 64, BASE_CYCLE_TICKS = 200, BASE_DRUM_CYCLE_TICKS = 180, BASE_ENERGY_CAPACITY = 32000;
	/** One batch of the reactors (CYCLE_TICKS); a quarter of a drum in the cabin (DRUM_CYCLE_TICKS), a little faster, so the silo does not fill up. */
	public static int ENERGY_PER_TICK = BASE_ENERGY_PER_TICK, CYCLE_TICKS = BASE_CYCLE_TICKS, DRUM_CYCLE_TICKS = BASE_DRUM_CYCLE_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;
	public static int IDLE_PER_TICK = 1;
	/** The cabin's share while it moves. */
	public static int CABIN_ENERGY_PER_TICK = BASE_ENERGY_PER_TICK;

	public static void configure(IAConfig.ReconversionUnit c)
	{
		double energy = c.energyModifier, time = c.timeModifier;
		ENERGY_PER_TICK = MachineSettings.energy(BASE_ENERGY_PER_TICK, energy);
		CABIN_ENERGY_PER_TICK = ENERGY_PER_TICK;
		CYCLE_TICKS = Math.max(22, MachineSettings.time(BASE_CYCLE_TICKS, time));
		DRUM_CYCLE_TICKS = Math.max(20, MachineSettings.time(BASE_DRUM_CYCLE_TICKS, time));
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, energy);
		TANK_CAPACITY = c.tankCapacity;
		PUSH_PER_TICK = c.outputRate;
		IDLE_PER_TICK = c.idleEnergy;
	}

	public static final int UF6_PER_CYCLE = 1000, STEAM_PER_CYCLE = 500, H2_PER_CYCLE = 500, HF_PER_CYCLE = 600, POWDER_PER_CYCLE = DrumCycle.FILL, DRUM_POWDER = DrumCycle.FULL;
	public static int TANK_CAPACITY = 16000, PUSH_PER_TICK = 100;
	public static final int SILO_CAPACITY = 64;
	public static final int RECIPE_LOOSE = 0, RECIPE_DRUM = 1;
	public static final int SLOT_DRUM = 0, SLOT_PRODUCT = 1, SLOT_ARM = 2, SLOT_FEEDER = 3, SLOTS = 4;
	/** The Assembly Station's modules the cabin works with (indexes into IAAssembly.itemModules), for SLOT_ARM and SLOT_FEEDER. */
	static final int[] MODULES = {0, 4};
	/** What the console reports. */
	public static final int STATE_PAUSED = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_POWER = 3, STATE_NO_UF6 = 4, STATE_NO_STEAM = 5,
			STATE_NO_H2 = 6, STATE_NO_DRUM = 7, STATE_HF_FULL = 8, STATE_PRODUCT_FULL = 9,
			STATE_SILO_FULL = 10, STATE_NO_MODULE = 11, STATE_GRADE = 12, STATE_DRUM_GRADE = 13, STATE_FILLING = 14, STATE_SEALING = 15;

	// ---------- master only ----------
	public final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return slot == SLOT_DRUM ? stack.getItem() == IAFuel.itemPowderDrum || partial(stack) : slot >= SLOT_ARM && module(slot, stack) && !ItemStationModule.worn(stack);
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return slot >= SLOT_ARM ? 1 : super.getSlotLimit(slot);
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
	final FluidTank uf6 = new FluidTank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack f)
		{
			return gradeOf(f) >= 0;
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final FluidTank steam = tank(() -> IAContent.fluidSteam), h2 = tank(() -> IAContent.fluidHydrogen), hf = tank(() -> IAContent.fluidHydrofluoricAcid),
			oil = tank(() -> IAPlantFluids.lubricatingOil, "lubricant");     // Immersive Petroleum's lubricant does the same
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	/** The way out chosen on the console. */
	int selected = RECIPE_LOOSE;
	/** The run keys: the reactors, the cabin (the way out, loose powder too). */
	boolean running = true, cabinRunning = true, redstoneInverted;
	/** Ticks into the reactors' batch; 0 = none. The batch keeps its own grade. */
	int progress, batchGrade;
	/** The powder between the reactors and the way out, and its grade. */
	int silo, siloGrade;
	/** The cabin's drum and its grade; on the client, what the renderer draws. */
	public final DrumCycle cabin = new DrumCycle();
	public int drumGrade;
	/** The eject key was pressed; the last closed drum with oil spared the modules (every other one does); the cabin moves. */
	boolean ejecting, spared, moving;
	int looseTimer;
	int state = STATE_NO_UF6;

	public TileReconversionUnit()
	{
		super(FuelLineStructure.RECONVERSION.kind());
		uf6.setCanDrain(false);
		steam.setCanDrain(false);
		h2.setCanDrain(false);
		oil.setCanDrain(false);
		hf.setCanFill(false);
	}

	/** A tank for one fluid, compared by name (it may be another mod's), and for the other names given. */
	FluidTank tank(Supplier<Fluid> accepted, String... others)
	{
		return new FluidTank(TANK_CAPACITY)
		{
			@Override
			public boolean canFillFluidType(FluidStack f)
			{
				return f != null && (IAContent.isFluid(f.getFluid(), accepted.get()) || java.util.Arrays.asList(others).contains(f.getFluid().getName()));
			}

			@Override
			protected void onContentsChanged()
			{
				markDirty();
			}
		};
	}

	/** The enriched hexafluorides, in IAFuel.GRADES order. */
	public static Fluid hexafluoride(int grade)
	{
		return grade == 0 ? IAContent.fluidUF6Low : grade == 1 ? IAContent.fluidUF6Medium : grade == 2 ? IAContent.fluidUF6High : IAContent.fluidUF6VeryHigh;
	}

	/** The grade of an enriched hexafluoride, or -1 (natural and depleted ones are not taken). */
	static int gradeOf(FluidStack f)
	{
		if(f != null)
			for(int g = 0; g < IAFuel.GRADES.length; g++)
				if(IAContent.isFluid(f.getFluid(), hexafluoride(g)))
					return g;
		return -1;
	}

	/** A drum let go early, that can go back in. */
	static boolean partial(ItemStack stack)
	{
		return stack.getItem() == IAFuel.itemEnrichedPowderDrum && ItemPowderDrum.powder(stack) < DRUM_POWDER;
	}

	/** The module a slot takes, new. */
	public static ItemStack newModule(int slot)
	{
		return new ItemStack(IAAssembly.itemModules[MODULES[slot - SLOT_ARM]]);
	}

	static boolean module(int slot, ItemStack stack)
	{
		return !stack.isEmpty() && stack.getItem() == IAAssembly.itemModules[MODULES[slot - SLOT_ARM]];
	}

	public boolean moduleReady(int slot)
	{
		ItemStack m = inventory.getStackInSlot(slot);
		return module(slot, m) && !ItemStationModule.worn(m);
	}

	boolean modulesReady()
	{
		return moduleReady(SLOT_ARM) && moduleReady(SLOT_FEEDER);
	}

	public TileReconversionUnit getMaster()
	{
		return (TileReconversionUnit)master();
	}

	// ---------- the ports ----------
	/** Empty drums in, or the product out: one slot, one way. */
	class Port implements IItemHandler
	{
		final int slot;

		Port(int slot)
		{
			this.slot = slot;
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
			return inventory.insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return slot == SLOT_PRODUCT ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int i)
		{
			return 64;
		}
	}

	final Port drumPort = new Port(SLOT_DRUM), productPort = new Port(SLOT_PRODUCT);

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
			return inventory.getStackInSlot(SLOT_ARM + i);
		}

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			return inventory.insertItem(SLOT_ARM + i, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return ItemStationModule.worn(inventory.getStackInSlot(SLOT_ARM + i)) ? inventory.extractItem(SLOT_ARM + i, amount, simulate) : ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int i)
		{
			return 1;
		}
	};

	/** Hexafluoride on the left, acid on the right, and steam, hydrogen and oil at the back. */
	FluidTank portTank(TileReconversionUnit m)
	{
		return getPort() == FuelLineStructure.PORT_FLUID_OUT ? m.hf : dz == 0 ? m.uf6 : dz == 2 ? m.steam : dz == 5 ? m.oil : m.h2;
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		if(cap == CapabilityEnergy.ENERGY)
			return port == FuelLineStructure.PORT_ENERGY && (side == null || side == EnumFacing.UP);
		boolean right = cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? port == FuelLineStructure.PORT_ITEM_IN || port == FuelLineStructure.PORT_ITEM_OUT || port == FuelLineStructure.PORT_MODULES
				: cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && (port == FuelLineStructure.PORT_FLUID || port == FuelLineStructure.PORT_FLUID_OUT);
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
		TileReconversionUnit m = portServes(cap, side) ? getMaster() : null;
		if(m == null)
			return super.getCapability(cap, side);
		if(cap == CapabilityEnergy.ENERGY)
			return CapabilityEnergy.ENERGY.cast(m.energy);
		if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
			return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(getPort() == FuelLineStructure.PORT_ITEM_IN ? m.drumPort
					: getPort() == FuelLineStructure.PORT_MODULES ? m.modulePort : m.productPort);
		return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(portTank(m));
	}

	// ---------- the process ----------
	@Override
	public void update()
	{
		boolean out = getPort() == FuelLineStructure.PORT_FLUID_OUT, modules = getPort() == FuelLineStructure.PORT_MODULES;
		int sound = world.isRemote ? soundPart() : -1;
		if(TickRetire.idle(this, isMaster() || sound >= 0 || !world.isRemote && (out || modules)))
			return;
		if(world.isRemote)
		{
			if(isMaster())
				clientTick();
			else if(sound >= 0)
				loopSound(sound);
			return;
		}
		if(out)
			push();
		if(modules && world.getTotalWorldTime() % 20 == 0)
			swapModules();
		if(isMaster())
		{
			int before = state;
			moving = false;
			state = process();
			if(!working())
				energy.use(IDLE_PER_TICK);                   // its control systems, while it waits: lamps, screen and cabin go dark when it runs out
			if(state != before)
				markDirty();
			syncShown();
		}
	}

	/** The two halves, each with its own run key; the silo is between them. Returns what the reactors do. */
	int process()
	{
		if(signalled() != redstoneInverted)
			return reactorState = cabinState = STATE_DISABLED;
		cabinState = cabinRunning ? wayOut() : STATE_PAUSED;
		return reactorState = running ? reactors() : STATE_PAUSED;
	}

	int reactors()
	{
		if(progress == 0)
		{
			int wait = missing();
			if(wait != STATE_RUNNING)
				return wait;
		}
		if(!energy.use(ENERGY_PER_TICK))
			return STATE_NO_POWER;
		if(progress == 0)
		{
			batchGrade = gradeOf(uf6.getFluid());
			uf6.drainInternal(UF6_PER_CYCLE, true);
			steam.drainInternal(STEAM_PER_CYCLE, true);
			h2.drainInternal(H2_PER_CYCLE, true);
		}
		if(++progress >= CYCLE_TICKS)
		{
			progress = 0;
			hf.fillInternal(new FluidStack(IAContent.fluidHydrofluoricAcid, HF_PER_CYCLE), true);
			silo += POWDER_PER_CYCLE;
			siloGrade = batchGrade;
		}
		markDirty();
		return STATE_RUNNING;
	}

	/** What a batch still waits for, or STATE_RUNNING. */
	int missing()
	{
		if(uf6.getFluidAmount() < UF6_PER_CYCLE)
			return STATE_NO_UF6;
		if(silo > 0 && siloGrade != gradeOf(uf6.getFluid()))
			return STATE_GRADE;
		if(silo + POWDER_PER_CYCLE > SILO_CAPACITY)
			return STATE_SILO_FULL;
		if(steam.getFluidAmount() < STEAM_PER_CYCLE)
			return STATE_NO_STEAM;
		if(h2.getFluidAmount() < H2_PER_CYCLE)
			return STATE_NO_H2;
		return hf.getCapacity() - hf.getFluidAmount() < HF_PER_CYCLE ? STATE_HF_FULL : STATE_RUNNING;
	}

	/** Loose powder or the cabin; a drum already inside goes on (and is let go, if it holds any) when loose powder is chosen. */
	int wayOut()
	{
		int drum = cabin.inside ? fillDrum() : selected == RECIPE_DRUM ? nextDrum() : STATE_RUNNING;
		if(selected == RECIPE_DRUM)
			return drum;
		int loose = loose();
		return loose == STATE_RUNNING && cabin.fill > 0 ? drum : loose;
	}

	/** One batch's worth a second, when it fits; what the drum being filled is still owed stays. */
	int loose()
	{
		if(silo - cabin.owed() < POWDER_PER_CYCLE)
			return STATE_RUNNING;
		ItemStack powder = ItemGraded.withGrade(IAFuel.itemEnrichedUraniumDioxide, siloGrade, POWDER_PER_CYCLE);
		if(!fits(powder))
			return STATE_PRODUCT_FULL;
		if(++looseTimer >= 20)
		{
			looseTimer = 0;
			output(powder);
			silo -= POWDER_PER_CYCLE;
			markDirty();
		}
		return STATE_RUNNING;
	}

	/** Takes the next drum (empty, or one let go early) into the cabin once there is powder for it. */
	int nextDrum()
	{
		if(!modulesReady())
			return STATE_NO_MODULE;
		if(silo < POWDER_PER_CYCLE)
			return STATE_RUNNING;
		ItemStack drum = inventory.getStackInSlot(SLOT_DRUM);
		if(drum.isEmpty())
			return STATE_NO_DRUM;
		if(partial(drum) && ItemGraded.grade(drum) != siloGrade)
			return STATE_DRUM_GRADE;
		cabin.start(partial(drum) ? ItemPowderDrum.powder(drum) : 0);
		drumGrade = siloGrade;
		inventory.extractItem(SLOT_DRUM, 1, false);
		ejecting = false;
		markDirty();
		return fillDrum();
	}

	public static int cabinTicks()
	{
		return DRUM_CYCLE_TICKS * (DRUM_POWDER / POWDER_PER_CYCLE);
	}

	int fillDrum()
	{
		if(cabin.tick >= DrumCycle.at(DrumCycle.GONE, cabinTicks()))
			return finishDrum();
		if(!modulesReady())
			return STATE_NO_MODULE;
		if(energy.getEnergyStored() < CABIN_ENERGY_PER_TICK)
			return STATE_NO_POWER;
		if(cabin.fill == 0)
			drumGrade = silo > 0 ? siloGrade : drumGrade;
		int before = cabin.fill;
		boolean other = silo > 0 && siloGrade != drumGrade;
		if(cabin.step(cabinTicks(), selected == RECIPE_DRUM && silo >= POWDER_PER_CYCLE && !other, ejecting || other || selected == RECIPE_LOOSE) != DrumCycle.MOVE)
			return STATE_RUNNING;                  // waits open
		silo -= cabin.fill - before;
		energy.use(CABIN_ENERGY_PER_TICK);
		moving = true;
		markDirty();
		return DrumCycle.second(cabin.tick, cabinTicks()) >= DrumCycle.CLOSING ? STATE_SEALING : STATE_FILLING;
	}

	/** The closed drum goes out, or waits inside until it fits; the modules wear. */
	int finishDrum()
	{
		ItemStack drum = ItemPowderDrum.of(drumGrade, cabin.fill);
		if(!fits(drum))
			return STATE_PRODUCT_FULL;
		output(drum);
		cabin.inside = ejecting = false;
		cabin.tick = cabin.fill = 0;
		int dose = IAConfig.machines.reconversionUnit.oilPerDrum;
		boolean oiled = oil.getFluidAmount() >= dose;
		if(oiled)
			oil.drainInternal(dose, true);
		spared = oiled && !spared;
		for(int slot = SLOT_ARM; !spared && slot <= SLOT_FEEDER; slot++)
			if(moduleReady(slot))
			{
				ItemStack m = inventory.getStackInSlot(slot).copy();
				ItemStationModule.use(m);
				inventory.setStackInSlot(slot, m);
			}
		markDirty();
		return STATE_SEALING;
	}

	/** The grey port and the chest in front of it: a worn module goes back, one that still works comes in. */
	void swapModules()
	{
		TileReconversionUnit m = getMaster();
		EnumFacing face = portWorldFace();
		TileEntity te = m == null || face == null ? null : loadedTile(world, pos.offset(face));
		IItemHandler chest = te == null ? null : te.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
		if(chest == null)
			return;
		for(int slot = SLOT_ARM; slot <= SLOT_FEEDER; slot++)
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

	// ---------- what the renderer shows ----------
	/** Client: the modules in place (bit 0 the arm, bit 1 the feeder), the silo's powder (smooth), the cabin moving. */
	public int shownModules;
	public float shownSilo, lastSilo, lastTick;
	public boolean shownMoving;
	int lastShown = -1;
	private int reactorState = STATE_PAUSED;
	private int lastShownPanel = -1;
	public int shownReactorSignal, shownReactorSteps, shownSiloGrade, shownBatchGrade, shownCabinSignal;
	public boolean shownPower;
	/** Client: what the reactors' windows show, 0..1, smooth: the first one's hexafluoride going down, the second one's powder going up. */
	public float shownUf6, lastUf6, shownPowder, lastPowder;
	/** Client: how hot the reactors' coils are, 0..1. */
	public float heat;
	private int cabinState = STATE_PAUSED;

	/** The reactors' lamps, on the machine and on the console: 1 at work, 2 waiting, 3 stopped. */
	private int reactorSignal()
	{
		switch(reactorState)
		{
		case STATE_RUNNING: return 1;
		case STATE_PAUSED: case STATE_DISABLED: case STATE_NO_POWER: case STATE_HF_FULL: return 3;
		default: return 2;
		}
	}

	/** Without power every lamp is dark. */
	private boolean powered()
	{
		return working() || energy.getEnergyStored() > 0;
	}

	private int panel()
	{
		int steps = Math.min(6, (int)((6L * progress + CYCLE_TICKS - 1) / CYCLE_TICKS));
		return reactorSignal() | steps << 2 | (siloGrade & 3) << 5 | (batchGrade & 3) << 7 | cabinSignal() << 9 | (powered() ? 1 << 11 : 0);
	}

	private boolean working()
	{
		return reactorState == STATE_RUNNING || moving;
	}

	/** The same for the cabin; loose powder going out is work too. */
	private int cabinSignal()
	{
		if(moving || cabinState == STATE_RUNNING && selected == RECIPE_LOOSE && silo - cabin.owed() >= POWDER_PER_CYCLE)
			return 1;
		return cabinState == STATE_PAUSED || cabinState == STATE_DISABLED || cabinState == STATE_NO_POWER || cabinState == STATE_NO_MODULE || cabinState == STATE_PRODUCT_FULL || cabinState == STATE_DRUM_GRADE ? 3 : 2;
	}

	/** Tells the clients when something they cannot work out changes; between two messages they run the cabin's clock themselves. */
	void syncShown()
	{
		int mask = (inventory.getStackInSlot(SLOT_ARM).isEmpty() ? 0 : 1) | (inventory.getStackInSlot(SLOT_FEEDER).isEmpty() ? 0 : 2);
		int now = mask | (cabin.inside ? 4 : 0) | (cabin.early ? 8 : 0) | (moving ? 16 : 0) | cabin.fill / POWDER_PER_CYCLE << 5 | drumGrade << 8
				| (silo + POWDER_PER_CYCLE - 1) / POWDER_PER_CYCLE << 10 | (cabin.skips & 255) << 16;
		int panel = panel();
		if(now == lastShown && (panel == lastShownPanel || world.getTotalWorldTime() % 5 != 0))          // the lamps at most four times a second
			return;
		lastShown = now;
		lastShownPanel = panel;
		IBlockState st = world.getBlockState(pos);
		world.notifyBlockUpdate(pos, st, st, 2);
	}

	NBTTagCompound writeShown(NBTTagCompound nbt)
	{
		if(isMaster())
			nbt.setIntArray("shown", new int[]{(inventory.getStackInSlot(SLOT_ARM).isEmpty() ? 0 : 1) | (inventory.getStackInSlot(SLOT_FEEDER).isEmpty() ? 0 : 2), cabin.inside ? 1 : 0, cabin.early ? 1 : 0, moving ? 1 : 0,
					cabin.tick, cabin.fill, drumGrade, silo, panel()});
		return nbt;
	}

	void readShown(NBTTagCompound nbt)
	{
		int[] v = nbt.getIntArray("shown");
		if(v.length < 8)
			return;
		boolean jump = cabin.inside != (v[1] != 0) || cabin.early != (v[2] != 0) || Math.abs(cabin.tick - v[4]) > 5 || v[3] == 0;
		shownModules = v[0];
		cabin.inside = v[1] != 0;
		cabin.early = v[2] != 0;
		shownMoving = v[3] != 0;
		if(jump)
		{
			cabin.tick = v[4];
			lastTick = v[4];
		}
		cabin.fill = v[5];
		drumGrade = Math.max(0, Math.min(IAFuel.GRADES.length - 1, v[6]));
		silo = v[7];
		int panel = v.length > 8 ? v[8] : 0;
		shownReactorSignal = panel & 3;
		shownReactorSteps = Math.min(6, panel >>> 2 & 7);
		shownSiloGrade = panel >>> 5 & 3;
		shownBatchGrade = panel >>> 7 & 3;
		shownCabinSignal = panel >>> 9 & 3;
		shownPower = (panel >>> 11 & 1) != 0;
	}

	void clientTick()
	{
		lastTick = cabin.tick;
		if(shownMoving && cabin.inside && cabin.tick < DrumCycle.at(DrumCycle.GONE, cabinTicks()))
		{
			cabinSounds();
			cabin.tick++;
		}
		heat = MathHelper.clamp(heat + (shownPower && shownReactorSignal == 1 ? 0.01F : -0.01F), 0, 1);
		lastUf6 = shownUf6;
		lastPowder = shownPowder;
		shownUf6 += MathHelper.clamp((shownReactorSteps == 0 ? 0 : (7 - shownReactorSteps) / 6F) - shownUf6, -0.02F, 0.02F);
		shownPowder += MathHelper.clamp(shownReactorSteps / 6F - shownPowder, -0.02F, 0.02F);
		lastSilo = shownSilo;
		shownSilo += Math.max(-0.2F, Math.min(0.2F, silo - shownSilo));
	}

	// ---------- the sounds ----------
	/** Where each loop plays, in IASounds.RECONVERSION_LOOPS' order: the two reactors, the pump, the cabin. */
	static final int[][] SOUND_PARTS = {{-2, 2, 2}, {-2, 2, 4}, {0, 1, 6}, {-2, 1, 7}};
	static final int CABIN_SOUND = 3;
	/** The cabin's short sounds: the cycle's second (ReconversionPose's movements) and the index in IASounds.RECONVERSION_SHOTS. */
	static final float[][] CUES = {{0, 0}, {.7F, 1}, {2.4F, 2}, {2.75F, 3}, {3.9F, 4}, {5.4F, 0}, {5.5F, 7}, {10.3F, 4}, {13.4F, 5}, {14.2F, 4}, {15, 7}, {20.2F, 4}, {21.3F, 6}, {24.1F, 4},
			{25, 7}, {30.2F, 8}, {31.1F, 0}, {31.8F, 1}, {32.8F, 4}, {35.1F, 3}, {36.2F, 2}, {37.4F, 1}, {38.6F, 0}};
	private LoopSound loop;

	/** The loop this part plays, or -1. */
	private int soundPart()
	{
		for(int i = 0; i < SOUND_PARTS.length; i++)
			if(isPart(SOUND_PARTS[i]))
				return i;
		return -1;
	}

	private void loopSound(int part)
	{
		if(loop == null)
			loop = new LoopSound(() -> IASounds.soundReconversion[part][0], () -> IASounds.soundReconversion[part][1], () -> IASounds.soundReconversion[part][2], 24);
		TileReconversionUnit m = getMaster();
		loop.update(this, m != null && m.shownPower && (part == CABIN_SOUND ? m.shownMoving : m.shownReactorSignal == 1));
	}

	/** Client, as the cabin's clock moves on from this tick. The pouring comes in a moment late: the clock may run past a filling that has to wait. */
	private void cabinSounds()
	{
		for(float[] cue : CUES)
			if(cabin.tick == DrumCycle.at(cue[0], cabinTicks()) + (cue[1] >= 7 ? 6 : 0))
			{
				int[] at = SOUND_PARTS[CABIN_SOUND];
				BlockPos p = layout().toWorld(getTriggerPos(), facing, mirrored, at[0], at[1], at[2]);
				world.playSound(p.getX() + .5, p.getY() + .5, p.getZ() + .5, IASounds.soundReconversionCabin[(int)cue[1]], SoundCategory.BLOCKS, 1, 1, false);
			}
	}

	/** IE's looping tile sound asks this every 2 s and ends the loop when it is false. */
	@Override
	public boolean shoudlPlaySound(String sound)
	{
		return loop != null && loop.shouldPlay(this, sound);
	}

	@Override
	public void invalidate()
	{
		super.invalidate();
		if(loop != null)
			loop.stop(this);
	}

	@Override
	public void onChunkUnload()
	{
		super.onChunkUnload();
		if(loop != null)
			loop.stop(this);
	}

	@Override
	public NBTTagCompound getUpdateTag()
	{
		return writeShown(super.getUpdateTag());
	}

	@Override
	public void handleUpdateTag(NBTTagCompound nbt)
	{
		super.handleUpdateTag(nbt);
		readShown(nbt);
		shownSilo = lastSilo = silo;
	}

	@Override
	public SPacketUpdateTileEntity getUpdatePacket()
	{
		SPacketUpdateTileEntity packet = super.getUpdatePacket();
		return new SPacketUpdateTileEntity(pos, 0, writeShown(packet.getNbtCompound()));
	}

	@Override
	public void onDataPacket(net.minecraft.network.NetworkManager net, SPacketUpdateTileEntity packet)
	{
		super.onDataPacket(net, packet);
		readShown(packet.getNbtCompound());
	}

	boolean fits(ItemStack stack)
	{
		ItemStack have = inventory.getStackInSlot(SLOT_PRODUCT);
		return have.isEmpty() || ItemHandlerHelper.canItemStacksStack(have, stack) && have.getCount() + stack.getCount() <= have.getMaxStackSize();
	}

	/** Into the product slot; only after {@link #fits}. */
	void output(ItemStack stack)
	{
		inventory.setStackInSlot(SLOT_PRODUCT, ItemHandlerHelper.copyStackWithSize(stack, inventory.getStackInSlot(SLOT_PRODUCT).getCount() + stack.getCount()));
	}

	/** The hydrofluoric acid port pushes into what stands in front of it. */
	void push()
	{
		TileReconversionUnit m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null || m.hf.getFluidAmount() <= 0)
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		IFluidHandler target = out == null ? null : out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		int taken = target.fill(m.hf.drainInternal(PUSH_PER_TICK, false), true);
		if(taken > 0)
			m.hf.drainInternal(taken, true);
	}

	// ---------- the console ----------
	/** Loose powder or drums. */
	public void swap()
	{
		selected = selected == RECIPE_LOOSE ? RECIPE_DRUM : RECIPE_LOOSE;
		markDirty();
	}

	/** The eject key: the drum inside is closed with what it has at the next filling. */
	public void eject()
	{
		ejecting = cabin.inside && cabin.fill > 0;
		markDirty();
	}

	public void toggleRunning()
	{
		running = !running;
		markDirty();
	}

	public void toggleCabin()
	{
		cabinRunning = !cabinRunning;
		markDirty();
	}

	/** Hexafluoride, its grade + 1, steam, hydrogen, acid, energy (low 15 bits, the rest), progress (thousandths), the reactors' state, the way out, the cabin running,
	 * the reactors running, powder in the drum, the grade being worked + 1, silo, oil, whether a drum can be let go, the cabin's state,
	 * the reactors' lamp and the cabin's (0 dark). */
	public int[] guiValues()
	{
		int tankGrade = gradeOf(uf6.getFluid());
		int grade = progress > 0 ? batchGrade : tankGrade >= 0 ? tankGrade : silo > 0 ? siloGrade : cabin.inside && cabin.fill > 0 ? drumGrade : -1;
		return new int[]{uf6.getFluidAmount(), tankGrade + 1, steam.getFluidAmount(), h2.getFluidAmount(), hf.getFluidAmount(),
				energy.getEnergyStored() & 0x7fff, energy.getEnergyStored() >> 15, (int)(1000L * progress / CYCLE_TICKS), reactorState, selected, cabinRunning ? 1 : 0, running ? 1 : 0,
				cabin.inside ? cabin.fill : 0, grade + 1, silo, oil.getFluidAmount(), cabin.inside && cabin.fill > 0 && !ejecting && !cabin.early ? 1 : 0, cabinState,
				powered() ? reactorSignal() : 0, powered() ? cabinSignal() : 0};
	}

	/** Hammer on the redstone port: invert the redstone control. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		TileReconversionUnit m = getPort() == FuelLineStructure.PORT_REDSTONE ? getMaster() : null;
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

	/** The items drop when it comes apart, with the cabin's drum (closed with what it has) and the silo's powder; fluids and energy are lost. */
	public void dropContents()
	{
		if(cabin.inside)
			Block.spawnAsEntity(world, pos, cabin.fill > 0 ? ItemPowderDrum.of(drumGrade, cabin.fill) : new ItemStack(IAFuel.itemPowderDrum));
		if(silo > 0)
			Block.spawnAsEntity(world, pos, ItemGraded.withGrade(IAFuel.itemEnrichedUraniumDioxide, siloGrade, silo));
		progress = silo = cabin.tick = cabin.fill = 0;
		cabin.inside = false;
		for(int i = 0; i < SLOTS; i++)
		{
			Block.spawnAsEntity(world, pos, inventory.getStackInSlot(i).copy());
			inventory.setStackInSlot(i, ItemStack.EMPTY);
		}
	}

	// ---------- saving ----------
	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		if(!nbt.hasKey("machine"))
			return;
		NBTTagCompound m = nbt.getCompoundTag("machine");
		NBTTagCompound items = m.getCompoundTag("inventory");
		items.setInteger("Size", SLOTS);          // older saves had no module slots
		inventory.deserializeNBT(items);
		readTank(uf6, m.getCompoundTag("uf6"));
		readTank(steam, m.getCompoundTag("steam"));
		readTank(h2, m.getCompoundTag("h2"));
		readTank(hf, m.getCompoundTag("hf"));
		readTank(oil, m.getCompoundTag("oil"));
		energy.set(m.getInteger("energy"));
		selected = m.getInteger("selected");
		running = m.getBoolean("running");
		cabinRunning = m.hasKey("cabinRunning") ? m.getBoolean("cabinRunning") : running;
		redstoneInverted = m.getBoolean("redstoneInverted");
		progress = m.getInteger("progress");
		batchGrade = m.getInteger("batchGrade");
		silo = m.getInteger("silo");
		siloGrade = m.getInteger("siloGrade");
		cabin.inside = m.getBoolean("cabinInside");
		cabin.early = m.getBoolean("cabinEarly");
		cabin.tick = m.getInteger("cabinTick");
		cabin.fill = m.getInteger("cabinFill");
		drumGrade = m.getInteger("drumGrade");
		ejecting = m.getBoolean("ejecting");
		spared = m.getBoolean("spared");
		state = m.getInteger("state");
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		if(!isMaster())
			return nbt;
		NBTTagCompound m = new NBTTagCompound();
		m.setTag("inventory", inventory.serializeNBT());
		m.setTag("uf6", uf6.writeToNBT(new NBTTagCompound()));
		m.setTag("steam", steam.writeToNBT(new NBTTagCompound()));
		m.setTag("h2", h2.writeToNBT(new NBTTagCompound()));
		m.setTag("hf", hf.writeToNBT(new NBTTagCompound()));
		m.setTag("oil", oil.writeToNBT(new NBTTagCompound()));
		m.setInteger("energy", energy.getEnergyStored());
		m.setInteger("selected", selected);
		m.setBoolean("running", running);
		m.setBoolean("cabinRunning", cabinRunning);
		m.setBoolean("redstoneInverted", redstoneInverted);
		m.setInteger("progress", progress);
		m.setInteger("batchGrade", batchGrade);
		m.setInteger("silo", silo);
		m.setInteger("siloGrade", siloGrade);
		m.setBoolean("cabinInside", cabin.inside);
		m.setBoolean("cabinEarly", cabin.early);
		m.setInteger("cabinTick", cabin.tick);
		m.setInteger("cabinFill", cabin.fill);
		m.setInteger("drumGrade", drumGrade);
		m.setBoolean("ejecting", ejecting);
		m.setBoolean("spared", spared);
		m.setInteger("state", state);
		nbt.setTag("machine", m);
		return nbt;
	}
}
