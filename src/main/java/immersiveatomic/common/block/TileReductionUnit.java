package immersiveatomic.common.block;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IASounds;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.item.ItemConcentrateDrum;
import immersiveatomic.common.multiblock.MultiblockReductionUnit;
import immersiveatomic.common.multiblock.ReductionUnitStructure;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;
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
 * One part of a formed Reduction Unit (23/12/2026): yellowcake and hydrogen in, uranium dioxide powder and water out.
 *
 * The drums: a hoist takes a filled Concentrate Drum off the conveyor, tips all of it into the hopper (the interface's
 * slot of 64) and puts the empty one down beside it. It starts only when the whole drum fits and there is room for one more
 * empty; one drum at a time. The hoist's ticks are the model's animation (client/RenderReductionUnit).
 *
 * The bed: hydrogen blows through the powder and takes five seconds to lift it; with the bed up the machine works. The bed
 * stays up while there is power and hydrogen, also with nothing to do; without either the powder settles, and the cycle
 * waits where it was. What a cycle takes stays in the hopper and the tank until it ends.
 */
public class TileReductionUnit extends TileRowMachine implements ITickable, IHammerInteraction, ISoundTile
{
	/** Base numbers, scaled by the config (configure, called by MachineSettings). Holding the bed up takes an eighth of the working power. */
	static final int BASE_ENERGY = 128, BASE_HOLD_ENERGY = 16, BASE_CYCLE_TICKS = 200, BASE_ENERGY_CAPACITY = 16000;
	public static int ENERGY = BASE_ENERGY, HOLD_ENERGY = BASE_HOLD_ENERGY, CYCLE_TICKS = BASE_CYCLE_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY,
			TANK_CAPACITY = 16000, PUSH_PER_TICK = 100, IDLE_ENERGY = 1;
	public static final int HYDROGEN_PER_CYCLE = 250, WATER_PER_CYCLE = 250;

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

	/** The bed: up in five seconds, settled in two. */
	public static final int BED_TICKS = 100;
	static final int BED_FALL = 3;
	/** Ticks without power or hydrogen before the bed settles: IE's wires and pipes do not deliver on every tick. */
	static final int COAST_TICKS = 20;
	/** The filter is blown clean every so many cycles. */
	static final int BLAST_CYCLES = 8;

	// The hoist's ticks: the animation's times (drum_unloading, 20 ticks a second)
	/** A drum slides in from the port first (arrival); then the hoist runs from HOIST_START to HOIST_END. */
	public static final int ARRIVAL_TICKS = 16, HOIST_START = 36, HOIST_CLAMP = 112, HOIST_GRAB = 118, HOIST_OVER = 188, HOIST_POUR = 262, HOIST_BACK = 338, HOIST_DOWN = 374, HOIST_RELEASE = 446,
			HOIST_UP = 456, HOIST_PUSH = 482, HOIST_PUT = 512, HOIST_END = 536;

	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5, STATE_LIFTING = 6;
	/** The drum waiting, the empties, the hopper, the powder; the last is the drum on the hoist: not in the interface, but saved and dropped like the others. */
	public static final int SLOT_DRUM = 0, SLOT_EMPTY = 1, SLOT_HOPPER = 2, SLOT_POWDER = 3, SLOT_CRANE = 4, SLOTS = 5;
	/** The client hears of a change at most this often. */
	static final int SYNC_TICKS = 5;

	@Override
	int place()
	{
		return REDUCTION;
	}

	/** The hydrogen the Fluorination Unit of a whole row gives back; null in a shorter one. */
	FluidTank hydrogenBack()
	{
		TileRowMachine middle = beside(1), last = middle == null ? null : middle.beside(1);
		return last == null ? null : ((TileFluorinationUnit)last).hydrogen;
	}

	@Override
	protected Layout layout()
	{
		return MultiblockReductionUnit.instance;
	}

	@Override
	public TileReductionUnit getMaster()
	{
		return (TileReductionUnit)master();
	}

	@Override
	public String boundsName()
	{
		return "reduction_unit";
	}

	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		/** Only filled drums, and only where they wait: loose yellowcake does not go in. */
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return slot == SLOT_DRUM && stack.getItem() == IAContent.itemConcentrateDrum && ItemConcentrateDrum.contents(stack) > 0;
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
		{
			return isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
		}

