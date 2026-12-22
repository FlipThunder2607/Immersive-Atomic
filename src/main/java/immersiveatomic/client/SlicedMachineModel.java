package immersiveatomic.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;
import javax.vecmath.Matrix4f;

import org.apache.commons.lang3.tuple.Pair;

import immersiveatomic.common.block.MachinePartBlock;
import immersiveatomic.common.block.BlockFuelLine;
import net.minecraft.util.BlockRenderLayer;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.common.property.IExtendedBlockState;

/**
 * A formed machine's whole model (baked in the master block's space, already turned by the blockstate), cut into one
 * slice per block: a part gets the quads whose middle lies inside its own block, moved into its own space. Quads in a
 * block that is not part of the structure (a chimney above the roof) go to the master. A quad on a block's face counts
 * for the block behind it. Slices are cut once and kept.
 */
public class SlicedMachineModel implements IBakedModel
{
	final IBakedModel whole;
	final MachinePartBlock block;
	final EnumFacing facing;
	final boolean mirrored;
	final Map<Long, List<BakedQuad>> slices = new ConcurrentHashMap<>();
	/** Per side: the model's quads by the block they belong to, worked out once (a big machine has thousands of quads and a thousand blocks). */
	final Map<Integer, Map<BlockPos, List<BakedQuad>>> byCell = new ConcurrentHashMap<>();

	public SlicedMachineModel(IBakedModel whole, MachinePartBlock block, EnumFacing facing, boolean mirrored)
	{
		this.whole = whole;
		this.block = block;
		this.facing = facing;
		this.mirrored = mirrored;
	}

	@Override
	public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand)
	{
		if(!(state instanceof IExtendedBlockState))
			return Collections.emptyList();
		BlockPos offset = ((IExtendedBlockState)state).getValue(MachinePartBlock.OFFSET);
		if(offset == null)
			return Collections.emptyList();
		long key = offset.toLong() * 7 + (side == null ? 6 : side.ordinal());
		if(block instanceof BlockFuelLine && ((BlockFuelLine)block).hasGlass())
		{
			BlockRenderLayer layer = MinecraftForgeClient.getRenderLayer();
			int pass = layer == null ? 0 : layer == BlockRenderLayer.TRANSLUCENT ? 2 : 1;
			return slices.computeIfAbsent(key * 3 + pass, k -> {
				List<BakedQuad> all = slice(offset, side);
				if(pass == 0) return all;
				List<BakedQuad> filtered = new ArrayList<>();
				for(BakedQuad quad : all)
				{
					// Only the enclosure glass is translucent. Sorting the entire machine
					// in that pass lets nested tank shells overwrite their outer surfaces.
					boolean glass = quad.getSprite().getIconName().endsWith("_metal_decoration1_steel_scaffolding_open");
					if(glass == (pass == 2)) filtered.add(quad);
				}
				return filtered;
			});
		}
		return slices.computeIfAbsent(key, k -> slice(offset, side));
	}

	List<BakedQuad> slice(BlockPos offset, @Nullable EnumFacing side)
	{
		boolean master = offset.equals(BlockPos.ORIGIN);
		List<BakedQuad> out = new ArrayList<>();
		Map<BlockPos, List<BakedQuad>> cells = byCell.computeIfAbsent(side == null ? 6 : side.ordinal(), k -> group(side));
		for(BakedQuad q : cells.getOrDefault(offset, Collections.emptyList()))
			out.add(master ? q : moved(q, -offset.getX(), -offset.getY(), -offset.getZ()));
		if(master)
			for(Map.Entry<BlockPos, List<BakedQuad>> e : cells.entrySet())
				if(!e.getKey().equals(offset) && !block.isPartAt(facing, mirrored, e.getKey()))
					out.addAll(e.getValue());
		return out;
	}

	Map<BlockPos, List<BakedQuad>> group(@Nullable EnumFacing side)
	{
		// Forge's baked OBJ builds its quads on the first request, through instance fields (the sprite of the face at hand), and
		// the chunk builders ask from several threads: unguarded, faces came out with another's sprite or the whole atlas.
		// One lock for all: the variants of a machine (master or not, running or not) share the same parsed faces and vertices
		List<BakedQuad> quads;
		synchronized(SlicedMachineModel.class)
		{
			quads = whole.getQuads(null, side, 0);
		}
		Map<BlockPos, List<BakedQuad>> cells = new java.util.HashMap<>();
		for(BakedQuad q : quads)
			cells.computeIfAbsent(cell(q), k -> new ArrayList<>()).add(q);
		return cells;
	}

	static int positionOffset(VertexFormat format)
	{
		for(int i = 0; i < format.getElementCount(); i++)
			if(format.getElement(i).getUsage() == VertexFormatElement.EnumUsage.POSITION)
				return format.getOffset(i) / 4;
		return 0;
	}

	/** The block holding the quad's middle, nudged a hair behind the quad (a face on a block's side is that block's). */
	static BlockPos cell(BakedQuad q)
	{
		int[] data = q.getVertexData();
		VertexFormat format = q.getFormat();
		int stride = format.getIntegerSize(), pos = positionOffset(format);
		float x = 0, y = 0, z = 0;
		for(int v = 0; v < 4; v++)
		{
			x += Float.intBitsToFloat(data[v * stride + pos]);
			y += Float.intBitsToFloat(data[v * stride + pos + 1]);
			z += Float.intBitsToFloat(data[v * stride + pos + 2]);
		}
		EnumFacing f = q.getFace();
		float n = 0.01F;
		return new BlockPos(MathHelper.floor(x / 4 - f.getXOffset() * n), MathHelper.floor(y / 4 - f.getYOffset() * n), MathHelper.floor(z / 4 - f.getZOffset() * n));
	}

	static BakedQuad moved(BakedQuad q, float dx, float dy, float dz)
	{
		int[] data = q.getVertexData().clone();
		VertexFormat format = q.getFormat();
		int stride = format.getIntegerSize(), pos = positionOffset(format);
		for(int v = 0; v < 4; v++)
		{
			int i = v * stride + pos;
			data[i] = Float.floatToRawIntBits(Float.intBitsToFloat(data[i]) + dx);
			data[i + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(data[i + 1]) + dy);
			data[i + 2] = Float.floatToRawIntBits(Float.intBitsToFloat(data[i + 2]) + dz);
		}
		return new BakedQuad(data, q.getTintIndex(), q.getFace(), q.getSprite(), q.shouldApplyDiffuseLighting(), format);
	}

	@Override
	public boolean isAmbientOcclusion()
	{
		return whole.isAmbientOcclusion();
	}

	@Override
	public boolean isGui3d()
	{
		return whole.isGui3d();
	}

	@Override
	public boolean isBuiltInRenderer()
	{
		return false;
	}

	@Override
	public TextureAtlasSprite getParticleTexture()
	{
		return whole.getParticleTexture();
	}

	@Override
	@SuppressWarnings("deprecation")
	public ItemCameraTransforms getItemCameraTransforms()
	{
		return whole.getItemCameraTransforms();
	}

	@Override
	public ItemOverrideList getOverrides()
	{
		return whole.getOverrides();
	}

	@Override
	public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type)
	{
		return whole.handlePerspective(type);
	}
}
