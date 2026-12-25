package immersiveatomic.common.block;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.multiblock.EnrichmentUnitStructure;
import immersiveatomic.common.multiblock.MachineStructure;
import immersiveatomic.common.multiblock.MultiblockEnrichmentUnit;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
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

/**
 * One part of a formed Enrichment Unit: natural hexafluoride in, enriched and depleted hexafluoride out, one to four
 * centrifuge modules (22/12/2026). The modules decide which grades it can make and, past a grade's minimum, how much more
 * of it; the grade is picked in the interface.
 *
 * The centrifuges have weight: a minute to spin up at twice the working power, slower with less, gas or no gas; once up,
 * waiting takes an eighth of the working power, and without power (or stopped by redstone) they slow down in half a minute. They produce only at
 * full speed. A cycle ends in the grade it started with; the next grade waits for the enriched tank to run empty.
 */
public class TileEnrichmentUnit extends TileMachinePart implements ITickable, IHammerInteraction
{
	/** Per grade (3, 5, 20, 90 %): parts of natural hexafluoride for one of product, and what one module takes in a cycle. A grade needs its index + 1 modules. */
	static final int[] RATIO = {5, 9, 30, 100}, FEED_PER_MODULE = {500, 450, 1000, 2500};
	public static final int GRADES = RATIO.length;
	/** Speed: up in a minute at full power, down twice as fast. Under SPIN_UP_SHARE of the full power the drives strain and gain nothing. */
	public static final int SPIN_UP_TICKS = 1200, SPIN_DOWN_TICKS = 600;
	static final double SPIN_UP_SHARE = .9;
	/** Ticks without power before the speed drops: IE's wires do not deliver on every tick. */
	static final int COAST_TICKS = 20;
	/** Base numbers per module, scaled by the config (configure, called by MachineSettings). */
	static final int BASE_ENERGY = 1024, BASE_SPIN_UP_ENERGY = 2048, BASE_HOLD_ENERGY = 128, BASE_CYCLE_TICKS = 200, BASE_ENERGY_CAPACITY = 32000;
	public static int ENERGY = BASE_ENERGY, SPIN_UP_ENERGY = BASE_SPIN_UP_ENERGY, HOLD_ENERGY = BASE_HOLD_ENERGY, CYCLE_TICKS = BASE_CYCLE_TICKS,
			ENERGY_CAPACITY = BASE_ENERGY_CAPACITY, TANK_CAPACITY = 16000, PUSH_PER_TICK = 200, IDLE_ENERGY = 1;

	public static void configure(IAConfig.EnrichmentUnit c)
	{
		ENERGY = MachineSettings.energy(BASE_ENERGY, c.energyModifier);
		SPIN_UP_ENERGY = MachineSettings.energy(BASE_SPIN_UP_ENERGY, c.energyModifier);
		HOLD_ENERGY = MachineSettings.energy(BASE_HOLD_ENERGY, c.energyModifier);
		CYCLE_TICKS = MachineSettings.time(BASE_CYCLE_TICKS, c.timeModifier);
		ENERGY_CAPACITY = MachineSettings.capacity(c.energyCapacity, c.energyModifier);
		TANK_CAPACITY = c.tankCapacity;
		PUSH_PER_TICK = c.outputRate;
		IDLE_ENERGY = c.idleEnergy;
	}

	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5, STATE_SPINNING_UP = 6;
	/** The client hears of a change at most this often: short of power the state flickers. */
	static final int SYNC_TICKS = 5;
	/** The speed as the client gets it: in sixtieths, one packet a second while the centrifuges spin up. */
	static final int SPIN_STEPS = 60;

	// ---------- the grades ----------
	public static int feedFor(int grade, int modules)
	{
		return FEED_PER_MODULE[grade] * modules;
	}

	public static int productOf(int grade, int feed)
	{
		return feed / RATIO[grade];
	}

	public static Fluid fluidOf(int grade)
	{
		switch(grade)
		{
			case 0: return IAContent.fluidUF6Low;
			case 1: return IAContent.fluidUF6Medium;
			case 2: return IAContent.fluidUF6High;
			default: return IAContent.fluidUF6VeryHigh;
		}
	}

