package immersiveatomic.common.block;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.INContent;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;

/** Plaster brick stairs: vanilla stairs of the plaster bricks. */
public class BlockPlasterStairs extends BlockStairs
{
	public BlockPlasterStairs(IBlockState bricks)
	{
		super(bricks);
		setRegistryName(ImmersiveAtomic.MODID, "plaster_brick_stairs");
		setTranslationKey(ImmersiveAtomic.MODID + ".plaster_brick_stairs");
		setCreativeTab(INContent.TAB);
		useNeighborBrightness = true;
	}
}
