package immersiveatomic.common.block;

import immersiveatomic.common.IAConfig;
import immersiveatomic.common.MachineSettings;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import immersiveatomic.common.AssemblyStationRecipe;
import immersiveatomic.common.IAAssembly;
import immersiveatomic.common.multiblock.FuelLineStructure;
import immersiveatomic.common.item.ItemStationModule;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * The Modular Assembly Station's master and parts (22/11/2026, first working version, the interface of sketch v23). The master
 * holds:
 * <ul>
 * <li>the blueprint (on the reader) and the jig (in the drive), the six supplies, one tank with its containers, the products and
 * by-products;</li>
 * <li>the five modules in use, the fifteen spares and the worn ones. The jig decides which module goes in each place: an empty or
 * wrong place takes the matching spare by itself; a worn module goes out to the worn slots;</li>
 * <li>the chosen item (the screen's OK key) and whether it runs (the run key). Each assembly takes the materials, wears the five
 * modules once, and puts the product out; a component tape that runs out gives its empty reel as a by-product.</li>
 * </ul>
 * The fluid is not used yet (water for the reactor jig, oil for the turbine's, with their recipes). A redstone signal stops it; the
 * hammer on the redstone port inverts that. Amounts, times and energy are provisional.
 */
public class TileAssemblyStation extends TileFuelLine implements ITickable, IHammerInteraction, blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile
{
	public static final int SLOT_BLUEPRINT = 0, SLOT_JIG = 1, SLOT_SUPPLIES = 2, SUPPLIES = 6, SLOT_FLUID_IN = 8, SLOT_FLUID_OUT = 9,
			SLOT_PRODUCTS = 10, PRODUCTS = 4, SLOT_BYPRODUCTS = 14, BYPRODUCTS = 2, SLOT_MODULES = 16, MODULES = 5, SLOT_SPARES = 21,
			SPARES = 15, SLOT_WORN = 36, WORN = 3, SLOT_TAPES = 39, TAPES = 4, SLOT_SUPPLIES_MORE = 43, SLOTS = 46;
	/** The nine supplies (23/11/2026, the user: a full tape of 128 takes up to 8 stacks): the first six, then three more added at the end
	 * so older saves keep their slots. */
	public static final int[] SUPPLY_SLOTS = {2, 3, 4, 5, 6, 7, 43, 44, 45};
	/** Where an assembly's materials come from: the supplies (no loose components) and the component tapes. */
	public static final int[] MATERIALS = {2, 3, 4, 5, 6, 7, 43, 44, 45, 39, 40, 41, 42};
	public static int TANK_CAPACITY = 16000;
	static final int BASE_ENERGY_CAPACITY = 32000;
	public static int ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;

	/** The config's energy and time modifiers (MachineSettings): energy per tick, assembly time, energy buffer. */
	public static void configure(IAConfig.AssemblyStation c)
	{
		double energy = c.energyModifier, time = c.timeModifier;
		AssemblyStationRecipe.ENERGY_PER_TICK = MachineSettings.energy(AssemblyStationRecipe.BASE_ENERGY_PER_TICK, energy);
		AssemblyStationRecipe.CYCLE_TICKS = MachineSettings.time(AssemblyStationRecipe.BASE_CYCLE_TICKS, time);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, energy);
		TANK_CAPACITY = c.tankCapacity;
	}
	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5;

	public final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public int getSlotLimit(int slot)
		{
			return slot == SLOT_BLUEPRINT || slot == SLOT_JIG || slot >= SLOT_MODULES && slot < SLOT_TAPES ? 1 : 64;   // tapes: the item's limit (16 empty, 1 loaded)
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return valid(slot, stack);
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			if(slot == SLOT_BLUEPRINT && selected >= recipes().size())
				selected = -1;
			markDirty();
		}
	};
	public final FluidTank tank = new FluidTank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && fluidIndex(fluid) > 0 && fluidIndex(fluid) == fluidFor(jig());
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	public final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	/** The chosen item of the blueprint's list, or -1. */
	public int selected = -1;
	/** Where the screen's cursor was left (the user: the monitor keeps the last choice). */
	public int cursor;
	public boolean running;
	public int progress, state = STATE_IDLE;
	public boolean redstoneInverted;

	public TileAssemblyStation()
	{
		super(FuelLineStructure.ASSEMBLY_STATION.kind());
	}


	/** The fluids the tank takes: 1 water, 2 oil (0: not taken). */
	public static int fluidIndex(FluidStack f)
	{
		if(f == null || f.getFluid() == null)
			return 0;
		String n = f.getFluid().getName();
		return "water".equals(n) ? 1 : "oil".equals(n) ? 2 : 0;
	}

	/** The interface is modular too (the user, 22/11/2026): the tank only with a jig that uses a fluid, the tapes only with the one
	 * whose recipes take them. The fluid a jig uses: 1 water (reactor), 2 oil (turbine), 0 none. */
	public static int fluidFor(int jig)
	{
		return jig == 1 ? 1 : jig == 3 ? 2 : 0;
	}

	/** The component tape slot k is for: the k-th component the chosen item takes (empty: none). */
	public ItemStack tapeWanted(int k)
	{
		AssemblyStationRecipe r = recipe();
		if(r == null)
			return ItemStack.EMPTY;
		int n = 0;
		for(blusunrize.immersiveengineering.api.crafting.IngredientStack in : r.inputs)
		{
			ItemStack ex = in.getExampleStack();
			if(ex.isEmpty() || AssemblyStationRecipe.componentOf(ex.getItem()) < 0)
				continue;
			if(n++ == k)
				return ex;
		}
		return ItemStack.EMPTY;
	}

	public static boolean usesTapes(int jig)
	{
		return jig == 2;
	}

	static boolean isComponent(ItemStack s)
	{
		for(net.minecraft.item.Item c : IAAssembly.itemComponents)
			if(s.getItem() == c)
				return true;
		return false;
	}

	static boolean isModule(ItemStack s)
	{
		return AssemblyStationRecipe.moduleIndex(s) >= 0;
	}

	boolean valid(int slot, ItemStack stack)
	{
		if(stack.isEmpty())
			return true;
		if(slot == SLOT_BLUEPRINT)
			return AssemblyStationRecipe.jigFor(stack.getItem()) >= 0;
		if(slot == SLOT_JIG)
			return AssemblyStationRecipe.jigIndex(stack) >= 0;
		if(slot == SLOT_FLUID_IN)
			return fluidFor(jig()) > 0 && (FluidUtil.getFluidContained(stack) != null || FluidUtil.getFluidHandler(ItemHandlerHelper.copyStackWithSize(stack, 1)) != null);
		if(slot >= SLOT_MODULES && slot < SLOT_MODULES + MODULES)
		{
			int jig = jig();
			return isModule(stack) && (jig < 0 || AssemblyStationRecipe.moduleIndex(stack) == AssemblyStationRecipe.JIG_MODULES[jig][slot - SLOT_MODULES]);
		}
		if(slot >= SLOT_SPARES && slot < SLOT_SPARES + SPARES)
		{
			// one column per module place (the user, 22/11): with a jig, a column takes only its place's module
			int jig = jig();
			return isModule(stack) && (jig < 0 || AssemblyStationRecipe.moduleIndex(stack) == AssemblyStationRecipe.JIG_MODULES[jig][(slot - SLOT_SPARES) / 3]);
		}
		if(slot >= SLOT_TAPES && slot < SLOT_TAPES + TAPES)
		{
			// any slot, but one loaded tape per component (the user: no repeated tapes); empty tapes in as many slots as wanted
			if(!usesTapes(jig()) || stack.getItem() != IAAssembly.itemComponentTape)
				return false;
			int c = immersiveatomic.common.item.ItemComponentTape.component(stack);
			if(c < 0)
				return true;
			for(int s = SLOT_TAPES; s < SLOT_TAPES + TAPES; s++)
				if(s != slot && !inventory.getStackInSlot(s).isEmpty() && immersiveatomic.common.item.ItemComponentTape.component(inventory.getStackInSlot(s)) == c)
					return false;
			return true;
		}
		if(slot >= SLOT_SUPPLIES && slot < SLOT_SUPPLIES + SUPPLIES || slot >= SLOT_SUPPLIES_MORE)
			return stack.getItem() != IAAssembly.itemComponentTape && !isComponent(stack) && !isModule(stack)     // components only on tapes;
					&& AssemblyStationRecipe.jigIndex(stack) < 0 && AssemblyStationRecipe.jigFor(stack.getItem()) < 0;  // no modules, jigs, blueprints
		return false;   // fluid out, products, by-products, worn: only taken out
	}

	public int jig()
	{
		return AssemblyStationRecipe.jigIndex(inventory.getStackInSlot(SLOT_JIG));
	}

	public List<AssemblyStationRecipe> recipes()
	{
		ItemStack b = inventory.getStackInSlot(SLOT_BLUEPRINT);
		return b.isEmpty() ? java.util.Collections.emptyList() : AssemblyStationRecipe.of(b.getItem());
	}

	public AssemblyStationRecipe recipe()
	{
		List<AssemblyStationRecipe> r = recipes();
		return selected >= 0 && selected < r.size() ? r.get(selected) : null;
	}

	/** Whether the jig in the drive is the one the blueprint needs. */
	public boolean jigMatches()
	{
		ItemStack b = inventory.getStackInSlot(SLOT_BLUEPRINT);
		return !b.isEmpty() && jig() >= 0 && AssemblyStationRecipe.jigFor(b.getItem()) == jig();
	}

	/** Whether the module in place k is there, the right one, and not worn. */
	public boolean moduleReady(int k)
	{
		int jig = jig();
		ItemStack m = inventory.getStackInSlot(SLOT_MODULES + k);
		return jig >= 0 && !m.isEmpty() && AssemblyStationRecipe.moduleIndex(m) == AssemblyStationRecipe.JIG_MODULES[jig][k] && !ItemStationModule.worn(m);
	}

	public TileAssemblyStation getMaster()
	{
		return (TileAssemblyStation)master();
	}

	// ---------- the ports ----------
	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		boolean right;
		if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
			right = port == FuelLineStructure.PORT_ITEM_IN || port == FuelLineStructure.PORT_ITEM_OUT || port == FuelLineStructure.PORT_MODULE_IN
					|| port == FuelLineStructure.PORT_WORN_OUT || port == FuelLineStructure.PORT_BYPRODUCT_OUT;
		else if(cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
			right = port == FuelLineStructure.PORT_FLUID || port == FuelLineStructure.PORT_FLUID_OUT;
		else if(cap == CapabilityEnergy.ENERGY)
			right = port == FuelLineStructure.PORT_ENERGY;
		else
			return false;
		if(!right)
			return false;
		if(port == FuelLineStructure.PORT_ENERGY)
			return side == null || side == EnumFacing.UP;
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
			TileAssemblyStation m = getMaster();
			if(m != null)
			{
				int port = getPort();
				if(cap == CapabilityEnergy.ENERGY)
					return CapabilityEnergy.ENERGY.cast(m.energy);
				if(cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
					return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(port == FuelLineStructure.PORT_FLUID ? m.fluidIn : m.fluidOut);
				return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(m.portHandler(port));
			}
		}
		return super.getCapability(cap, side);
	}

	final net.minecraftforge.fluids.capability.IFluidHandler fluidIn = new net.minecraftforge.fluids.capability.templates.FluidHandlerConcatenate(tank)
	{
		@Override
		public FluidStack drain(FluidStack resource, boolean doDrain)
		{
			return null;
		}

		@Override
		public FluidStack drain(int maxDrain, boolean doDrain)
		{
			return null;
		}
	};
	final net.minecraftforge.fluids.capability.IFluidHandler fluidOut = new net.minecraftforge.fluids.capability.templates.FluidHandlerConcatenate(tank)
	{
		@Override
		public int fill(FluidStack resource, boolean doFill)
		{
			return 0;
		}
	};

	/** What an item port does: put in (supplies; modules and jigs) or take out (products, worn, by-products). */
	IItemHandler portHandler(int port)
	{
		switch(port)
		{
			case FuelLineStructure.PORT_ITEM_IN:
				return new Range(MATERIALS, true, false);
			case FuelLineStructure.PORT_ITEM_OUT:
				return new Range(range(SLOT_PRODUCTS, PRODUCTS), false, true);
			case FuelLineStructure.PORT_MODULE_IN:
				return new Range(range(SLOT_SPARES, SPARES), true, false);       // the jig only by hand (the user)
			case FuelLineStructure.PORT_WORN_OUT:
				return new Range(range(SLOT_WORN, WORN), false, true);
			default:
				return new Range(concat(range(SLOT_BYPRODUCTS, BYPRODUCTS), range(SLOT_WORN, WORN)), false, true);   // by-products and worn modules
		}
	}

	static int[] range(int first, int count)
	{
		int[] r = new int[count];
		for(int i = 0; i < count; i++)
			r[i] = first + i;
		return r;
	}

	static int[] concat(int[] a, int[] b)
	{
		int[] r = java.util.Arrays.copyOf(a, a.length + b.length);
		System.arraycopy(b, 0, r, a.length, b.length);
		return r;
	}

	/** Some slots of the inventory, for a port: the modules port puts a jig into the drive and modules into their columns. */
	class Range implements IItemHandler
	{
		final int[] slots;
		final boolean in, out;

		Range(int[] slots, boolean in, boolean out)
		{
			this.slots = slots;
			this.in = in;
			this.out = out;
		}

		@Override
		public int getSlots()
		{
			return slots.length;
		}

		@Override
		public ItemStack getStackInSlot(int slot)
		{
			return inventory.getStackInSlot(slots[slot]);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
		{
			return in && valid(slots[slot], stack) ? inventory.insertItem(slots[slot], stack, simulate) : stack;
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate)
		{
			return out ? inventory.extractItem(slots[slot], amount, simulate) : ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return inventory.getSlotLimit(slots[slot]);
		}
	}

	// ---------- the station ----------
	@Override
	public void update()
	{
		if(TickRetire.idle(this, isMaster()))
			return;
		if(!isMaster())
			return;
		if(world.isRemote)
		{
			hum.update(this, shownRunning);         // the machine's hum while it assembles (the client knows it from the sync)
			return;
		}
		handleContainers();
		swapModules();
		process();
		sounds();
		syncShown();
	}

	// ---------- the structure comes alive (the user, 22/11/2026) ----------
	/** On the clients: the jig in the drive (-1 none) and which of its five places hold their module (bits), drawn on the structure. */
	public int shownJig = -1, shownModules, shownTapes;
	public boolean shownRunning;
	boolean sentRunning;
	int sentJig = -2, sentModules = -1, sentTapes = -1;
	net.minecraft.item.Item lastBlueprint, lastJig;
	boolean primed;

	/** The blueprint on the reader and the jig in the drive make a sound going in or out. */
	void sounds()
	{
		net.minecraft.item.Item b = inventory.getStackInSlot(SLOT_BLUEPRINT).getItem(), j = inventory.getStackInSlot(SLOT_JIG).getItem();
		boolean bIn = !inventory.getStackInSlot(SLOT_BLUEPRINT).isEmpty(), jIn = !inventory.getStackInSlot(SLOT_JIG).isEmpty();
		if(primed)
		{
			if(b != lastBlueprint)
				world.playSound(null, pos, bIn ? immersiveatomic.common.IASounds.soundStationBlueprintIn : immersiveatomic.common.IASounds.soundStationBlueprintOut,   // paper (the user's)
						net.minecraft.util.SoundCategory.BLOCKS, 1F, 1F);
			if(j != lastJig)
				world.playSound(null, pos, jIn ? immersiveatomic.common.IASounds.soundStationJigIn : immersiveatomic.common.IASounds.soundStationJigOut,   // a floppy disk (the user's)
						net.minecraft.util.SoundCategory.BLOCKS, 1F, 1F);
		}
		lastBlueprint = b;
		lastJig = j;
		primed = true;
	}

	int modulesMask()
	{
		int jig = jig(), mask = 0;
		if(jig >= 0)
			for(int k = 0; k < MODULES; k++)
				if(AssemblyStationRecipe.moduleIndex(inventory.getStackInSlot(SLOT_MODULES + k)) == AssemblyStationRecipe.JIG_MODULES[jig][k])
					mask |= 1 << k;
		return mask;
	}

	/** Which tape slots hold a tape (drawn as reels on the pick-and-place's tower, electronics jig only). */
	int tapesMask()
	{
		int mask = 0;
		if(usesTapes(jig()))
			for(int k = 0; k < TAPES; k++)
				if(!inventory.getStackInSlot(SLOT_TAPES + k).isEmpty())
					mask |= 1 << k;
		return mask;
	}

	void syncShown()
	{
		int jig = jig(), mask = modulesMask(), tapes = tapesMask();
		boolean on = state == STATE_RUNNING;
		if(jig != sentJig || mask != sentModules || tapes != sentTapes || on != sentRunning)
		{
			sentRunning = on;
			sentJig = jig;
			sentModules = mask;
			sentTapes = tapes;
			net.minecraft.block.state.IBlockState st = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, st, st, 2);
		}
	}

	// ---------- the sounds while it works (23/11/2026, the user: simple for now: a hum and each module in its turn) ----------
	/** The hum: the Electrolyzer's rectifier (an electric hum), from the master. */
	final LoopSound hum = new LoopSound(() -> immersiveatomic.common.IASounds.soundElectrolyzerRectifierStart,
			() -> immersiveatomic.common.IASounds.soundElectrolyzerRectifierLoop, () -> immersiveatomic.common.IASounds.soundElectrolyzerRectifierStop, 20);
	/** Each module's short sound as it acts (IAAssembly.MODULES order), IE's or vanilla's for now: name, volume, pitch. */
	static final Object[][] MODULE_SOUNDS = {
			{"minecraft:block.piston.extend", 0.35F, 1.7F},             // arm
			{"immersiveengineering:spark", 0.6F, 1.0F},                 // welder
			{"immersiveengineering:metalPressSmash", 0.5F, 1.1F},       // press
			{"minecraft:block.anvil.use", 0.25F, 1.8F},                 // machining
			{"immersiveengineering:chute", 0.6F, 1.0F},                 // feeder
			{"minecraft:ui.button.click", 0.5F, 1.6F},                  // pick-and-place
			{"minecraft:item.firecharge.use", 0.3F, 1.2F},              // oven
			{"minecraft:block.note.pling", 0.4F, 2.0F},                 // optical inspection
			{"immersiveengineering:chargeFast", 0.4F, 1.2F}};           // non-destructive inspection

	void moduleSound(int module)
	{
		Object[] s = MODULE_SOUNDS[module];
		net.minecraft.util.SoundEvent e = net.minecraft.util.SoundEvent.REGISTRY.getObject(new net.minecraft.util.ResourceLocation((String)s[0]));
		if(e != null)
			world.playSound(null, pos, e, net.minecraft.util.SoundCategory.BLOCKS, (Float)s[1], (Float)s[2]);
	}

	@Override
	public boolean shoudlPlaySound(String sound)
	{
		return isMaster() && hum.shouldPlay(this, sound);
	}

	@Override
	public void invalidate()
	{
		super.invalidate();
		if(world != null && world.isRemote && isMaster())
			hum.stop(this);
	}

	@Override
	public void onChunkUnload()
	{
		super.onChunkUnload();
		if(world != null && world.isRemote && isMaster())
			hum.stop(this);
	}

	void writeShown(NBTTagCompound nbt)
	{
		if(isMaster() && world != null && !world.isRemote)
		{
			nbt.setInteger("shownJig", jig());
			nbt.setInteger("shownModules", modulesMask());
			nbt.setInteger("shownTapes", tapesMask());
			nbt.setBoolean("shownRunning", state == STATE_RUNNING);
		}
	}

	void readShown(NBTTagCompound nbt)
	{
		if(nbt.hasKey("shownJig"))
		{
			shownJig = nbt.getInteger("shownJig");
			shownModules = nbt.getInteger("shownModules");
			shownTapes = nbt.getInteger("shownTapes");
			shownRunning = nbt.getBoolean("shownRunning");
		}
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

	@Override
	public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket()
	{
		NBTTagCompound nbt = super.getUpdatePacket().getNbtCompound();
		writeShown(nbt);
		return new net.minecraft.network.play.server.SPacketUpdateTileEntity(pos, 0, nbt);
	}

	@Override
	public void onDataPacket(net.minecraft.network.NetworkManager net, net.minecraft.network.play.server.SPacketUpdateTileEntity pkt)
	{
		super.onDataPacket(net, pkt);
		readShown(pkt.getNbtCompound());
	}

	void handleContainers()
	{
		ItemStack in = inventory.getStackInSlot(SLOT_FLUID_IN);
		if(in.isEmpty())
			return;
		FluidActionResult r = FluidUtil.tryEmptyContainer(ItemHandlerHelper.copyStackWithSize(in, 1), tank, Integer.MAX_VALUE, null, false);
		if(!r.isSuccess() && tank.getFluidAmount() > 0)
			r = FluidUtil.tryFillContainer(ItemHandlerHelper.copyStackWithSize(in, 1), tank, Integer.MAX_VALUE, null, false);
		if(!r.isSuccess() || !fits(SLOT_FLUID_OUT, r.getResult()))
			return;
		ItemStack copy = ItemHandlerHelper.copyStackWithSize(in, 1);
		r = FluidUtil.tryEmptyContainer(copy, tank, Integer.MAX_VALUE, null, true);
		if(!r.isSuccess())
			r = FluidUtil.tryFillContainer(copy, tank, Integer.MAX_VALUE, null, true);
		put(SLOT_FLUID_OUT, r.getResult());
		in.shrink(1);
		inventory.setStackInSlot(SLOT_FLUID_IN, in);
	}

	boolean fits(int slot, ItemStack stack)
	{
		ItemStack out = inventory.getStackInSlot(slot);
		return stack.isEmpty() || out.isEmpty() || ItemHandlerHelper.canItemStacksStack(out, stack) && out.getCount() + stack.getCount() <= out.getMaxStackSize();
	}

	void put(int slot, ItemStack stack)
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

	/** Puts a stack into a group of slots (merging first); false when it does not all fit (nothing changes then). */
	boolean putIn(int first, int count, ItemStack stack, boolean simulate)
	{
		ItemStack rest = stack.copy();
		for(int pass = 0; pass < 2 && !rest.isEmpty(); pass++)
			for(int s = first; s < first + count && !rest.isEmpty(); s++)
			{
				ItemStack have = inventory.getStackInSlot(s);
				if(pass == 0 && have.isEmpty() || pass == 1 && !have.isEmpty())
					continue;
				int limit = Math.min(rest.getMaxStackSize(), 64);
				if(have.isEmpty())
				{
					int n = Math.min(limit, rest.getCount());
					if(!simulate)
						inventory.setStackInSlot(s, ItemHandlerHelper.copyStackWithSize(rest, n));
					rest.shrink(n);
				}
				else if(ItemHandlerHelper.canItemStacksStack(have, rest))
				{
					int n = Math.min(limit - have.getCount(), rest.getCount());
					if(n > 0)
					{
						if(!simulate)
						{
							have.grow(n);
							inventory.setStackInSlot(s, have);
						}
						rest.shrink(n);
					}
				}
			}
		return rest.isEmpty();
	}

	/** Each place holds the module the jig wants there: a wrong one back among the spares, a worn one out, an empty one filled. */
	void swapModules()
	{
		int jig = jig();
		for(int k = 0; k < MODULES; k++)
		{
			int slot = SLOT_MODULES + k;
			ItemStack m = inventory.getStackInSlot(slot);
			if(!m.isEmpty())
			{
				boolean worn = ItemStationModule.worn(m), wrong = jig >= 0 && AssemblyStationRecipe.moduleIndex(m) != AssemblyStationRecipe.JIG_MODULES[jig][k];
				if(worn && putIn(SLOT_WORN, WORN, m, true))
				{
					putIn(SLOT_WORN, WORN, m, false);
					inventory.setStackInSlot(slot, ItemStack.EMPTY);
				}
				else if(!worn && wrong)
				{
					// the jig changed: back to a column that takes it, or out with the worn ones
					int to = -1;
					for(int s = SLOT_SPARES; s < SLOT_SPARES + SPARES && to < 0; s++)
						if(inventory.getStackInSlot(s).isEmpty() && valid(s, m))
							to = s;
					for(int s = SLOT_WORN; s < SLOT_WORN + WORN && to < 0; s++)
						if(inventory.getStackInSlot(s).isEmpty())
							to = s;
					if(to >= 0)
					{
						inventory.setStackInSlot(to, m.copy());
						inventory.setStackInSlot(slot, ItemStack.EMPTY);
					}
				}
			}
			if(jig < 0 || !inventory.getStackInSlot(slot).isEmpty())
				continue;
			int want = AssemblyStationRecipe.JIG_MODULES[jig][k];
			for(int s = SLOT_SPARES + 3 * k; s < SLOT_SPARES + 3 * k + 3; s++)            // from its own column
			{
				ItemStack spare = inventory.getStackInSlot(s);
				if(AssemblyStationRecipe.moduleIndex(spare) != want || ItemStationModule.worn(spare))
					continue;
				inventory.setStackInSlot(slot, ItemHandlerHelper.copyStackWithSize(spare, 1));
				spare.shrink(1);
				inventory.setStackInSlot(s, spare);
				break;
			}
		}
	}

	boolean allReady()
	{
		for(int k = 0; k < MODULES; k++)
			if(!moduleReady(k))
				return false;
		return true;
	}

	void process()
	{
		int before = state;
		AssemblyStationRecipe r = recipe();
		if(!running || r == null)
		{
			state = STATE_IDLE;
			if(r == null)          // paused, the assembly waits where it is
				progress = 0;
		}
		else if(signalled() != redstoneInverted)
			state = STATE_DISABLED;
		else if(!jigMatches() || !allReady() || !r.matches(inventory, MATERIALS))
		{
			state = STATE_NO_INPUT;
			progress = 0;
		}
		else if(!putIn(SLOT_PRODUCTS, PRODUCTS, r.output, true) || !putIn(SLOT_BYPRODUCTS, BYPRODUCTS, new ItemStack(IAAssembly.itemEmptyReel, 2), true))
			state = STATE_OUTPUT_FULL;
		else if(!energy.use(AssemblyStationRecipe.ENERGY_PER_TICK))
			state = STATE_NO_POWER;
		else
		{
			state = STATE_RUNNING;
			int slice = Math.max(1, AssemblyStationRecipe.CYCLE_TICKS / MODULES);
			if(progress % slice == 0 && jig() >= 0)                  // each place's module acts in turn, with its sound
				moduleSound(AssemblyStationRecipe.JIG_MODULES[jig()][Math.min(MODULES - 1, progress / slice)]);
			if(++progress >= AssemblyStationRecipe.CYCLE_TICKS)
			{
				progress = 0;
				int reels = r.consume(inventory, MATERIALS);
				putIn(SLOT_PRODUCTS, PRODUCTS, r.output.copy(), false);
				if(reels > 0)
					putIn(SLOT_BYPRODUCTS, BYPRODUCTS, new ItemStack(IAAssembly.itemEmptyReel, reels), false);
				for(int k = 0; k < MODULES; k++)
				{
					ItemStack m = inventory.getStackInSlot(SLOT_MODULES + k).copy();
					ItemStationModule.use(m);
					inventory.setStackInSlot(SLOT_MODULES + k, m);
				}
			}
		}
		if(state != before)
			markDirty();
	}

	/** The keys under the screen: choose an item (its index), or run / stop. */
	public void choose(int index)
	{
		List<AssemblyStationRecipe> r = recipes();
		if(index >= 0 && index < r.size() && r.get(index).defined)
		{
			if(selected != index)
				progress = 0;
			selected = index;
			markDirty();
		}
	}

	public void toggleRunning()
	{
		running = !running;
		markDirty();
	}

	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		if(getPort() != FuelLineStructure.PORT_REDSTONE)
			return false;
		TileAssemblyStation m = getMaster();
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

	/** The items drop when it comes apart; the fluid and energy are lost. */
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

	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		if(nbt.hasKey("inventory"))
		{
			// item by item: a save from before the tapes (39 slots) must not shrink the inventory
			ItemStackHandler saved = new ItemStackHandler();
			saved.deserializeNBT(nbt.getCompoundTag("inventory"));
			for(int i = 0; i < SLOTS; i++)
				inventory.setStackInSlot(i, i < saved.getSlots() ? saved.getStackInSlot(i) : ItemStack.EMPTY);
		}
		readTank(tank, nbt.getCompoundTag("tank"));
		energy.set(nbt.getInteger("energy"));
		selected = nbt.hasKey("selected") ? nbt.getInteger("selected") : -1;
		cursor = nbt.getInteger("cursor");
		running = nbt.getBoolean("running");
		progress = nbt.getInteger("progress");
		redstoneInverted = nbt.getBoolean("redstoneInverted");
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		if(isMaster())
		{
			nbt.setTag("inventory", inventory.serializeNBT());
			nbt.setTag("tank", tank.writeToNBT(new NBTTagCompound()));
			nbt.setInteger("energy", energy.getEnergyStored());
			nbt.setInteger("selected", selected);
			nbt.setInteger("cursor", cursor);
			nbt.setBoolean("running", running);
			nbt.setInteger("progress", progress);
			nbt.setBoolean("redstoneInverted", redstoneInverted);
		}
		return nbt;
	}
}
