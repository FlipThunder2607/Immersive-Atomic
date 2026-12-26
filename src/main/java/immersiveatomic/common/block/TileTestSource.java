package immersiveatomic.common.block;

import javax.annotation.Nullable;

import immersiveatomic.common.IAConfig;
import immersiveatomic.common.radiation.IRadiationSource;
import immersiveatomic.common.radiation.Radiation;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.MathHelper;

/** {@link BlockTestSource}: it keeps which of the strengths is chosen. */
public class TileTestSource extends TileEntity implements IRadiationSource
{
	/** R per minute at one block. */
	public static final double[] STRENGTHS = {0, .01, .02, .03, .05, .07, .1, .2, .3, .5, .7, 1, 2, 3, 5, 7, 10, 15, 20, 30, 40, 50, 60, 70, 80, 100};
	private int chosen;

	public int getChosen()
	{
		return chosen;
	}

	public void choose(int index)
	{
		chosen = MathHelper.clamp(index, 0, STRENGTHS.length - 1);
		markDirty();
		IBlockState state = world.getBlockState(pos);
		world.notifyBlockUpdate(pos, state, state, 2);
	}

	@Override
	public double radiation()
	{
		return STRENGTHS[chosen];
	}

	/** Until it is down to 0.05 R per minute, the weakest source's at one block. */
	@Override
	public double radiationRange()
	{
		return MathHelper.clamp(Math.sqrt(radiation() / .05), 3, IAConfig.Radiation.MAX_RANGE);
	}

	@Override
	public void onLoad()
	{
		Radiation.add(this);
	}

	@Override
	public void invalidate()
	{
		super.invalidate();
		Radiation.remove(this);
	}

	@Override
	public void onChunkUnload()
	{
		Radiation.remove(this);
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		chosen = MathHelper.clamp(nbt.getInteger("strength"), 0, STRENGTHS.length - 1);
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		nbt.setInteger("strength", chosen);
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
}
