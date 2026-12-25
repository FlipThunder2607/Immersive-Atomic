package immersiveatomic.common.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * What every part of a formed machine shares (15/11/2026, the code review: the machines' tiles each had the same 120 lines):
 * where the part sits in the structure (its offset from the trigger, how the structure is turned and mirrored), the block it
 * replaced (given back when the machine comes apart), the master's position and tile, the world face of its port, and the
 * part's NBT. Each machine gives its structure through {@link Layout}, its Structure and Multiblock classes' static helpers;
 * a machine overrides whatever it does differently.
 */
public abstract class TileMachinePart extends TileEntity implements MachinePartTile
{
	/** The heat after a tick of heating, 1 being hot; the sum of the steps may fall a hair short. */
	static float hotter(float heat, int ticks)
	{
		float next = heat + 1F / ticks;
		return next > .9999F ? 1 : next;
	}

	/** A machine's structure, as the static helpers of its Structure and Multiblock classes give it. */
	public interface Layout
	{
		char get(int dx, int dy, int dz);

		int portAt(int dx, int dy, int dz);

		int[] portFace(int dx, int dy, int dz);

		int[] rotate(int dx, int dz, int turns, boolean mirror);

		int turns(EnumFacing facing);

		BlockPos toWorld(BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz);

		ItemStack stackFor(char c);

		/** The master's offset in the structure: {dx, dy, dz}. */
		int[] master();
	}

	int dx, dy, dz;
	EnumFacing facing = EnumFacing.NORTH;
	boolean mirrored;
	IBlockState originalState;
	NBTTagCompound originalNbt;

	protected abstract Layout layout();

	// ---------- shared by every machine, the ones with their own base class too ----------
	/**
	 * The block a part replaced, as an item. From what was saved when the machine was formed: the structure may have changed
	 * since then. The template's block only where nothing was saved (the client, very old parts).
	 */
	static ItemStack originalStack(IBlockState state, NBTTagCompound nbt, ItemStack template)
	{
		ItemStack s = state == null ? ItemStack.EMPTY : new ItemStack(state.getBlock(), 1, state.getBlock().damageDropped(state));
		if(s.isEmpty())
			return template.copy();
		if(nbt != null && nbt.getInteger("slabType") == 2)   // IE's double slab
			s.setCount(2);
		if(nbt != null && nbt.hasKey("conveyorBeltSubtype"))   // IE's conveyors are one block; the item names its type
		{
			NBTTagCompound type = new NBTTagCompound();
			type.setString("conveyorType", nbt.getString("conveyorBeltSubtype"));
			s.setTagCompound(type);
		}
		return s;
	}

	/** A saved tank, cut to the size the config gives it now: a tank over its size answers a pipe with a negative amount. */
	static void readTank(FluidTank tank, NBTTagCompound nbt)
	{
		tank.readFromNBT(nbt);
		if(tank.getFluidAmount() > tank.getCapacity())
			tank.getFluid().amount = tank.getCapacity();
	}

	/** The tile at pos, or null when its chunk is not loaded: World.getTileEntity would load it, and keep it loaded every tick. */
	static TileEntity loadedTile(World world, BlockPos pos)
	{
		return world.isBlockLoaded(pos) ? world.getTileEntity(pos) : null;
	}

	/** Whether a player may keep the machine's interface open; {@code farthest} = blocks from the master to the machine's farthest corner. */
	public static boolean canUse(TileEntity master, EntityPlayer player, int farthest)
	{
		int reach = farthest + 8;
		return !master.isInvalid() && loadedTile(master.getWorld(), master.getPos()) == master
				&& player.getDistanceSqToCenter(master.getPos()) <= reach * reach;
	}

	// ---------- the part ----------
	public void setPart(int dx, int dy, int dz, EnumFacing facing, boolean mirrored)
	{
		this.dx = dx;
		this.dy = dy;
		this.dz = dz;
		this.facing = facing;
		this.mirrored = mirrored;
		markDirty();
	}

	public void setOriginal(IBlockState state, NBTTagCompound nbt)
	{
		originalState = state;
		originalNbt = nbt;
		markDirty();
	}

	public IBlockState getOriginalState()
	{
		return originalState;
	}

	public NBTTagCompound getOriginalNbt()
	{
		return originalNbt;
	}

	public char getPartCode()
	{
		return layout().get(dx, dy, dz);
	}

	@Override
	public int getPort()
	{
		return layout().portAt(dx, dy, dz);
	}

	/** What a broken part drops: the block it replaced. */
	public ItemStack getOriginalStack()
	{
		return originalStack(originalState, originalNbt, layout().stackFor(getPartCode()));
	}

	public boolean isMaster()
	{
		int[] m = layout().master();
		return dx == m[0] && dy == m[1] && dz == m[2];
	}

	@Override
	public int[] fromMaster()
	{
		int[] m = layout().master();
		return new int[]{dx - m[0], dy - m[1], dz - m[2]};
	}

	@Override
	public EnumFacing getFacing()
	{
		return facing;
	}

	@Override
	public boolean isMirrored()
	{
		return mirrored;
	}

	/** World position of the trigger block this part was formed from (also the redstone port). */
	public BlockPos getTriggerPos()
	{
		int[] w = layout().rotate(dx, dz, layout().turns(facing), mirrored);
		return pos.add(-w[0], -dy, -w[1]);
	}

	/** Whether the redstone port (the trigger) gets a signal. */
	boolean signalled()
	{
		return world.isBlockPowered(getTriggerPos());
	}

	public BlockPos getMasterPos()
	{
		int[] m = layout().master();
		return layout().toWorld(getTriggerPos(), facing, mirrored, m[0], m[1], m[2]);
	}

	/** The master's tile (this one on the master), or null when it is not loaded or not a master of this machine. */
	protected TileMachinePart master()
	{
		if(isMaster())
			return this;
		if(world == null)
			return null;
		BlockPos m = getMasterPos();
		if(!world.isBlockLoaded(m))
			return null;
		TileEntity te = world.getTileEntity(m);
		return getClass().isInstance(te) && ((TileMachinePart)te).isMaster() ? (TileMachinePart)te : null;
	}

	/** A fluid container that is empty or already holds this fluid (compared by name: the fluid may be another mod's). */
	static boolean emptyOr(ItemStack stack, net.minecraftforge.fluids.Fluid fluid)
	{
		net.minecraftforge.fluids.FluidStack held = net.minecraftforge.fluids.FluidUtil.getFluidContained(stack);
		return net.minecraftforge.fluids.FluidUtil.getFluidHandler(stack) != null && (held == null || held.getFluid().getName().equals(fluid.getName()));
	}

	@Override
	@SideOnly(Side.CLIENT)
	public double getMaxRenderDistanceSquared()
	{
		return immersiveatomic.client.ViewDistance.machineSquared();
	}

	/** Only the master draws anything besides the block model: asked first, every frame, so the other parts cost nothing (their hit box and light were worked out each time). */
	@Override
	public boolean shouldRenderInPass(int pass)
	{
		return pass == 0 && isMaster();
	}

	/** The master, for the block (each machine narrows the type). */
	public TileMachinePart getMaster()
	{
		return master();
	}

	/** Master: how much of the batch under way is done, 0 to 1: the interface's arrow. */
	public float arrowDone()
	{
		return 0;
	}

	/** Drops what the machine holds, on the master, as it comes apart. */
	public abstract void dropContents();

	/** World face a port works on, or null when it works on every side. */
	EnumFacing portWorldFace()
	{
		int[] f = layout().portFace(dx, dy, dz);
		if(f == null || f[0] == 0 && f[1] == 0)
			return null;
		int[] w = layout().rotate(f[0], f[1], layout().turns(facing), mirrored);
		return EnumFacing.getFacingFromVector(w[0], 0, w[1]);
	}

	boolean isPart(int[] part)
	{
		return dx == part[0] && dy == part[1] && dz == part[2];
	}

	void readPart(NBTTagCompound nbt)
	{
		dx = nbt.getInteger("dx");
		dy = nbt.getInteger("dy");
		dz = nbt.getInteger("dz");
		facing = EnumFacing.byHorizontalIndex(nbt.getInteger("facing"));
		mirrored = nbt.getBoolean("mirrored");
	}

	void writePart(NBTTagCompound nbt)
	{
		nbt.setInteger("dx", dx);
		nbt.setInteger("dy", dy);
		nbt.setInteger("dz", dz);
		nbt.setInteger("facing", facing.getHorizontalIndex());
		nbt.setBoolean("mirrored", mirrored);
	}
}
