package immersiveatomic.common.block;

import immersiveatomic.common.multiblock.ConversionUnitStructure;
import immersiveatomic.common.multiblock.EnrichmentUnit6Structure;
import immersiveatomic.common.multiblock.PrecipitationUnitStructure;
import immersiveatomic.common.multiblock.SulfuricAcidUnitStructure;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** What every machine's part shares: the block a broken part gives back, and how far the interfaces reach. */
public class MachinePartTest
{
	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}

	/** Blocks from the master to the farthest corner, rounded up. */
	static int farthest(int minX, int maxX, int x, int minY, int maxY, int y, int minZ, int maxZ, int z)
	{
		int dx = Math.max(x - minX, maxX - x), dy = Math.max(y - minY, maxY - y), dz = Math.max(z - minZ, maxZ - z);
		return (int)Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz));
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		ItemStack template = new ItemStack(Blocks.STONE);
		ItemStack s = TileMachinePart.originalStack(Blocks.PLANKS.getStateFromMeta(2), null, template);
		check(s.getItem() == new ItemStack(Blocks.PLANKS).getItem() && s.getMetadata() == 2 && s.getCount() == 1, "The saved block comes back, not the template's");
		NBTTagCompound slab = new NBTTagCompound();
		slab.setInteger("slabType", 2);
		check(TileMachinePart.originalStack(Blocks.PLANKS.getDefaultState(), slab, template).getCount() == 2, "A double slab is two");
		s = TileMachinePart.originalStack(null, null, template);
		check(s.getItem() == template.getItem() && s != template, "Nothing saved: a copy of the template's block");
		check(TileMachinePart.originalStack(null, null, ItemStack.EMPTY).isEmpty(), "No block at all");

		// The numbers the containers give to canUse
		check(farthest(ConversionUnitStructure.MIN_DX, ConversionUnitStructure.MAX_DX, ConversionUnitStructure.MASTER_DX, ConversionUnitStructure.MIN_DY, ConversionUnitStructure.MAX_DY,
				ConversionUnitStructure.MASTER_DY, ConversionUnitStructure.MIN_DZ, ConversionUnitStructure.MAX_DZ, ConversionUnitStructure.MASTER_DZ) <= 14, "Conversion Unit's reach");
		check(farthest(EnrichmentUnit6Structure.MIN_DX, EnrichmentUnit6Structure.MAX_DX, EnrichmentUnit6Structure.MASTER_DX, EnrichmentUnit6Structure.MIN_DY, EnrichmentUnit6Structure.MAX_DY,
				EnrichmentUnit6Structure.MASTER_DY, EnrichmentUnit6Structure.MIN_DZ, EnrichmentUnit6Structure.MAX_DZ, EnrichmentUnit6Structure.MASTER_DZ) <= 17, "Enrichment Unit's reach");
		check(farthest(SulfuricAcidUnitStructure.MIN_DX, SulfuricAcidUnitStructure.MAX_DX, SulfuricAcidUnitStructure.MASTER_DX, SulfuricAcidUnitStructure.MIN_DY, SulfuricAcidUnitStructure.MAX_DY,
				SulfuricAcidUnitStructure.MASTER_DY, SulfuricAcidUnitStructure.MIN_DZ, SulfuricAcidUnitStructure.MAX_DZ, SulfuricAcidUnitStructure.MASTER_DZ) <= 9, "Sulfuric Acid Unit's reach");
		check(farthest(PrecipitationUnitStructure.MIN_DX, PrecipitationUnitStructure.MAX_DX, PrecipitationUnitStructure.MASTER_DX, PrecipitationUnitStructure.MIN_DY, PrecipitationUnitStructure.MAX_DY,
				PrecipitationUnitStructure.MASTER_DY, PrecipitationUnitStructure.MIN_DZ, PrecipitationUnitStructure.MAX_DZ, PrecipitationUnitStructure.MASTER_DZ) <= 9, "Precipitation Unit's reach");
		System.out.println("MachinePartTest OK");
	}
}