	/** The speed (0 to 1) after a tick of this much energy, of the most it can take. */
	static double spinUp(double spin, int energy, int full)
	{
		if(energy < Math.min(full, ENERGY_CAPACITY) * SPIN_UP_SHARE)
			return spin;
		return Math.min(1, spin + (double)energy / full / SPIN_UP_TICKS);
	}

	// ---------- the part ----------
	private int modules = 1;

	/** The biggest machine's: a part has the same place and port in every size. */
	@Override
	protected Layout layout()
	{
		return MultiblockEnrichmentUnit.of(EnrichmentUnitStructure.MAX_MODULES);
	}

	@Override
	public TileEnrichmentUnit getMaster()
	{
		return (TileEnrichmentUnit)master();
	}

	/** Every size's hit boxes are in the biggest one's file. */
	@Override
	public String boundsName()
	{
		return "enrichment_unit_4";
	}

	public int modules()
	{
		return modules;
	}

	/** This part's offset from the trigger. */
	public int[] offset()
	{
		return new int[]{dx, dy, dz};
	}

	/** Server: the machine's size, as it forms and as it grows (the new centrifuges join standing still). */
	public void setModules(int modules)
	{
		if(isMaster() && modules > this.modules)
			spin *= this.modules / (double)modules;
		this.modules = modules;
		renderBox = null;
		markDirty();
		IBlockState st = world.getBlockState(pos);
		world.notifyBlockUpdate(pos, st, st, 2);
	}

	// ---------- master only ----------
	final FluidTank feed = new FluidTank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && IAContent.isFluid(fluid.getFluid(), IAContent.fluidUF6);
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final FluidTank product = output(), tails = output();
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	/** The grade picked in the interface. */
	int grade, progress;
	/** The centrifuges' speed, 0 to 1. */
	double spin;
	int unpowered;
	int state = STATE_IDLE;
	/** Whether the drives had power this tick. */
	boolean driven;
	/** Whether there was any energy this tick: the lamps. */
	boolean fed;
	boolean redstoneInverted;
	int sent = -1;

	// ---------- client ----------
	public int clientState;
	public boolean clientPowered;
	public float clientSpin;
	/** Client: how hot the autoclave's heater looks (0 to 1), and when that was last drawn. */
	public float heat, heatAt;
	private AxisAlignedBB renderBox;

	/** The part that plays the sounds, where the pumps are. */
	static final int[] PUMP_PART = {2, 0, 1};

	public TileEnrichmentUnit()
	{
		feed.setCanDrain(false);
	}

	FluidTank output()
	{
		FluidTank t = new FluidTank(TANK_CAPACITY)
		{
			@Override
			protected void onContentsChanged()
			{
				markDirty();
			}
		};
		t.setCanFill(false);
		return t;
	}