		/** The hoist is coming down for this drum: it stays. */
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate)
		{
			return slot == SLOT_DRUM && hoist > 0 && hoist < HOIST_GRAB || slot == SLOT_CRANE ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			markDirty();
		}
	};
	final FluidTank hydrogen = new FluidTank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && fluid.getFluid().getName().equals(IAContent.fluidHydrogen.getName());
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final FluidTank water = new FluidTank(TANK_CAPACITY)
	{
		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	int progress, state = STATE_IDLE;
	/** The bed's height, 0 to BED_TICKS, and the ticks it has gone unheld. */
	int bed, unheld;
	/** Cycles since the filter was last blown clean. */
	int cycles;
	/** The drum's way in (0 to ARRIVAL_TICKS), then the hoist's tick (0: it stands still). */
	int arrival, hoist;
	/** Whether the drum or the hoist moved this tick; whether there was any energy: the lamps. */
	boolean moving, fed;
	boolean redstoneInverted;
	long sent = -1;
	int signal = -1;

	// ---------- client ----------
	public int clientState, clientHopper, clientArrival, clientHoist;
	public boolean clientPowered, clientMoving, clientEmpties;
	public float clientBed;
	/** As drawn, easing: the bed (0 to 1) and the hopper's heap (0 to 1); this tick's and the last one's. */
	public float bedShown, bedLast, heapShown, heapLast;
	/** Ticks left of an empty drum's way out of the machine. */
	public int leaving;
	public static final int LEAVING_TICKS = 10;
	/** Client: how hot the coil looks (0 to 1), and when that was last drawn. */
	public float heat, heatAt;
	private AxisAlignedBB renderBox;

	/** Where the sounds play: the coil, the cooler's motor (the bed's in the master); the filter, the hoist. */
	static final int[] HEATER_PART = {-6, 2, 1}, SCREW_PART = {-5, 2, 6}, FILTER_PART = {-3, 2, 4}, HOIST_PART = {-6, 8, -2};
	final LoopSound bedSound = new LoopSound(() -> IASounds.soundReduction[0][0], () -> IASounds.soundReduction[0][1], () -> IASounds.soundReduction[0][2], 60).volume(LoopSound.BIG);
	final LoopSound heaterSound = new LoopSound(() -> IASounds.soundReduction[1][0], () -> IASounds.soundReduction[1][1], () -> IASounds.soundReduction[1][2], 24);
	final LoopSound screwSound = new LoopSound(() -> IASounds.soundReduction[2][0], () -> IASounds.soundReduction[2][1], () -> IASounds.soundReduction[2][2], 60);

	public TileReductionUnit()
	{
		hydrogen.setCanDrain(false);
		water.setCanFill(false);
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

	final ItemPort drumPort = new ItemPort(SLOT_DRUM, true), emptyPort = new ItemPort(SLOT_EMPTY, false), powderPort = new ItemPort(SLOT_POWDER, false);

	ItemPort itemPort(int port)
	{
		return port == ReductionUnitStructure.PORT_DRUMS ? drumPort : port == ReductionUnitStructure.PORT_EMPTIES ? emptyPort : port == ReductionUnitStructure.PORT_POWDER ? powderPort : null;
	}

	FluidTank portTank(int port)
	{
		return port == ReductionUnitStructure.PORT_HYDROGEN ? hydrogen : port == ReductionUnitStructure.PORT_WATER ? water : null;
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		if(cap == CapabilityEnergy.ENERGY)          // the socket on the cabinet's roof
			return port == ReductionUnitStructure.PORT_ENERGY && (side == null || side == EnumFacing.UP);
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
		TileReductionUnit m = portServes(cap, side) ? getMaster() : null;
		if(m == null)
			return super.getCapability(cap, side);
		if(cap == CapabilityEnergy.ENERGY)
			return CapabilityEnergy.ENERGY.cast(m.energy);
		return cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(m.itemPort(getPort()))
				: CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.portTank(getPort()));
	}

	static boolean isOutlet(int port)
	{
		return port == ReductionUnitStructure.PORT_WATER || port == ReductionUnitStructure.PORT_EMPTIES || port == ReductionUnitStructure.PORT_POWDER;
	}

	/** The output ports push into what stands in front of them. */
	void push()
	{
		TileReductionUnit m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null)
			return;
		ItemPort items = m.itemPort(getPort());
		ItemStack one = items == null ? ItemStack.EMPTY : items.extractItem(0, 1, true);
		if(items == null ? m.water.getFluidAmount() <= 0 : one.isEmpty())
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null)
			return;
		if(items == null)
		{
			IFluidHandler target = out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
			int taken = target == null ? 0 : target.fill(m.water.drainInternal(PUSH_PER_TICK, false), true);
			if(taken > 0)
				m.water.drainInternal(taken, true);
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
		if(TickRetire.idle(this, isMaster() || (world.isRemote ? isPart(HEATER_PART) || isPart(SCREW_PART) : outlet)))
			return;
		if(world.isRemote)
		{
			TileReductionUnit m = getMaster();
			boolean working = m != null && m.clientState == STATE_RUNNING;
			if(isMaster())
			{
				bedSound.update(this, working || clientState == STATE_LIFTING);
				moveOnClient();
				immersiveatomic.client.ChimneyEffects.reduction(this, exhaust(working ? 1 : 0));
			}
			else if(isPart(HEATER_PART))
				heaterSound.update(this, working);
			else if(isPart(SCREW_PART))
				screwSound.update(this, working);
			return;
		}
		if(outlet && world.getTotalWorldTime() % (getPort() == ReductionUnitStructure.PORT_WATER ? 1 : 8) == 0)
			push();
		if(isMaster())
		{
			process();
			int now = hopperSignal();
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

	/** What the client is told of, all in one number; the drum's and the hoist's ticks go along but only a start or a stop is news. */
	private long clientKey()
	{
		int stage = hoist > 0 ? 3 : arrival >= ARRIVAL_TICKS ? 2 : arrival > 0 ? 1 : 0;
		return (long)(bed + 9) / 10 << 16 | (long)inventory.getStackInSlot(SLOT_HOPPER).getCount() << 9 | (inventory.getStackInSlot(SLOT_EMPTY).isEmpty() ? 0 : 1) << 8
				| stage << 6 | (moving ? 1 : 0) << 5 | (fed ? 1 : 0) << 4 | state;
	}

	void process()
	{
		int before = state;
		fed = energy.getEnergyStored() > 0;
		boolean enabled = signalled() == redstoneInverted, held = false;
		moveDrum(enabled && fed);
		if(!enabled)
		{
			state = STATE_DISABLED;
			energy.use(IDLE_ENERGY);
		}
		else if(amount(hydrogen, hydrogenBack()) <= 0)
		{
			state = STATE_NO_INPUT;
			energy.use(IDLE_ENERGY);
		}
		else if(bed < BED_TICKS)
		{
			held = energy.use(ENERGY);
			state = held ? STATE_LIFTING : STATE_NO_POWER;
			if(held)
				bed++;
		}
		else if(!canWork())        // it set the state; the bed stays up
			held = energy.use(HOLD_ENERGY);
		else if(energy.use(ENERGY))
		{
			held = true;
			state = STATE_RUNNING;
			cycle();
		}
		else
		{
			state = STATE_NO_POWER;
			held = energy.use(HOLD_ENERGY);
		}
		unheld = held ? 0 : unheld + 1;
		if(unheld > COAST_TICKS && bed > 0)
			bed = Math.max(0, bed - BED_FALL);
		if(state != before || held || bed > 0 || moving)
			markDirty();
	}

	static ItemStack powder()
	{
		return new ItemStack(IAContent.itemUraniumDioxide);
	}

	/** A cycle needs its yellowcake and hydrogen, and room for its powder and water. */
	boolean canWork()
	{
		if(inventory.getStackInSlot(SLOT_HOPPER).isEmpty() || amount(hydrogen, hydrogenBack()) < HYDROGEN_PER_CYCLE)
			state = STATE_NO_INPUT;
		else if(water.getCapacity() - water.getFluidAmount() < WATER_PER_CYCLE || !fits(SLOT_POWDER, powder()))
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
		ItemStack hopper = inventory.getStackInSlot(SLOT_HOPPER).copy();
		hopper.shrink(1);
		inventory.setStackInSlot(SLOT_HOPPER, hopper);
		take(HYDROGEN_PER_CYCLE, hydrogenBack(), hydrogen);      // what comes back first, or it would fill up
		water.fillInternal(new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, WATER_PER_CYCLE), true);
		add(SLOT_POWDER, powder());
		if(++cycles >= BLAST_CYCLES)
		{
			cycles = 0;
			blast();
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

	// ---------- the drums ----------
	/** The whole drum has to fit in the hopper, and the empty one beside the others. */
	boolean canUnload()
	{
		int in = ItemConcentrateDrum.contents(inventory.getStackInSlot(SLOT_DRUM));
		return in > 0 && fits(SLOT_HOPPER, new ItemStack(IAContent.itemYellowcake, in)) && fits(SLOT_EMPTY, ItemConcentrateDrum.withContents(0));
	}

	void moveDrum(boolean on)
	{
		moving = false;
		if(hoist == 0)
		{
			if(inventory.getStackInSlot(SLOT_DRUM).isEmpty())
				arrival = 0;
			else if(on && arrival < ARRIVAL_TICKS)
			{
				arrival++;
				moving = true;
			}
			else if(on && canUnload())
			{
				hoist = HOIST_START;
				moving = true;
				sound(HOIST_PART, IASounds.soundReductionShots[0]);
			}
			return;
		}
		if(!on)
			return;
		moving = true;
		switch(++hoist)
		{
			case HOIST_CLAMP:
				sound(HOIST_PART, IASounds.soundReductionShots[3]);
				break;
			case HOIST_RELEASE:
				sound(HOIST_PART, IASounds.soundReductionShots[7]);
				break;
			case HOIST_GRAB:
				inventory.setStackInSlot(SLOT_CRANE, inventory.getStackInSlot(SLOT_DRUM));
				inventory.setStackInSlot(SLOT_DRUM, ItemStack.EMPTY);
				sound(HOIST_PART, IASounds.soundReductionShots[1]);
				break;
			case HOIST_OVER:
			case HOIST_BACK:
				sound(HOIST_PART, IASounds.soundReductionShots[2]);
				break;
			case HOIST_POUR:
				add(SLOT_HOPPER, new ItemStack(IAContent.itemYellowcake, ItemConcentrateDrum.contents(inventory.getStackInSlot(SLOT_CRANE))));
				inventory.setStackInSlot(SLOT_CRANE, ItemConcentrateDrum.withContents(0));
				sound(HOIST_PART, IASounds.soundReductionShots[4]);
				break;
			case HOIST_DOWN:
				sound(HOIST_PART, IASounds.soundReductionShots[0]);
				break;
			case HOIST_UP:
				sound(HOIST_PART, IASounds.soundReductionShots[1]);
				break;
			case HOIST_PUSH:
				sound(HOIST_PART, IASounds.soundReductionShots[5]);
				break;
			case HOIST_PUT:
				add(SLOT_EMPTY, inventory.getStackInSlot(SLOT_CRANE));
				inventory.setStackInSlot(SLOT_CRANE, ItemStack.EMPTY);
				break;
			case HOIST_END:
				hoist = arrival = 0;
				break;
		}
	}

	BlockPos at(int[] part)
	{
		return layout().toWorld(getTriggerPos(), facing, mirrored, part[0], part[1], part[2]);
	}

	private void sound(int[] part, SoundEvent sound)
	{
		if(world != null && sound != null)
			world.playSound(null, at(part), sound, SoundCategory.BLOCKS, 1, 1);
	}

	/** The filter blown clean: a puff of air and a little dust down into its bin; nothing is spent. */
	private void blast()
	{
		sound(FILTER_PART, IASounds.soundReductionShots[6]);
		if(!(world instanceof WorldServer))
			return;
		BlockPos p = at(FILTER_PART);
		((WorldServer)world).spawnParticle(EnumParticleTypes.FALLING_DUST, p.getX() + .5, p.getY() - 1.1, p.getZ() + .5, 12, .32, .1, .32, 0,
				Block.getStateId(Blocks.CONCRETE_POWDER.getStateFromMeta(EnumDyeColor.GRAY.getMetadata())));
	}

	/** The comparator's: how full of yellowcake the hopper is. */
	int hopperSignal()
	{
		return ItemHandlerHelper.calcRedstoneFromInventory(new net.minecraftforge.items.wrapper.RangedWrapper(inventory, SLOT_HOPPER, SLOT_HOPPER + 1));
	}

	/** Client, master: the drum and the hoist go on by themselves between the server's news. */
	private void moveOnClient()
	{
		if(clientMoving)
			if(clientHoist > 0)
			{
				if(clientHoist < HOIST_END)
					clientHoist++;
			}
			else if(clientArrival > 0 && clientArrival < ARRIVAL_TICKS)
				clientArrival++;
		if(leaving > 0)
			leaving--;
		bedLast = bedShown;
		bedShown += MathHelper.clamp(clientBed - bedShown, -.03F, .015F);
		heapLast = heapShown;
		heapShown += MathHelper.clamp(clientHopper / 64F - heapShown, -.02F, .025F);
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		TileReductionUnit m = getPort() == ReductionUnitStructure.PORT_REDSTONE ? getMaster() : null;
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

	/** The items drop, the drum on the hoist too; fluids and energy are lost. */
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

	/** Hydrogen (with what the row gives back), water, energy. */
	public int[] guiValues()
	{
		return new int[]{Math.min(hydrogen.getCapacity(), amount(hydrogen, hydrogenBack())), water.getFluidAmount(), energy.getEnergyStored()};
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
		return isMaster() ? bedSound : isPart(HEATER_PART) ? heaterSound : isPart(SCREW_PART) ? screwSound : null;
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
			readTank(hydrogen, m.getCompoundTag("hydrogen"));
			readTank(water, m.getCompoundTag("water"));
			energy.set(m.getInteger("energy"));
			progress = m.getInteger("progress");
			state = m.getInteger("state");
			bed = m.getInteger("bed");
			cycles = m.getInteger("cycles");
			arrival = m.getInteger("arrival");
			hoist = m.getInteger("hoist");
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
			m.setTag("hydrogen", hydrogen.writeToNBT(new NBTTagCompound()));
			m.setTag("water", water.writeToNBT(new NBTTagCompound()));
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("progress", progress);
			m.setInteger("state", state);
			m.setInteger("bed", bed);
			m.setInteger("cycles", cycles);
			m.setInteger("arrival", arrival);
			m.setInteger("hoist", hoist);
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
		nbt.setByte("bed", (byte)bed);
		nbt.setByte("hopper", (byte)inventory.getStackInSlot(SLOT_HOPPER).getCount());
		nbt.setByte("arrival", (byte)arrival);
		nbt.setShort("hoist", (short)hoist);
		nbt.setBoolean("moving", moving);
		nbt.setBoolean("powered", fed);
		nbt.setBoolean("empties", !inventory.getStackInSlot(SLOT_EMPTY).isEmpty());
	}

	/** Our own count of the hoist's ticks stays unless it has drifted: a jump back would show. */
	static final int DRIFT = 8;

	void readClient(NBTTagCompound nbt, boolean loaded)
	{
		readPart(nbt);
		renderBox = null;
		if(!isMaster())
			return;
		clientState = nbt.getByte("state");
		clientBed = nbt.getByte("bed") / (float)BED_TICKS;
		clientHopper = nbt.getByte("hopper");
		clientMoving = nbt.getBoolean("moving");
		clientPowered = nbt.getBoolean("powered");
		int a = nbt.getByte("arrival"), h = nbt.getShort("hoist");
		boolean empties = nbt.getBoolean("empties"), done = clientHoist > 0 && h == 0;
		if(!loaded && !empties && (clientEmpties && clientHoist < HOIST_DOWN || done))
			leaving = LEAVING_TICKS;            // a pipe or a conveyor took the empty drum
		clientEmpties = empties;
		if(!clientMoving || (h > 0) != (clientHoist > 0) || Math.abs(h - clientHoist) > DRIFT)
			clientHoist = h;
		if(!clientMoving || (a > 0) != (clientArrival > 0) || Math.abs(a - clientArrival) > DRIFT)
			clientArrival = a;
		if(loaded)
		{
			bedShown = bedLast = clientBed;
			heapShown = heapLast = clientHopper / 64F;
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
			renderBox = new AxisAlignedBB(at(new int[]{ReductionUnitStructure.SHAPE.minDx, ReductionUnitStructure.SHAPE.minDy, ReductionUnitStructure.SHAPE.minDz}),
					at(new int[]{ReductionUnitStructure.SHAPE.maxDx, ReductionUnitStructure.SHAPE.maxDy, ReductionUnitStructure.SHAPE.maxDz})).grow(1);
		return renderBox;
	}
}
