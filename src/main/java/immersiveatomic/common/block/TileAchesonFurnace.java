package immersiveatomic.common.block;

import java.util.ArrayList;
import java.util.List;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.AchesonRecipe;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.IARecipes;
import immersiveatomic.common.IASounds;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.OilWear;
import immersiveatomic.common.item.ItemUHPElectrode;
import immersiveatomic.common.multiblock.FuelLineStructure;
import immersiveatomic.common.multiblock.MultiblockFuelLine;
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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RangedWrapper;

import static immersiveatomic.common.multiblock.FuelLineStructure.*;

/**
 * The Acheson Furnace (07/12/2026). Its cycle: with both electrodes fitted, a batch's materials and power, the current first
 * heats the bed ({@link #HEAT_TICKS}); hot, every material slot works at the same time, one item each ({@link #CYCLE_TICKS}), as
 * in IE's Arc Furnace: one of material and its supply, coke dust in most, make one product (the user, 07/12/2026). Each item draws
 * its own power. The material spreads itself over the slots ({@link #spread}) unless the player turns that off.
 * Without work the bed cools slowly, so going on soon after costs little. The electrodes wear by the tick of work, however many
 * items run. The transformer stands in insulating oil, which wears with the energy used ({@link OilWear}): without oil the furnace
 * stops. Ports, seen from the front: material in and product out at the front, supplies (coke) in and
 * by-product (IE's slag) out at the back.
 */
public class TileAchesonFurnace extends TileFuelLine implements ITickable, IHammerInteraction, ISoundTile
{
	public static final int MATERIAL = 0, COKE = 12, LEFT = 14, RIGHT = 15, OUTPUT = 16, BYPRODUCT = 22, SLOTS = 23;
	static final int VISUAL_LEFT = 1, VISUAL_RIGHT = 2, VISUAL_RUNNING = 4, VISUAL_CARBIDE = 8, VISUAL_POWERED = 16;
	/** Base numbers, scaled by the config's energy and time modifiers (configure, called by MachineSettings). */
	static final int BASE_ENERGY_PER_TICK = 256, BASE_CYCLE_TICKS = 200, BASE_ENERGY_CAPACITY = 32000;
	public static int ENERGY_PER_TICK = BASE_ENERGY_PER_TICK, CYCLE_TICKS = BASE_CYCLE_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;
	/** Its control systems while it waits: the panels go dark when the power runs out. */
	public static int IDLE_PER_TICK = 1;
	/** Cold to hot; cooling takes COOLING times as long. */
	public static int ACID_CAPACITY = 16000, OIL_CAPACITY = 4000, HEAT_TICKS = 600;
	public static double OIL_WEAR = 1;
	public static final int COOLING = 4;
	/** The electrodes' wear is written once every WEAR_STEP ticks of work; a gap in the power shorter than RUN_HOLD does not flicker the lights. */
	static final int WEAR_STEP = 20, RUN_HOLD = 10, PUSH_EVERY = 8;
	static final int TRANSFORMER = 0, ARC = 1, BED = 2, DRAUGHT = 3, PUMP = 4;
	/** Where each sound plays: the part's dx, dy, dz and the index in IASounds.soundAcheson. */
	static final int[][] SOUND_PARTS = {{0, 0, 3, TRANSFORMER}, {-2, 0, 1, ARC}, {-2, 0, 7, ARC}, {-2, 2, 3, BED}, {0, 2, 7, DRAUGHT}, {0, 0, 5, PUMP}};
	/** From this heat on the current sparks at the electrodes. */
	public static final float ARC_HEAT = .6F;

