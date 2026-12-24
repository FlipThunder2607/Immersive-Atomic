package immersiveatomic.common.block;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * A machine of the conversion row (23/12/2026): the Reduction Unit, the Hydrofluorinator and the Fluorination Unit, built against
 * each other in this order, left to right, facing the same way. Side by side the last two share their hydrofluoric acid, and with
 * all three the fluorine cells' hydrogen goes back to the reduction. A machine that is taken away, or whose chunk is not loaded,
 * is simply not there: each keeps its own tanks and works alone.
 */
public abstract class TileRowMachine extends TileMachinePart
{
	public static final int REDUCTION = 0, HYDROFLUORINATION = 1, FLUORINATION = 2;
	/** From one machine's trigger to the next one's, in the row's order. */
	static final int[] STEP = {10, 12};
	/** The height of the pipe rack's ends, where the pipes of two machines meet. */
	static final int RACK_DY = 7;
	static final int LOOK_EVERY = 20;
	/** Set on the block for its model: the rack goes on into a machine at the left, at the right. */
	public static final int JOINED_LEFT = 1, JOINED_RIGHT = 2;

	/** Master: the machines at the left and at the right as last seen, and when. */
	private final TileRowMachine[] beside = new TileRowMachine[2];
	private final long[] seen = {-LOOK_EVERY, -LOOK_EVERY};

	/** Its place in the row. */
	abstract int place();

	/** The trigger of the machine that would stand at this side (-1 left, 1 right), or null at the row's end. */
	private BlockPos triggerBeside(int side)
	{
		int step = Math.min(place(), place() + side);
		return step < 0 || step >= STEP.length ? null : layout().toWorld(getTriggerPos(), facing, mirrored, 0, 0, side * STEP[step]);
	}

	private boolean follows(TileEntity te, int side, BlockPos trigger)
	{
		if(!(te instanceof TileRowMachine) || te.isInvalid())
			return false;
		TileRowMachine m = (TileRowMachine)te;
		return m.place() == place() + side && m.facing == facing && m.mirrored == mirrored && m.getTriggerPos().equals(trigger);
	}

	/** The master of the next machine at this side; null when it is not there. Looked for once a second, checked at each use. Master only. */
	TileRowMachine beside(int side)
	{
		if(world == null)
			return null;
		int i = side < 0 ? 0 : 1;
		long now = world.getTotalWorldTime();
		if(now - seen[i] >= LOOK_EVERY || now < seen[i])
		{
			seen[i] = now;
			BlockPos trigger = triggerBeside(side);
			TileEntity te = trigger == null ? null : loadedTile(world, trigger);
			beside[i] = follows(te, side, trigger) ? (TileRowMachine)((TileRowMachine)te).getMaster() : null;
		}
		TileRowMachine m = beside[i];
		return m == null || m.isInvalid() || loadedTile(world, m.pos) != m ? null : m;
	}

	/** Any part, for its model: whether the rack's pipes end here against the next machine's. Read from the chunk builders' threads. */
	int joined(IBlockAccess from)
	{
		if(dy != RACK_DY)
			return 0;
		for(int side = -1; side <= 1; side += 2)
		{
			BlockPos trigger = triggerBeside(side), next = layout().toWorld(getTriggerPos(), facing, mirrored, dx, dy, dz + side);
			if(trigger != null && layout().get(dx, dy, dz + side) == immersiveatomic.common.multiblock.MachineStructure.AIR && follows(MachinePartBlock.existingTile(from, next), side, trigger))
				return side < 0 ? JOINED_LEFT : JOINED_RIGHT;
		}
		return 0;
	}

	/** Client, master: how much its chimney gives off (0 to 1), coming and going slowly. */
	float exhaust;

	float exhaust(float wanted)
	{
		return exhaust += MathHelper.clamp(wanted - exhaust, -.01F, .02F);
	}

	/** Client: a point of the Blockbench model (16 to the block, front -Z, X to the left end) in the world, and a direction. The Reduction and the Fluorination Unit: the Hydrofluorinator's trigger stands elsewhere. */
	public Vec3d modelPoint(double x, double y, double z)
	{
		BlockPos t = getTriggerPos();             // its middle is the model's 16, 24, 64
		return modelDirection(x - 16, y - 24, z - 64).add(t.getX() + .5, t.getY() + .5, t.getZ() + .5);
	}

	public Vec3d modelDirection(double x, double y, double z)
	{
		int turns = layout().turns(facing);
		int[] ex = layout().rotate(1, 0, turns, mirrored), ez = layout().rotate(0, 1, turns, mirrored);
		double u = z / 16, v = -x / 16;
		return new Vec3d(ex[0] * u + ez[0] * v, y / 16, ex[1] * u + ez[1] * v);
	}

	// ---------- a fluid held in two tanks (the other one may be null) ----------
	static int amount(FluidTank own, FluidTank other)
	{
		return own.getFluidAmount() + (other == null ? 0 : other.getFluidAmount());
	}

	/** Takes the fluid from the first tank and what is missing from the second. */
	static void take(int amount, FluidTank first, FluidTank second)
	{
		FluidStack got = first == null ? null : first.drainInternal(amount, true);
		int left = amount - (got == null ? 0 : got.amount);
		if(left > 0 && second != null)
			second.drainInternal(left, true);
	}

	/** Shares a fluid between two tanks by their sizes. */
	static void level(FluidTank a, FluidTank b)
	{
		int target = (int)((long)amount(a, b) * a.getCapacity() / (a.getCapacity() + (long)b.getCapacity())), move = a.getFluidAmount() - target;
		if(Math.abs(move) < 2)
			return;
		FluidTank from = move > 0 ? a : b, to = move > 0 ? b : a;
		FluidStack some = from.drainInternal(Math.abs(move), false);
		if(some != null)
			from.drainInternal(to.fillInternal(some, true), true);
	}
}
