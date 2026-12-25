package immersiveatomic.common.block;

import java.util.Random;

import immersiveatomic.common.IARawMaterials;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;

/** Halite, or the crust of the sea floor: breaks into two salt (more with Fortune); Silk Touch gives the halite itself, which IE's Crusher makes into twice as much. */
public class BlockSaltOre extends BlockIAOre
{
	public BlockSaltOre(String name, Ground ground)
	{
		super(name, ground);
		setHarvestLevel(ground.tool, 0);
	}

	@Override
	public Item getItemDropped(IBlockState state, Random rand, int fortune)
	{
		return IARawMaterials.itemSalt;
	}

	@Override
	public int quantityDropped(Random random)
	{
		return 2;
	}

	@Override
	public int quantityDroppedWithBonus(int fortune, Random random)
	{
		// as vanilla's BlockOre: each level of Fortune may multiply the drop
		return quantityDropped(random) * Math.max(1, random.nextInt(fortune + 2));
	}
}
