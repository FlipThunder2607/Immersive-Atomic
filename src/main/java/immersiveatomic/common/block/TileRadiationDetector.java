package immersiveatomic.common.block;

import javax.annotation.Nullable;

import immersiveatomic.common.item.ItemRadiationDetector;
import immersiveatomic.common.radiation.Dose;
import immersiveatomic.common.radiation.Radiation;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** The placed detector: the server measures for the redstone, each client for the needle and the clicks. */
public class TileRadiationDetector extends TileEntity implements ITickable
{
	private int scale;
	private int signal;
	/** R per minute, measured twice a second; -1 until the first time. */
	public double rate = -1;
	/** Client. */
	public final Dose.Needle needle = new Dose.Needle();

	public int getScale()
	{
		return scale;
	}

	public void setScale(int scale)
	{
		if(scale == this.scale)
			return;
		this.scale = scale;
		markDirty();
		IBlockState state = world.getBlockState(pos);
		world.notifyBlockUpdate(pos, state, state, 2);
	}

	public int getSignal()
	{
		return signal;
	}

	@Override
	public void update()
	{
		if(rate < 0 || (world.getTotalWorldTime() + pos.hashCode()) % 10 == 0)
			rate = Radiation.at(world, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
		double reading = rate / ItemRadiationDetector.SCALES[scale];
		if(world.isRemote)
		{
			needle.tick(reading, world.rand);
			immersiveatomic.client.GeigerSounds.placed(this);
			return;
		}
		int now = MathHelper.clamp((int)(reading * 15 + 1e-6), 0, 15);
		if(now != signal)
		{
			signal = now;
			world.notifyNeighborsOfStateChange(pos, getBlockType(), false);
		}
	}

	@Override
	public boolean shouldRefresh(World world, net.minecraft.util.math.BlockPos pos, IBlockState from, IBlockState to)
	{
		return from.getBlock() != to.getBlock();
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		scale = Math.floorMod(nbt.getInteger("scale"), ItemRadiationDetector.SCALES.length);
		signal = nbt.getInteger("signal");
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		nbt.setInteger("scale", scale);
		nbt.setInteger("signal", signal);
		return nbt;
	}

	@Override
	public NBTTagCompound getUpdateTag()
	{
		return writeToNBT(new NBTTagCompound());
	}

	@Override
	@Nullable
	public SPacketUpdateTileEntity getUpdatePacket()
	{
		return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
	}

	@Override
	public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet)
	{
		readFromNBT(packet.getNbtCompound());
	}

	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		return new AxisAlignedBB(pos);
	}
}
