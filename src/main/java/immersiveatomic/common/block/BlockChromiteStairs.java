package immersiveatomic.common.block;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;

/** Chromite brick stairs: vanilla stairs of the chromite bricks. */
public class BlockChromiteStairs extends BlockStairs
{
	public BlockChromiteStairs(IBlockState bricks)
	{
		super(bricks);
		setRegistryName(ImmersiveAtomic.MODID, "chromite_brick_stairs");
		setTranslationKey(ImmersiveAtomic.MODID + ".chromite_brick_stairs");
		setCreativeTab(IAContent.TAB);
		useNeighborBrightness = true;
	}
}
