package immersiveatomic.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import immersiveatomic.common.block.BlockChemicalProcessor;
import immersiveatomic.common.block.MachinePartBlock;
import immersiveatomic.common.block.TileChemicalProcessor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.property.IExtendedBlockState;

/** A machine that joins its neighbours: the sliced model, plus its left and right ends (OBJs of their own) where no other machine stands. */
public class JoinedMachineModel extends SlicedMachineModel
{
	final SlicedMachineModel left, right;

	public JoinedMachineModel(IBakedModel core, IBakedModel left, IBakedModel right, MachinePartBlock block, EnumFacing facing, boolean mirrored)
	{
		super(core, block, facing, mirrored);
		this.left = new SlicedMachineModel(left, block, facing, mirrored);
		this.right = new SlicedMachineModel(right, block, facing, mirrored);
	}

	@Override
	public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand)
	{
		List<BakedQuad> out = super.getQuads(state, side, rand);
		if(!(state instanceof IExtendedBlockState))
			return out;
		Integer joined = ((IExtendedBlockState)state).getValue(BlockChemicalProcessor.JOINED);
		int mask = joined == null ? 0 : joined;
		if((mask & TileChemicalProcessor.JOINED_LEFT) == 0)
			out = plus(out, left.getQuads(state, side, rand));
		if((mask & TileChemicalProcessor.JOINED_RIGHT) == 0)
			out = plus(out, right.getQuads(state, side, rand));
		return out;
	}

	/** The slices are cached: never added to. */
	static List<BakedQuad> plus(List<BakedQuad> a, List<BakedQuad> b)
	{
		if(b.isEmpty())
			return a;
		List<BakedQuad> all = new ArrayList<>(a.size() + b.size());
		all.addAll(a);
		all.addAll(b);
		return all;
	}
}
