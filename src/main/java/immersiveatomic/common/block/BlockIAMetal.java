package immersiveatomic.common.block;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;

/** A metal block, as IE's storage and sheet metal blocks (provisional hardness, IE's values). */
public class BlockIAMetal extends Block
{
	public BlockIAMetal(String name)
	{
		super(Material.IRON);
		setHardness(5f);
		setResistance(10f);
		setSoundType(SoundType.METAL);
		setHarvestLevel("pickaxe", 1);
		setRegistryName(ImmersiveAtomic.MODID, name);
		setTranslationKey(ImmersiveAtomic.MODID + "." + name);
		setCreativeTab(IAContent.TAB);
	}
}
