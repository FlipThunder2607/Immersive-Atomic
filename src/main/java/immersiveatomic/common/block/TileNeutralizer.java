package immersiveatomic.common.block;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.IASounds;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.multiblock.MultiblockNeutralizer;
import immersiveatomic.common.multiblock.NeutralizerStructure;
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
import net.minecraft.util.math.MathHelper;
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
 * One part of a formed Neutralizer (24/12/2026): a residue and quicklime in; sludge, or water and a solid, out.
 *
 * One residue at a time, whichever is in the tank (it takes another only once it is empty). What a cycle takes stays in the
 * slot and the tank until it ends; without power the cycle waits where it was.
 */
public class TileNeutralizer extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	/** Base numbers, scaled by the config (configure, called by MachineSettings). */
	static final int BASE_ENERGY = 32, BASE_CYCLE_TICKS = 100, BASE_ENERGY_CAPACITY = 16000;
	public static int ENERGY = BASE_ENERGY, CYCLE_TICKS = BASE_CYCLE_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY, TANK_CAPACITY = 16000, PUSH_PER_TICK = 100, IDLE_ENERGY = 1;

	public static void configure(IAConfig.CycleMachine c)
	{
		ENERGY = MachineSettings.energy(BASE_ENERGY, c.energyModifier);
		CYCLE_TICKS = MachineSettings.time(BASE_CYCLE_TICKS, c.timeModifier);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, c.energyModifier);
		TANK_CAPACITY = c.tankCapacity;
		PUSH_PER_TICK = c.outputRate;
		IDLE_ENERGY = c.idleEnergy;
	}

	// ---------- what it takes, and what each gives; every one with one quicklime ----------
	public static final int NONE = -1, EFFLUENT = 0, DEPLETED = 1, DILUTE_ACID = 2, SULFURIC_ACID = 3, CHLORINE = 4, RESIDUES = 5;
	public static final int RESIDUE_PER_CYCLE = 1000, SLUDGE_PER_CYCLE = 1000, WATER_PER_CYCLE = 750;

	public static Fluid residue(int kind)
	{
		switch(kind)
		{
			case EFFLUENT: return IAContent.fluidEffluent;
			case DEPLETED: return IAContent.fluidDepletedEffluent;
			case DILUTE_ACID: return IAContent.fluidDiluteHydrofluoricAcid;
			case SULFURIC_ACID: return IAContent.fluidSulfuricAcid;
			case CHLORINE: return IAPlantFluids.chlorine;
			default: return null;
		}
	}

	/** Compared by name: the fluid may be another mod's. */
	static int kindOf(FluidStack fluid)
	{
		if(fluid != null)
			for(int i = 0; i < RESIDUES; i++)
				if(residue(i).getName().equals(fluid.getFluid().getName()))
					return i;
		return NONE;
	}

	/** Null from the chlorine: a dry gas, the quicklime binds all of it. */
	public static FluidStack liquid(int kind)
	{
		if(kind == CHLORINE)
			return null;
		return kind == EFFLUENT || kind == DEPLETED ? new FluidStack(IAContent.fluidSludge, SLUDGE_PER_CYCLE) : new FluidStack(FluidRegistry.WATER, WATER_PER_CYCLE);
	}

	/** The solid the spiral takes out; none from the effluents, whose solids stay in the sludge. */
	public static ItemStack solid(int kind)
	{
		return kind == DILUTE_ACID ? new ItemStack(IAContent.itemFluoriteDust) : kind == SULFURIC_ACID ? new ItemStack(IAContent.itemGypsum)
				: kind == CHLORINE ? new ItemStack(IAContent.itemCalciumChloride) : ItemStack.EMPTY;
	}

	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5;
	public static final int SLOT_LIME = 0, SLOT_SOLID = 1, SLOTS = 2;
	/** The client hears of a change at most this often. */
	static final int SYNC_TICKS = 5;
	/** The vat looks full from this much residue on, and is told of in so many steps; the bin's heap grows up to so many solids. */
	static final int VAT_FULL = 4000, VAT_STEPS = 20, HEAP_FULL = 16;

	@Override
	protected Layout layout()
	{
		return MultiblockNeutralizer.instance;
	}

	@Override
	public TileNeutralizer getMaster()
	{
		return (TileNeutralizer)master();
	}

	@Override
	public String boundsName()
	{
		return "neutralizer";
	}

	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return slot == SLOT_LIME && stack.getItem() == IAContent.itemQuicklime;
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
	final FluidTank residue = new FluidTank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return kindOf(fluid) != NONE;
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final FluidTank liquid = new FluidTank(TANK_CAPACITY)
	{
		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	int progress, state = STATE_IDLE;
	/** Whether there was any energy this tick: the lamps. */
	boolean fed;
	boolean redstoneInverted;
	long sent = -1;

	// ---------- client ----------
	public int clientState;
	public boolean clientPowered, clientLime;
	/** What is in the vat (the last residue, once it is empty), and which solid is in the bin and on the spiral. */
	public int clientResidue = NONE, clientSolid = NONE;
	/** 0 to 1: how full the vat and the bin's heap are; the vat's as drawn, easing. */
	public float clientVat, clientHeap, shownVat, shownAt;
	/** The model's animation: its second, and how fast it runs (0 to 1, spinning up and down). */
	public float clock, speed;
	/** The animation's length in seconds: every moving part is back where it was. */
	public static final int CLOCK_SECONDS = 56;
	private AxisAlignedBB renderBox;

	/** Where the sounds play: the spiral's drive over the trough, the liquid's pump at the front (the paddles' in the master). */
	static final int[] SPIRAL_PART = {-2, 2, 0}, PUMP_PART = {-4, 0, -1};
	final LoopSound paddleSound = new LoopSound(() -> IASounds.soundNeutralizer[0][0], () -> IASounds.soundNeutralizer[0][1], () -> IASounds.soundNeutralizer[0][2], 50);
	final LoopSound spiralSound = new LoopSound(() -> IASounds.soundNeutralizer[1][0], () -> IASounds.soundNeutralizer[1][1], () -> IASounds.soundNeutralizer[1][2], 50);
	final LoopSound pumpSound = new LoopSound(() -> IASounds.soundNeutralizer[2][0], () -> IASounds.soundNeutralizer[2][1], () -> IASounds.soundNeutralizer[2][2], 50);

	public TileNeutralizer()
	{
		residue.setCanDrain(false);
		liquid.setCanFill(false);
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

	final ItemPort limePort = new ItemPort(SLOT_LIME, true), solidPort = new ItemPort(SLOT_SOLID, false);

	ItemPort itemPort(int port)
	{
		return port == NeutralizerStructure.PORT_LIME ? limePort : port == NeutralizerStructure.PORT_SOLID ? solidPort : null;
	}

	FluidTank portTank(int port)
	{
		return port == NeutralizerStructure.PORT_RESIDUE ? residue : port == NeutralizerStructure.PORT_LIQUID ? liquid : null;
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		if(cap == CapabilityEnergy.ENERGY)          // the socket on the cabinet's roof
			return port == NeutralizerStructure.PORT_ENERGY && (side == null || side == EnumFacing.UP);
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
		TileNeutralizer m = portServes(cap, side) ? getMaster() : null;
		if(m == null)
			return super.getCapability(cap, side);
		if(cap == CapabilityEnergy.ENERGY)
			return CapabilityEnergy.ENERGY.cast(m.energy);
		return cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(m.itemPort(getPort()))
				: CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.portTank(getPort()));
	}

	static boolean isOutlet(int port)
	{
		return port == NeutralizerStructure.PORT_LIQUID || port == NeutralizerStructure.PORT_SOLID;
	}

	/** The output ports push into what stands in front of them. */
	void push()
	{
		TileNeutralizer m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null)
			return;
		ItemPort items = m.itemPort(getPort());
		ItemStack one = items == null ? ItemStack.EMPTY : items.extractItem(0, 1, true);
		if(items == null ? m.liquid.getFluidAmount() <= 0 : one.isEmpty())
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null)
			return;
		if(items == null)
		{
			IFluidHandler target = out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
			int taken = target == null ? 0 : target.fill(m.liquid.drainInternal(PUSH_PER_TICK, false), true);
			if(taken > 0)
				m.liquid.drainInternal(taken, true);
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
		if(TickRetire.idle(this, isMaster() || (world.isRemote ? isPart(SPIRAL_PART) || isPart(PUMP_PART) : outlet)))
			return;
		if(world.isRemote)
		{
			TileNeutralizer m = getMaster();
			boolean working = m != null && m.clientState == STATE_RUNNING;
			if(isMaster())
			{
				paddleSound.update(this, working);
				speed = working ? Math.min(1, speed + .04F) : Math.max(0, speed - .04F);
				clock = (clock + speed / 20) % CLOCK_SECONDS;
			}
			else if(isPart(SPIRAL_PART))
				spiralSound.update(this, working);
			else if(isPart(PUMP_PART))
				pumpSound.update(this, working);
			return;
		}
		if(outlet && world.getTotalWorldTime() % (getPort() == NeutralizerStructure.PORT_LIQUID ? 1 : 8) == 0)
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

	private int vatStep()
	{
		return MathHelper.ceil(Math.min(VAT_FULL, residue.getFluidAmount()) * (float)VAT_STEPS / VAT_FULL);
	}

	/** Which residue the solid in the bin comes from. */
	private int solidKind()
	{
		ItemStack in = inventory.getStackInSlot(SLOT_SOLID);
		return in.isEmpty() ? NONE : in.getItem() == IAContent.itemGypsum ? SULFURIC_ACID : in.getItem() == IAContent.itemCalciumChloride ? CHLORINE : DILUTE_ACID;
	}

	private int heap()
	{
		return Math.min(HEAP_FULL, inventory.getStackInSlot(SLOT_SOLID).getCount());
	}

	private boolean hasLime()
	{
		return !inventory.getStackInSlot(SLOT_LIME).isEmpty();
	}

	/** What the client is told of, all in one number. */
	private long clientKey()
	{
		return (((((vatStep() * 8L + kindOf(residue.getFluid()) + 1) * 8 + solidKind() + 1) * 32 + heap()) * 2 + (hasLime() ? 1 : 0)) * 2 + (fed ? 1 : 0)) * 8 + state;
	}

	void process()
	{
		int before = state;
		fed = energy.getEnergyStored() > 0;
		boolean worked = false;
		if(signalled() != redstoneInverted)
			state = STATE_DISABLED;
		else if(canWork())
		{
			worked = energy.use(ENERGY);
			state = worked ? STATE_RUNNING : STATE_NO_POWER;
			if(worked)
				cycle();
		}
		if(!worked && state != STATE_NO_POWER)
			energy.use(IDLE_ENERGY);
		if(state != before || worked)
			markDirty();
	}

	/** A cycle needs its residue and lime, and room for its liquid and solid; it sets the state when it cannot. */
	boolean canWork()
	{
		int kind = kindOf(residue.getFluid());
		if(!hasLime())
			progress = 0;             // taken out half way: the next one starts anew
		if(!hasLime() || kind == NONE || residue.getFluidAmount() < RESIDUE_PER_CYCLE)
			state = STATE_NO_INPUT;
		else if(liquid(kind) != null && liquid.fillInternal(liquid(kind), false) < liquid(kind).amount || !fits(solid(kind)))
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
		int kind = kindOf(residue.getFluid());
		ItemStack lime = inventory.getStackInSlot(SLOT_LIME).copy();
		lime.shrink(1);
		inventory.setStackInSlot(SLOT_LIME, lime);
		residue.drainInternal(RESIDUE_PER_CYCLE, true);
		liquid.fillInternal(liquid(kind), true);
		ItemStack solid = solid(kind);
		if(!solid.isEmpty())
		{
			solid.grow(inventory.getStackInSlot(SLOT_SOLID).getCount());
			inventory.setStackInSlot(SLOT_SOLID, solid);
		}
	}

	boolean fits(ItemStack stack)
	{
		ItemStack in = inventory.getStackInSlot(SLOT_SOLID);
		return stack.isEmpty() || in.isEmpty() || ItemHandlerHelper.canItemStacksStack(in, stack) && in.getCount() + stack.getCount() <= in.getMaxStackSize();
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		TileNeutralizer m = getPort() == NeutralizerStructure.PORT_REDSTONE ? getMaster() : null;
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

	/** Which residue, how much; whether the liquid is sludge (or water), how much; energy. */
	public int[] guiValues()
	{
		FluidStack out = liquid.getFluid();
		return new int[]{kindOf(residue.getFluid()), residue.getFluidAmount(), out != null && out.getFluid() != FluidRegistry.WATER ? 1 : 0, liquid.getFluidAmount(), energy.getEnergyStored()};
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
		return isMaster() ? paddleSound : isPart(SPIRAL_PART) ? spiralSound : isPart(PUMP_PART) ? pumpSound : null;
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
			readTank(residue, m.getCompoundTag("residue"));
			readTank(liquid, m.getCompoundTag("liquid"));
			energy.set(m.getInteger("energy"));
			progress = m.getInteger("progress");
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
			m.setTag("residue", residue.writeToNBT(new NBTTagCompound()));
			m.setTag("liquid", liquid.writeToNBT(new NBTTagCompound()));
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("progress", progress);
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
		nbt.setByte("residue", (byte)kindOf(residue.getFluid()));
		nbt.setByte("vat", (byte)vatStep());
		nbt.setByte("solid", (byte)solidKind());
		nbt.setByte("heap", (byte)heap());
		nbt.setBoolean("lime", hasLime());
		nbt.setBoolean("powered", fed);
	}

	void readClient(NBTTagCompound nbt, boolean loaded)
	{
		readPart(nbt);
		renderBox = null;
		if(!isMaster())
			return;
		clientState = nbt.getByte("state");
		int kind = nbt.getByte("residue");
		if(kind != NONE)                                 // empty: the last one, as it goes down
			clientResidue = kind;
		clientVat = nbt.getByte("vat") / (float)VAT_STEPS;
		clientSolid = nbt.getByte("solid");
		clientHeap = nbt.getByte("heap") / (float)HEAP_FULL;
		clientLime = nbt.getBoolean("lime");
		clientPowered = nbt.getBoolean("powered");
		if(loaded)
			shownVat = clientVat;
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
			renderBox = new AxisAlignedBB(layout().toWorld(getTriggerPos(), facing, mirrored, NeutralizerStructure.SHAPE.minDx, NeutralizerStructure.SHAPE.minDy, NeutralizerStructure.SHAPE.minDz),
					layout().toWorld(getTriggerPos(), facing, mirrored, NeutralizerStructure.SHAPE.maxDx, NeutralizerStructure.SHAPE.maxDy, NeutralizerStructure.SHAPE.maxDz)).grow(1);
		return renderBox;
	}
}
