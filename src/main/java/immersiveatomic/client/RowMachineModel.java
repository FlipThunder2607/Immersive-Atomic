package immersiveatomic.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import immersiveatomic.common.block.BlockRowMachine;
import immersiveatomic.common.block.MachinePartBlock;
import immersiveatomic.common.block.TileRowMachine;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.property.IExtendedBlockState;

/**
 * A machine of the conversion row: where its pipe rack goes on into the next machine, the plates that close the pipes are left out.
 * They are known by their place: 1 px thick on the end block's outer side, 6 px high round a pipe of 4, from 1 px to 7 px up.
 */
public class RowMachineModel extends SlicedMachineModel
{
	private static final float PX = 1 / 16F, HAIR = PX / 8, PIPE_LOW = 2 * PX, PIPE_TOP = 6 * PX;

	public RowMachineModel(IBakedModel whole, MachinePartBlock block, EnumFacing facing, boolean mirrored)
	{
		super(whole, block, facing, mirrored);
	}

	@Override
	public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand)
	{
		List<BakedQuad> all = super.getQuads(state, side, rand);
		Integer joined = state instanceof IExtendedBlockState && !all.isEmpty() ? ((IExtendedBlockState)state).getValue(BlockRowMachine.JOINED) : null;
		if(joined == null || joined == 0)
			return all;
		EnumFacing end = end(facing, mirrored, joined);
		List<BakedQuad> out = new ArrayList<>(all.size());
		for(BakedQuad q : all)
			if(!isPlate(q, end))
				out.add(q);
		return out;
	}

	/** The world's side of a machine's left or right: north for the left of one that faces north (the reference), turned with the machine; mirrored, the other way. */
	static EnumFacing end(EnumFacing facing, boolean mirrored, int joined)
	{
		EnumFacing end = EnumFacing.NORTH;
		for(int i = 0; i < RenderChemicalProcessor.turnDegrees(facing) / 90; i++)
			end = end.rotateY();
		return joined == TileRowMachine.JOINED_RIGHT != mirrored ? end.getOpposite() : end;
	}

	static boolean isPlate(BakedQuad q, EnumFacing end)
	{
		int[] data = q.getVertexData();
		int stride = q.getFormat().getIntegerSize(), pos = positionOffset(q.getFormat()), axis = end.getAxis() == EnumFacing.Axis.X ? 0 : 2;
		boolean positive = end.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE, wide = false;
		for(int v = 0; v < 4; v++)
		{
			float at = Float.intBitsToFloat(data[v * stride + pos + axis]), y = Float.intBitsToFloat(data[v * stride + pos + 1]);
			if((positive ? 1 - at : at) > PX + HAIR || y < PX - HAIR || y > PIPE_TOP + PX + HAIR)
				return false;
			wide |= y < PIPE_LOW - HAIR || y > PIPE_TOP + HAIR;
		}
		return wide;
	}
}
