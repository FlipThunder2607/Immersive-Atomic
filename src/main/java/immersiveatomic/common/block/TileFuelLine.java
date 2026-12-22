package immersiveatomic.common.block;

import immersiveatomic.common.multiblock.FuelLineStructure;
import immersiveatomic.common.multiblock.MultiblockFuelLine;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

/**
 * One part of a formed fuel line machine (Reconversion Unit, Pellet Press, Sintering Furnace): which machine ({@link #kind}),
 * which template block it replaced and how the structure is turned. First version for testing (22/11/2026): the structure,
 * the model and the hit boxes only; the processing, the ports' work and the interface come later.
 */
public class TileFuelLine extends TileMachinePart
{
	/** Index into {@link FuelLineStructure#ALL}. */
	int kind;

	final Layout[] layouts = new Layout[FuelLineStructure.ALL.length];

	public TileFuelLine()
	{
	}

	public TileFuelLine(int kind)
	{
		this.kind = kind;
	}

	public void setKind(int kind)
	{
		this.kind = kind;
		markDirty();
	}

	public FuelLineStructure structure()
	{
		return FuelLineStructure.ALL[Math.max(0, Math.min(FuelLineStructure.ALL.length - 1, kind))];
	}

	@Override
	protected Layout layout()
	{
		int k = Math.max(0, Math.min(FuelLineStructure.ALL.length - 1, kind));
		if(layouts[k] == null)
		{
			FuelLineStructure s = FuelLineStructure.ALL[k];
			layouts[k] = new Layout()
			{
				@Override public char get(int dx, int dy, int dz) { return s.get(dx, dy, dz); }
				@Override public int portAt(int dx, int dy, int dz) { return s.portAt(dx, dy, dz); }
				@Override public int[] portFace(int dx, int dy, int dz) { return s.portFace(dx, dy, dz); }
				@Override public int[] rotate(int dx, int dz, int turns, boolean mirror) { return FuelLineStructure.rotate(dx, dz, turns, mirror); }
				@Override public int turns(EnumFacing facing) { return MultiblockFuelLine.turns(facing); }
				@Override public BlockPos toWorld(BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz) { return MultiblockFuelLine.toWorld(trigger, facing, mirror, dx, dy, dz); }
				@Override public ItemStack stackFor(char c) { return MultiblockFuelLine.stackFor(s, c); }
				@Override public int[] master() { return new int[]{FuelLineStructure.MASTER_DX, s.masterDy, FuelLineStructure.MASTER_DZ}; }
			};
		}
		return layouts[k];
	}

	public MultiblockFuelLine multiblock()
	{
		return MultiblockFuelLine.ALL[Math.max(0, Math.min(MultiblockFuelLine.ALL.length - 1, kind))];
	}

	@Override
	public String boundsName()
	{
		return structure().name;
	}

	/** The machines that hold something have their own tile. */
	@Override
	public void dropContents()
	{
	}

	// ---------- saving and syncing ----------
	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		kind = nbt.getInteger("kind");
		readPart(nbt);
		originalState = nbt.hasKey("originalState") ? Block.getStateById(nbt.getInteger("originalState")) : null;
		originalNbt = nbt.hasKey("originalNbt") ? nbt.getCompoundTag("originalNbt") : null;
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		nbt.setInteger("kind", kind);
		writePart(nbt);
		if(originalState != null)
			nbt.setInteger("originalState", Block.getStateId(originalState));
		if(originalNbt != null)
			nbt.setTag("originalNbt", originalNbt);
		return nbt;
	}

	@Override
	public NBTTagCompound getUpdateTag()
	{
		NBTTagCompound nbt = super.writeToNBT(new NBTTagCompound());
		nbt.setInteger("kind", kind);
		writePart(nbt);
		return nbt;
	}

	@Override
	public void handleUpdateTag(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		kind = nbt.getInteger("kind");
		readPart(nbt);
	}

	@Override
	public SPacketUpdateTileEntity getUpdatePacket()
	{
		NBTTagCompound nbt = new NBTTagCompound();
		nbt.setInteger("kind", kind);
		writePart(nbt);
		return new SPacketUpdateTileEntity(pos, 0, nbt);
	}

	@Override
	public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt)
	{
		int ox = dx, oy = dy, oz = dz, ok = kind;
		EnumFacing of = facing;
		boolean om = mirrored;
		NBTTagCompound nbt = pkt.getNbtCompound();
		kind = nbt.getInteger("kind");
		readPart(nbt);
		if(ox != dx || oy != dy || oz != dz || of != facing || om != mirrored || ok != kind)
			world.markBlockRangeForRenderUpdate(pos, pos);
	}

	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		return isMaster() ? new AxisAlignedBB(pos.add(-6, -2, -6), pos.add(7, 5, 7)) : super.getRenderBoundingBox();
	}
}