	public static void configure(IAConfig.AchesonFurnace c)
	{
		double energy = c.energyModifier, time = c.timeModifier;
		ENERGY_PER_TICK = MachineSettings.energy(BASE_ENERGY_PER_TICK, energy);
		CYCLE_TICKS = MachineSettings.time(BASE_CYCLE_TICKS, time);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, energy);
		ACID_CAPACITY = c.tankCapacity;
		OIL_CAPACITY = c.oilTankCapacity;
		HEAT_TICKS = c.heatingTicks;
		IDLE_PER_TICK = c.idleEnergy;
		OIL_WEAR = c.oilWearModifier;
		ItemUHPElectrode.LIFE = c.uhpElectrodeLife;
	}

	/** IE's slag, what the acid and the heat drive out of the graphite. */
	public static ItemStack slag(int count)
	{
		return new ItemStack(IEContent.itemMaterial, count, IARecipes.SLAG_META);
	}

	/** What an item port gives: pipes put things in or take things out, never both. */
	static class Port extends RangedWrapper
	{
		final boolean out;

		Port(ItemStackHandler inventory, int from, int to, boolean out)
		{
			super(inventory, from, to);
			this.out = out;
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
		{
			return out ? stack : super.insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate)
		{
			return out ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
		}
	}

	/**
	 * The material port: one opening that shares what comes in evenly among the slots, so they all work, or fills one after the other with the sharing off.
	 */
	class MaterialPort implements IItemHandler
	{
		@Override public int getSlots() { return 1; }
		@Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
		@Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
		@Override public int getSlotLimit(int slot) { return 64; }
		@Override public boolean isItemValid(int slot, ItemStack stack) { return AchesonRecipe.of(stack) != null; }

		@Override
		public ItemStack insertItem(int opening, ItemStack stack, boolean simulate)
		{
			if(AchesonRecipe.of(stack) == null)
				return stack;
			int[] count = new int[COKE];          // -1: holds something else
			for(int i = 0; i < COKE; i++)
			{
				ItemStack there = inventory.getStackInSlot(i);
				count[i] = there.isEmpty() ? 0 : ItemHandlerHelper.canItemStacksStack(there, stack) ? there.getCount() : -1;
			}
			int squeezed = squeeze(stack);
			if(squeezed >= 0)
				count[squeezed] = 0;
			int rest = stack.getCount(), max = Math.min(64, stack.getMaxStackSize());
			while(rest > 0)
			{
				int best = -1;
				for(int i = 0; i < COKE; i++)
					if(count[i] >= 0 && count[i] < max && (best < 0 || (autoSpread ? count[i] < count[best] : count[i] > count[best])))
						best = i;
				if(best < 0)
					break;
				count[best]++;
				rest--;
			}
			if(!simulate)
				makeRoom(stack);
			if(!simulate)
				for(int i = 0; i < COKE; i++)
					if(count[i] > inventory.getStackInSlot(i).getCount())
						inventory.setStackInSlot(i, ItemHandlerHelper.copyStackWithSize(stack, count[i]));
			return rest == stack.getCount() ? stack : ItemHandlerHelper.copyStackWithSize(stack, rest);
		}
	}

	private final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			if(slot < COKE)
				return AchesonRecipe.of(stack) != null;
			if(slot < LEFT)
				return AchesonRecipe.isSupply(stack);
			return slot < OUTPUT && ItemUHPElectrode.isGraphite(stack);
		}

		@Override public int getSlotLimit(int slot) { return slot == LEFT || slot == RIGHT ? 1 : super.getSlotLimit(slot); }
		@Override protected void onContentsChanged(int slot) { changed = true; markDirty(); }
	};

	final IItemHandler materialIn = new MaterialPort(), supplyIn = new Port(inventory, COKE, LEFT, false),
			productOut = new Port(inventory, OUTPUT, BYPRODUCT, true), byproductOut = new Port(inventory, BYPRODUCT, SLOTS, true);
	/** The process fluid: hydrofluoric acid for the graphite, dephenolized creosote for the electrodes. */
	final FluidTank acid = new FluidTank(ACID_CAPACITY)
	{
		@Override public boolean canFillFluidType(FluidStack stack)
		{
			return stack != null && AchesonRecipe.least(stack.getFluid()) > 0;
		}
		/** One fluid at a time; a rest too small for any item gives way to another fluid, or it would shut the furnace to it for good. */
		@Override public int fillInternal(FluidStack in, boolean doFill)
		{
			if(in != null && in.amount > 0 && fluid != null && !fluid.isFluidEqual(in) && canFillFluidType(in) && fluid.amount < AchesonRecipe.least(fluid.getFluid()))
			{
				if(!doFill)
					return Math.min(capacity, in.amount);
				fluid = null;
			}
			return super.fillInternal(in, doFill);
		}
		@Override protected void onContentsChanged() { changed = true; markDirty(); }
	};
	/** The transformer's insulating oil. */
	final FluidTank oil = new FluidTank(OIL_CAPACITY)
	{
		@Override public boolean canFillFluidType(FluidStack stack)
		{
			return stack != null && IAContent.isFluid(stack.getFluid(), IAPlantFluids.insulatingOil);
		}
		@Override protected void onContentsChanged() { markDirty(); }
	};
	final OilWear oilWear = new OilWear();
	private final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	/** The items or the acid changed since the batches were planned. */
	boolean changed = true;
	/** Each material slot's item under way: its recipe (null when empty), how far it is, whether it can run now. */
	final AchesonRecipe[] batch = new AchesonRecipe[COKE];
	final int[] progress = new int[COKE];
	final boolean[] active = new boolean[COKE];
	int actives;
	/** The last batches were boron carbide only. */
	boolean carbide;
	int heat, worked, hold, cooling;
	boolean redstoneInverted;
	/** The material spreads itself over the slots: when some comes in and when a slot runs out, never because the player takes some out. */
	boolean autoSpread = true;
	/** Since the last plan: a slot ran out; another material squeezed into a full furnace. */
	private boolean ranOut, newcomer;
	private int lastMaterial = -1;
	int visual, lastVisual = -1;
	LoopSound loop;

	public TileAchesonFurnace()
	{
		super(FuelLineStructure.ACHESON.kind());
		acid.setCanDrain(false);
		oil.setCanDrain(false);
	}

	public ItemStackHandler getInventory() { return inventory; }

	public TileAchesonFurnace getMaster()
	{
		TileMachinePart master = master();
		return master instanceof TileAchesonFurnace ? (TileAchesonFurnace)master : null;
	}

	private boolean exposed(Capability<?> capability, EnumFacing side)
	{
		int port = getPort();
		if(capability == CapabilityEnergy.ENERGY)
			return port == PORT_ENERGY && (side == null || side == EnumFacing.UP);
		if(side != null && side != portWorldFace())
			return false;
		return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && (port == PORT_FLUID || port == PORT_OIL)
				|| capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && itemPort(port) != null;
	}

	IItemHandler itemPort(int port)
	{
		return port == PORT_ITEM_IN ? materialIn : port == PORT_SUPPLY_IN ? supplyIn : port == PORT_ITEM_OUT ? productOut : port == PORT_BYPRODUCT_OUT ? byproductOut : null;
	}

	@Override
	public boolean hasCapability(Capability<?> capability, EnumFacing side)
	{
		return exposed(capability, side) && getMaster() != null || super.hasCapability(capability, side);
	}

	@Override
	public <T> T getCapability(Capability<T> capability, EnumFacing side)
	{
		TileAchesonFurnace master = exposed(capability, side) ? getMaster() : null;
		if(master == null)
			return super.getCapability(capability, side);
		if(capability == CapabilityEnergy.ENERGY)
			return CapabilityEnergy.ENERGY.cast(master.energy);
		if(capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
			return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(getPort() == PORT_OIL ? master.oil : master.acid);
		return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(master.itemPort(getPort()));
	}

	/** An output port hands its first stack to the inventory or conveyor in front of it. */
	void push()
	{
		TileAchesonFurnace m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null || !world.isBlockLoaded(pos.offset(face)))
			return;
		IItemHandler from = m.itemPort(getPort());
		int slot = 0;
		while(slot < from.getSlots() && from.getStackInSlot(slot).isEmpty())
			slot++;
		TileEntity out = slot < from.getSlots() ? loadedTile(world, pos.offset(face)) : null;
		IItemHandler target = out == null ? null : out.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		ItemStack offer = from.extractItem(slot, 64, true);
		int taken = offer.getCount() - ItemHandlerHelper.insertItem(target, offer, true).getCount();
		if(taken <= 0)
			return;
		ItemStack rest = ItemHandlerHelper.insertItem(target, from.extractItem(slot, taken, false), false);
		if(!rest.isEmpty())          // the target took less than it said
			m.storeBack(getPort() == PORT_ITEM_OUT ? OUTPUT + slot : BYPRODUCT + slot, rest);
	}

	private void storeBack(int slot, ItemStack rest)
	{
		inventory.setStackInSlot(slot, ItemHandlerHelper.copyStackWithSize(rest, inventory.getStackInSlot(slot).getCount() + rest.getCount()));
	}

	int take(int start, int end, IngredientStack what, int amount, boolean simulate)
	{
		for(int slot = start; slot < end && amount > 0; slot++)
		{
			ItemStack stack = inventory.getStackInSlot(slot);
			if(what.matchesItemStackIgnoringSize(stack))
				amount -= inventory.extractItem(slot, amount, simulate).getCount();
		}
		return amount;
	}

	int storeProduct(ItemStack result, boolean simulate)
	{
		return store(inventory, OUTPUT, BYPRODUCT, result, simulate);
	}

	/** Stores into the slots, compatible stacks before empty ones; returns what does not fit. */
	static int store(IItemHandlerModifiable inventory, int from, int to, ItemStack result, boolean simulate)
	{
		int remaining = result.getCount();
		for(int pass = 0; pass < 2 && remaining > 0; pass++)
			for(int slot = from; slot < to && remaining > 0; slot++)
			{
				ItemStack stack = inventory.getStackInSlot(slot);
				if(pass == 0 ? !ItemHandlerHelper.canItemStacksStack(stack, result) : !stack.isEmpty())
					continue;
				int count = Math.min(remaining, result.getMaxStackSize() - stack.getCount());
				if(count <= 0)
					continue;
				if(!simulate)
					inventory.setStackInSlot(slot, ItemHandlerHelper.copyStackWithSize(result, stack.getCount() + count));
				remaining -= count;
			}
		return remaining;
	}

	/**
	 * Spreads each material evenly over its slots. The empty slots go to whichever has the most items a slot; whole also shares out
	 * again the slots already taken, so that every material ends at about the same time.
	 */
	public void spread(boolean whole)
	{
		List<ItemStack> kinds = new ArrayList<>();
		List<List<Integer>> slots = new ArrayList<>();
		List<Integer> free = new ArrayList<>();
		int[] total = new int[COKE], want = new int[COKE];
		for(int i = 0; i < COKE; i++)
		{
			ItemStack stack = inventory.getStackInSlot(i);
			if(stack.isEmpty())
			{
				free.add(i);
				continue;
			}
			int k = 0;
			while(k < kinds.size() && !ItemHandlerHelper.canItemStacksStack(kinds.get(k), stack))
				k++;
			if(k == kinds.size())
			{
				kinds.add(stack.copy());
				slots.add(new ArrayList<>());
			}
			slots.get(k).add(i);
			total[k] += stack.getCount();
		}
		int left = COKE;
		for(int k = 0; k < kinds.size(); k++)
		{
			int max = kinds.get(k).getMaxStackSize();
			want[k] = whole ? (total[k] + max - 1) / max : slots.get(k).size();
			left -= want[k];
		}
		for(; left > 0; left--)
		{
			int most = -1;
			for(int k = 0; k < kinds.size(); k++)
				if(total[k] > want[k] && (most < 0 || total[k] * want[most] > total[most] * want[k]))
					most = k;
			if(most < 0)
				break;
			want[most]++;
		}
		for(int k = 0; k < kinds.size(); k++)          // a slot given up is the one whose item has come the least far
			for(List<Integer> mine = slots.get(k); mine.size() > want[k]; )
			{
				Integer least = mine.get(0);
				for(Integer i : mine)
					if(progress[i] <= progress[least])
						least = i;
				mine.remove(least);
				free.add(least);
			}
		for(int k = 0; k < kinds.size(); k++)
		{
			List<Integer> mine = slots.get(k);
			while(mine.size() < want[k])
				mine.add(free.remove(0));
			for(int n = 0; n < mine.size(); n++)
			{
				ItemStack share = ItemHandlerHelper.copyStackWithSize(kinds.get(k), total[k] / want[k] + (n < total[k] % want[k] ? 1 : 0));
				if(!ItemStack.areItemStacksEqual(share, inventory.getStackInSlot(mine.get(n))))
					inventory.setStackInSlot(mine.get(n), share);
			}
		}
		for(int i : free)
			if(!inventory.getStackInSlot(i).isEmpty())
				inventory.setStackInSlot(i, ItemStack.EMPTY);
	}

	/** With every slot taken by other materials: the one whose items fit in its material's other slots, or -1 (also when there is no need). */
	private int squeeze(ItemStack stack)
	{
		if(!autoSpread || AchesonRecipe.of(stack) == null)
			return -1;
		int best = -1;
		for(int i = 0; i < COKE; i++)
		{
			ItemStack there = inventory.getStackInSlot(i);
			if(there.isEmpty() || ItemHandlerHelper.canItemStacksStack(there, stack))
				return -1;
			int room = -there.getCount();
			for(int j = 0; j < COKE; j++)
				if(j != i && ItemHandlerHelper.canItemStacksStack(inventory.getStackInSlot(j), there))
					room += there.getMaxStackSize() - inventory.getStackInSlot(j).getCount();
			if(room >= 0 && (best < 0 || there.getCount() < inventory.getStackInSlot(best).getCount()))
				best = i;
		}
		return best;
	}

	/** Before another material comes in: frees a slot for it when they are all taken, so that one material never shuts the other out. */
	public void makeRoom(ItemStack stack)
	{
		int slot = squeeze(stack);
		if(slot < 0)
			return;
		ItemStack moved = inventory.getStackInSlot(slot).copy();
		inventory.setStackInSlot(slot, ItemStack.EMPTY);
		for(int j = 0; j < COKE && !moved.isEmpty(); j++)
			if(j != slot && !inventory.getStackInSlot(j).isEmpty())
				moved = inventory.insertItem(j, moved, false);
		newcomer = true;
	}

	public void toggleSpread()
	{
		autoSpread = !autoSpread;
		if(autoSpread)
			spread(false);
		markDirty();
	}

	private int material()
	{
		int n = 0;
		for(int i = 0; i < COKE; i++)
			n += inventory.getStackInSlot(i).getCount();
		return n;
	}

	/** Shares the supplies, the fluid and the room for the products among the slots' items, those under way first. */
	void plan()
	{
		int acidLeft = acid.getFluidAmount();
		int[] supplies = new int[LEFT - COKE];
		for(int i = 0; i < supplies.length; i++)
			supplies[i] = inventory.getStackInSlot(COKE + i).getCount();
		ItemStackHandler room = new ItemStackHandler(BYPRODUCT + 1 - OUTPUT);
		for(int i = 0; i < room.getSlots(); i++)
			room.setStackInSlot(i, inventory.getStackInSlot(OUTPUT + i).copy());
		for(int i = 0; i < COKE; i++)
		{
			AchesonRecipe r = AchesonRecipe.of(inventory.getStackInSlot(i));
			if(r != batch[i])
				progress[i] = 0;
			batch[i] = r;
			active[i] = false;
		}
		actives = 0;
		boolean graphite = false;
		int products = room.getSlots() - 1;
		for(int pass = 0; pass < 2; pass++)
			for(int i = 0; i < COKE; i++)
			{
				AchesonRecipe r = batch[i];
				if(r == null || progress[i] > 0 != (pass == 0))
					continue;
				if(!share(supplies, r.supply, false) || r.acid > 0 && (acidLeft < r.acid || !IAContent.isFluid(acid.getFluid().getFluid(), r.fluid)) || store(room, 0, products, r.output, true) > 0
						|| r.slag > 0 && store(room, products, products + 1, slag(r.slag), true) > 0)
					continue;
				share(supplies, r.supply, true);
				acidLeft -= r.acid;
				store(room, 0, products, r.output, false);
				if(r.slag > 0)
					store(room, products, products + 1, slag(r.slag), false);
				active[i] = true;
				actives++;
				graphite |= r.graphite;
			}
		if(actives > 0)
			carbide = !graphite;
	}

	/** Takes one item's supply out of what is left in each slot; false when it is not there. */
	private boolean share(int[] left, IngredientStack supply, boolean take)
	{
		int need = supply.inputSize;
		for(int i = 0; i < left.length && need > 0; i++)
			if(supply.matchesItemStackIgnoringSize(inventory.getStackInSlot(COKE + i)))
			{
				int n = Math.min(need, left[i]);
				need -= n;
				if(take)
					left[i] -= n;
			}
		return need <= 0;
	}

	/** Draws a tick's current through the transformer, which wears its oil. */
	private boolean current()
	{
		if(!energy.use(ENERGY_PER_TICK))
			return false;
		int worn = oilWear.use(OilWear.scaled(ENERGY_PER_TICK, OIL_WEAR), oil.getFluidAmount());
		if(worn > 0)
			oil.drainInternal(worn, true);
		return true;
	}

	/** One tick of current: heats the bed, or moves on every item there is power for. False when there was none. */
	boolean work()
	{
		if(heat < HEAT_TICKS)
		{
			if(!current())
				return false;
			heat++;
			return true;
		}
		boolean worked = false;
		for(int i = 0; i < COKE; i++)
			if(active[i])
			{
				if(!current())
					break;
				worked = true;
				if(++progress[i] >= CYCLE_TICKS)
					finish(i);
			}
		return worked;
	}

	private boolean electrode(int slot)
	{
		return ItemUHPElectrode.isGraphite(inventory.getStackInSlot(slot));
	}

	private void wear(int slot)
	{
		ItemStack stack = inventory.getStackInSlot(slot);
		if(!stack.isEmpty() && stack.attemptDamageItem(WEAR_STEP, world.rand, null))
			inventory.setStackInSlot(slot, ItemStack.EMPTY);
	}

	@Override
	public void update()
	{
		int port = getPort();
		boolean output = port == PORT_ITEM_OUT || port == PORT_BYPRODUCT_OUT;
		if(TickRetire.idle(this, isMaster() || (world.isRemote ? soundPart() >= 0 : output)))
			return;
		if(world.isRemote)
			clientTick();
		else if(isMaster())
			process();
		else if(output && world.getTotalWorldTime() % PUSH_EVERY == 0)
			push();
	}

	private void process()
	{
		if(changed)
		{
			int material = material();
			if(autoSpread && (ranOut || material > lastMaterial))
				spread(newcomer);
			ranOut = newcomer = false;
			lastMaterial = material;
			changed = false;
			plan();
		}
		if(actives > 0 && electrode(LEFT) && electrode(RIGHT) && oil.getFluidAmount() > 0 && signalled() == redstoneInverted && work())
		{
			hold = RUN_HOLD;
			if(++worked >= WEAR_STEP)
			{
				worked = 0;
				wear(LEFT);
				wear(RIGHT);
				markDirty();
			}
		}
		else
		{
			energy.use(IDLE_PER_TICK);
			if(hold > 0)
				hold--;
			else
				cool();
		}
		visual = (electrode(LEFT) ? VISUAL_LEFT : 0) | (electrode(RIGHT) ? VISUAL_RIGHT : 0) | (hold > 0 ? VISUAL_RUNNING : 0)
				| (carbide ? VISUAL_CARBIDE : 0) | (energy.getEnergyStored() > 0 || hold > 0 ? VISUAL_POWERED : 0);
		if(visual != lastVisual)
		{
			lastVisual = visual;
			IBlockState state = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, state, state, 2);
		}
	}

	void finish(int slot)
	{
		AchesonRecipe r = batch[slot];
		progress[slot] = 0;
		inventory.extractItem(slot, 1, false);
		ranOut |= inventory.getStackInSlot(slot).isEmpty();
		take(COKE, LEFT, r.supply, r.supply.inputSize, false);
		if(r.acid > 0)
			acid.drainInternal(r.acid, true);
		storeProduct(r.output, false);
		if(r.slag > 0)
			store(inventory, BYPRODUCT, SLOTS, slag(r.slag), false);
	}

	private void cool()
	{
		if(heat > 0 && ++cooling >= COOLING)
		{
			cooling = 0;
			heat--;
		}
	}

	// ---------- what the client shows ----------
	public boolean running()
	{
		return (visual & VISUAL_RUNNING) != 0;
	}

	public boolean powered()
	{
		return (visual & VISUAL_POWERED) != 0;
	}

	/** Whether the bed last held a boron carbide batch. */
	public boolean carbide()
	{
		return (visual & VISUAL_CARBIDE) != 0;
	}

	public boolean electrodeFitted(boolean left)
	{
		return (visual & (left ? VISUAL_LEFT : VISUAL_RIGHT)) != 0;
	}

	/** How hot the bed is, 0 to 1. */
	public float heat()
	{
		return heat / (float)HEAT_TICKS;
	}

	/** The sound this part plays, or -1. */
	private int soundPart()
	{
		for(int[] p : SOUND_PARTS)
			if(isPart(p))
				return p[3];
		return -1;
	}

	/** Client, master: whether a sound is heard now. The bed and the draught last as long as the heat; the acid is only pumped for the graphite. */
	private boolean sounds(int sound)
	{
		return sound == BED ? heat() > .35F : sound == DRAUGHT ? heat() > .15F
				: running() && (sound == TRANSFORMER || (sound == ARC ? heat() > ARC_HEAT : heat() >= 1 && !carbide()));
	}

	private void clientTick()
	{
		TileAchesonFurnace m = getMaster();
		boolean on = m != null && m.running();
		if(isMaster())
		{
			if(on)
				heat = Math.min(HEAT_TICKS, heat + 1);
			else
				cool();
			immersiveatomic.client.AchesonEffects.tick(this);
		}
		int sound = soundPart();
		if(sound < 0)
			return;
		if(loop == null)
			loop = new LoopSound(() -> IASounds.soundAcheson[sound][0], () -> IASounds.soundAcheson[sound][1], () -> IASounds.soundAcheson[sound][2], 24);
		loop.update(this, m != null && m.sounds(sound));
	}

	/** World point of a point of the Blockbench model (2 units a block, front -Z), whichever way the machine is turned. */
	public Vec3d modelPoint(double x, double y, double z)
	{
		BlockPos t = getTriggerPos();          // its middle is the model's 8, 3, 4
		return modelDirection(x - 8, y - 3, z - 4).add(t.getX() + .5, t.getY() + .5, t.getZ() + .5);
	}

	public Vec3d modelDirection(double x, double y, double z)
	{
		int turns = MultiblockFuelLine.turns(facing);
		int[] ex = FuelLineStructure.rotate(1, 0, turns, mirrored), ez = FuelLineStructure.rotate(0, 1, turns, mirrored);
		double u = z / 2, v = -x / 2;
		return new Vec3d(ex[0] * u + ez[0] * v, y / 2, ex[1] * u + ez[1] * v);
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

	/** Hammer on the redstone port: invert the redstone control. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		TileAchesonFurnace m = getPort() == PORT_REDSTONE ? getMaster() : null;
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

	/** The heat bars' height in the interface, in pixels. */
	public static final int BAR = 16;
	public static final int GUI_VALUES = 6 + COKE;

	/** Acid, energy, heat (pixels of the bar); then each slot's progress in pixels, -1 when it has nothing under way (an item that had to stop keeps its bar); then whether the material spreads itself; the oil; last, whether the tank holds creosote. */
	public int[] guiValues()
	{
		int[] v = new int[GUI_VALUES];
		v[0] = acid.getFluidAmount();
		v[1] = energy.getEnergyStored();
		v[2] = BAR * heat / HEAT_TICKS;
		v[3 + COKE] = autoSpread ? 1 : 0;
		v[4 + COKE] = oil.getFluidAmount();
		v[5 + COKE] = acid.getFluid() != null && IAContent.isFluid(acid.getFluid().getFluid(), IAPlantFluids.dephenolizedCreosote) ? 1 : 0;
		for(int i = 0; i < COKE; i++)
			v[3 + i] = active[i] || progress[i] > 0 ? BAR * progress[i] / CYCLE_TICKS : -1;
		return v;
	}

	public void dropContents()
	{
		for(int slot = 0; slot < inventory.getSlots(); slot++)
			Block.spawnAsEntity(world, pos, inventory.getStackInSlot(slot));
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		if(isMaster())
		{
			nbt.setTag("inventory", inventory.serializeNBT());
			nbt.setTag("acid", acid.writeToNBT(new NBTTagCompound()));
			nbt.setTag("oil", oil.writeToNBT(new NBTTagCompound()));
			nbt.setInteger("oilWear", oilWear.energy);
			nbt.setInteger("energy", energy.getEnergyStored());
			nbt.setIntArray("batches", progress.clone());
			nbt.setBoolean("carbide", carbide);
			nbt.setInteger("heat", heat);
			nbt.setBoolean("redstoneInverted", redstoneInverted);
			nbt.setBoolean("noSpread", !autoSpread);
		}
		return nbt;
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		if(isMaster())
		{
			NBTTagCompound saved = nbt.getCompoundTag("inventory").copy();
			saved.setInteger("Size", SLOTS);
			inventory.deserializeNBT(saved);
			readTank(acid, nbt.getCompoundTag("acid"));
			readTank(oil, nbt.getCompoundTag("oil"));
			oilWear.energy = nbt.getInteger("oilWear");
			energy.set(nbt.getInteger("energy"));
			int[] batches = nbt.getIntArray("batches");
			for(int i = 0; i < COKE; i++)
			{
				progress[i] = i < batches.length ? batches[i] : 0;
				batch[i] = AchesonRecipe.of(inventory.getStackInSlot(i));
			}
			carbide = nbt.getBoolean("carbide");
			heat = Math.min(HEAT_TICKS, nbt.getInteger("heat"));
			redstoneInverted = nbt.getBoolean("redstoneInverted");
			autoSpread = !nbt.getBoolean("noSpread");
			changed = true;
		}
	}

	private NBTTagCompound withVisual(NBTTagCompound tag)
	{
		if(isMaster())
		{
			tag.setInteger("visual", visual);
			tag.setInteger("heat", heat);
		}
		return tag;
	}

	private void readVisual(NBTTagCompound tag)
	{
		visual = tag.getInteger("visual");
		heat = tag.getInteger("heat");
	}

	@Override public NBTTagCompound getUpdateTag() { return withVisual(super.getUpdateTag()); }

	@Override
	public void handleUpdateTag(NBTTagCompound tag)
	{
		super.handleUpdateTag(tag);
		readVisual(tag);
	}

	@Override
	public SPacketUpdateTileEntity getUpdatePacket()
	{
		SPacketUpdateTileEntity packet = super.getUpdatePacket();
		return new SPacketUpdateTileEntity(pos, 0, withVisual(packet.getNbtCompound()));
	}

	@Override
	public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet)
	{
		super.onDataPacket(net, packet);
		readVisual(packet.getNbtCompound());
	}
}

