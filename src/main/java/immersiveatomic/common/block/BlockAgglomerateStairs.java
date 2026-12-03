package immersiveatomic.common.block;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.INContent;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;

/** Agglomerate brick stairs: vanilla stairs of the agglomerate bricks. */
public class BlockAgglomerateStairs extends BlockStairs
{
	public BlockAgglomerateStairs(IBlockState bricks)
	{
		super(bricks);
		setRegistryName(ImmersiveAtomic.MODID, "agglomerate_brick_stairs");
		setTranslationKey(ImmersiveAtomic.MODID + ".agglomerate_brick_stairs");
		setCreativeTab(INContent.TAB);
		useNeighborBrightness = true;
	}
}