	// ---------- ports ----------
	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		if(cap == CapabilityEnergy.ENERGY)          // the sockets on the cabinet's roof
			return port == EnrichmentUnitStructure.PORT_ENERGY && (side == null || side == EnumFacing.UP);
		return cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && isFluidPort(port) && (side == null || side == portWorldFace());
	}

	static boolean isFluidPort(int port)
	{
		return port == EnrichmentUnitStructure.PORT_FEED || port == EnrichmentUnitStructure.PORT_PRODUCT || port == EnrichmentUnitStructure.PORT_TAILS;
	}

	FluidTank portTank(int port)
	{
		return port == EnrichmentUnitStructure.PORT_FEED ? feed : port == EnrichmentUnitStructure.PORT_PRODUCT ? product : tails;
	}

	@Override
	public boolean hasCapability(Capability<?> cap, EnumFacing side)
	{
		return portServes(cap, side) && getMaster() != null || super.hasCapability(cap, side);
	}

	@Override
	public <T> T getCapability(Capability<T> cap, EnumFacing side)
	{
		TileEnrichmentUnit m = portServes(cap, side) ? getMaster() : null;
		if(m == null)
			return super.getCapability(cap, side);
		return cap == CapabilityEnergy.ENERGY ? CapabilityEnergy.ENERGY.cast(m.energy) : CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.portTank(getPort()));
	}

	/** The output ports push into what stands in front of them. */
	void push()
	{
		TileEnrichmentUnit m = getMaster();
		EnumFacing face = portWorldFace();
		FluidTank tank = m == null ? null : m.portTank(getPort());
		if(tank == null || face == null || tank.getFluidAmount() <= 0)
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		IFluidHandler target = out == null ? null : out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		int taken = target.fill(tank.drainInternal(PUSH_PER_TICK, false), true);
		if(taken > 0)
			tank.drainInternal(taken, true);
	}

	// ---------- each tick ----------
	/** The middle of a module's centrifuges (0: the first one's), in the world. */
	public BlockPos cascade(int module)
	{
		return MultiblockEnrichmentUnit.of(modules).toWorld(getTriggerPos(), facing, mirrored, 4, 1, 4 + EnrichmentUnitStructure.MODULE_LENGTH * module);
	}

	@Override
	public void update()
	{
		// parts with nothing to do on this side leave the tick list (TickRetire)
		int port = getPort();
		boolean outlet = port == EnrichmentUnitStructure.PORT_PRODUCT || port == EnrichmentUnitStructure.PORT_TAILS;
		boolean sounds = world.isRemote && isPart(PUMP_PART);
		if(TickRetire.idle(this, world.isRemote ? sounds : isMaster() || outlet))
			return;
		if(world.isRemote)
		{
			if(sounds)
				immersiveatomic.client.EnrichmentSound.tick(this);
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

	private int clientKey()
	{
		return (int)Math.round(spin * SPIN_STEPS) << 4 | state << 1 | (fed ? 1 : 0);
	}

	void process()
	{
		int before = state;
		driven = false;
		fed = energy.getEnergyStored() > 0;
		if(signalled() != redstoneInverted)
		{
			state = STATE_DISABLED;
			energy.use(IDLE_ENERGY);
		}
		else if(spin < 1)
		{
			int full = SPIN_UP_ENERGY * modules, got = Math.min(full, energy.getEnergyStored());
			double faster = spinUp(spin, got, full);
			driven = faster > spin;
			energy.use(got);          // also when it is too little: saved up, it would spin up in bursts on any wire
			spin = faster;
			state = driven ? STATE_SPINNING_UP : STATE_NO_POWER;
		}
		else if(!canWork())        // it set the state; the centrifuges keep their speed
			driven = energy.use(HOLD_ENERGY * modules);
		else if(energy.use(ENERGY * modules))
		{
			driven = true;
			state = STATE_RUNNING;
			cycle();
		}
		else
		{
			state = STATE_NO_POWER;
			driven = energy.use(HOLD_ENERGY * modules);
		}
		unpowered = driven ? 0 : unpowered + 1;
		if(unpowered > COAST_TICKS && spin > 0)
			spin = Math.max(0, spin - 1.0 / SPIN_DOWN_TICKS);
		if(state != before || driven || spin > 0)
			markDirty();
	}

	/** A cycle needs all its hexafluoride and room for all it gives; another grade waits for the enriched tank to run empty. */
	boolean canWork()
	{
		int in = feedFor(grade, modules), out = productOf(grade, in);
		if(feed.getFluidAmount() < in)
			state = STATE_NO_INPUT;
		else if(product.getFluid() != null && !IAContent.isFluid(product.getFluid().getFluid(), fluidOf(grade))
				|| product.getCapacity() - product.getFluidAmount() < out || tails.getCapacity() - tails.getFluidAmount() < in - out)
			state = STATE_OUTPUT_FULL;
		else
			return true;
		return false;
	}

	/** The hexafluoride stays in its tank until the cycle ends, then goes to the other two: nothing is held out of sight. */
	void cycle()
	{
		if(++progress < CYCLE_TICKS)
			return;
		int in = feedFor(grade, modules), out = productOf(grade, in);
		feed.drainInternal(in, true);
		product.fillInternal(new FluidStack(fluidOf(grade), out), true);
		tails.fillInternal(new FluidStack(IAContent.fluidUF6Depleted, in - out), true);
		progress = 0;
	}

	/** The interface's key: the next grade the modules allow; the cycle starts over. */
	public void nextGrade()
	{
		grade = (grade + 1) % modules;
		progress = 0;
		markDirty();
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		TileEnrichmentUnit m = getPort() == EnrichmentUnitStructure.PORT_REDSTONE ? getMaster() : null;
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

	/** It holds no items; fluids and energy are lost. */
	@Override
	public void dropContents()
	{
	}

	// ---------- for the interface ----------
	/** Feed, product, tails, energy, modules, the grade picked, the grade in the product tank, the speed in thousandths. */
	public int[] guiValues()
	{
		int held = 0;
		for(int g = 0; g < GRADES; g++)
			if(product.getFluid() != null && IAContent.isFluid(product.getFluid().getFluid(), fluidOf(g)))
				held = g;
		return new int[]{feed.getFluidAmount(), product.getFluidAmount(), tails.getFluidAmount(), energy.getEnergyStored(), modules, grade, held, (int)Math.round(spin * 1000)};
	}

	// ---------- saving and syncing ----------
	@Override
	void readPart(NBTTagCompound nbt)
	{
		super.readPart(nbt);
		modules = MathHelper.clamp(nbt.getInteger("modules"), 1, EnrichmentUnitStructure.MAX_MODULES);
		renderBox = null;
	}

	@Override
	void writePart(NBTTagCompound nbt)
	{
		super.writePart(nbt);
		nbt.setInteger("modules", modules);
	}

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
			readTank(feed, m.getCompoundTag("feed"));
			readTank(product, m.getCompoundTag("product"));
			readTank(tails, m.getCompoundTag("tails"));
			energy.set(m.getInteger("energy"));
			grade = MathHelper.clamp(m.getInteger("grade"), 0, modules - 1);
			progress = m.getInteger("progress");
			spin = m.getDouble("spin");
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
			m.setTag("feed", feed.writeToNBT(new NBTTagCompound()));
			m.setTag("product", product.writeToNBT(new NBTTagCompound()));
			m.setTag("tails", tails.writeToNBT(new NBTTagCompound()));
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("grade", grade);
			m.setInteger("progress", progress);
			m.setDouble("spin", spin);
			m.setInteger("state", state);
			m.setBoolean("redstoneInverted", redstoneInverted);
			nbt.setTag("machine", m);
		}
		return nbt;
	}

	void writeClient(NBTTagCompound nbt)
	{
		writePart(nbt);
		if(isMaster())
			nbt.setInteger("client", clientKey());
	}

	void readClient(NBTTagCompound nbt)
	{
		readPart(nbt);
		int key = nbt.getInteger("client");
		clientSpin = (key >> 4) / (float)SPIN_STEPS;
		clientState = key >> 1 & 7;
		clientPowered = (key & 1) != 0;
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
		redrawn(nbt);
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
		redrawn(pkt.getNbtCompound());
	}

	/** Growing sends hundreds of parts at once, some with their whole chunk: either way a part that changed is drawn again. */
	private void redrawn(NBTTagCompound nbt)
	{
		int ox = dx, oy = dy, oz = dz, size = modules;
		EnumFacing of = facing;
		boolean om = mirrored;
		readClient(nbt);
		if(world != null && (ox != dx || oy != dy || oz != dz || of != facing || om != mirrored || size != modules))
			world.markBlockRangeForRenderUpdate(pos, pos);
	}

	/** The master's box covers the whole machine, for its lamps. */
	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		if(!isMaster())
			return super.getRenderBoundingBox();
		if(renderBox == null)
		{
			MachineStructure s = EnrichmentUnitStructure.shape(modules);
			MultiblockEnrichmentUnit m = MultiblockEnrichmentUnit.of(modules);
			renderBox = new AxisAlignedBB(m.toWorld(getTriggerPos(), facing, mirrored, s.minDx, s.minDy, s.minDz),
					m.toWorld(getTriggerPos(), facing, mirrored, s.maxDx, s.maxDy, s.maxDz)).grow(1);
		}
		return renderBox;
	}
}
