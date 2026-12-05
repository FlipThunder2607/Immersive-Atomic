package immersiveatomic.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import immersiveatomic.common.block.ConduitWires;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.property.IExtendedBlockState;

/**
 * The conduit's tray (blockstates/conduit.json) with its wires baked in. The wires used to be drawn by a special
 * renderer every frame, for every conduit in sight; now they go into the chunk once, and are baked again only when a
 * wire is laid or taken out (TileConduit sends the change and the chunk is redrawn).
 */
final class ConduitBakedModel implements IBakedModel
{
	/** Baked wires by wiring, shared by every conduit wired the same way. Cleared on each resource reload (new models). */
	private static final Map<ConduitWires, List<BakedQuad>> WIRES = new ConcurrentHashMap<>();
	/** Enough for a big plant; past it the cache starts over rather than grow without end. */
	private static final int MAX_CACHED = 4096;

	private final IBakedModel tray;

	ConduitBakedModel(IBakedModel tray)
	{
		this.tray = tray;
	}

	static void clearCache()
	{
		WIRES.clear();
	}

	@Override
	public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand)
	{
		List<BakedQuad> quads = tray.getQuads(state, side, rand);
		if(side != null || !(state instanceof IExtendedBlockState))
			return quads;
		ConduitWires wires = ((IExtendedBlockState)state).getValue(ConduitWires.PROPERTY);
		if(wires == null || wires.isEmpty())
			return quads;
		List<BakedQuad> baked = WIRES.get(wires);
		if(baked == null)
		{
			if(WIRES.size() >= MAX_CACHED)
				WIRES.clear();
			baked = ConduitWireGeometry.bake(wires);
			WIRES.put(wires, baked);
		}
		List<BakedQuad> all = new ArrayList<>(quads.size() + baked.size());
		all.addAll(quads);
		all.addAll(baked);
		return all;
	}

	@Override
	public boolean isAmbientOcclusion()
	{
		return tray.isAmbientOcclusion();
	}

	@Override
	public boolean isGui3d()
	{
		return tray.isGui3d();
	}

	@Override
	public boolean isBuiltInRenderer()
	{
		return false;
	}

	@Override
	public TextureAtlasSprite getParticleTexture()
	{
		return tray.getParticleTexture();
	}

	@SuppressWarnings("deprecation")
	@Override
	public ItemCameraTransforms getItemCameraTransforms()
	{
		return tray.getItemCameraTransforms();
	}

	@Override
	public ItemOverrideList getOverrides()
	{
		return tray.getOverrides();
	}
}
