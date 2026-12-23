package immersiveatomic.common.block;

import immersiveatomic.common.multiblock.ConversionUnitStructure;
import immersiveatomic.common.multiblock.EnrichmentUnitStructure;
import immersiveatomic.common.multiblock.MachineStructure;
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
		NBTTagCompound conveyor = new NBTTagCompound();
		conveyor.setString("conveyorBeltSubtype", "immersiveengineering:vertical");
		check("immersiveengineering:vertical".equals(TileMachinePart.originalStack(Blocks.PLANKS.getDefaultState(), conveyor, template).getTagCompound().getString("conveyorType")), "A conveyor keeps its type");
		s = TileMachinePart.originalStack(null, null, template);
		check(s.getItem() == template.getItem() && s != template, "Nothing saved: a copy of the template's block");
		check(TileMachinePart.originalStack(null, null, ItemStack.EMPTY).isEmpty(), "No block at all");

		// The numbers the containers give to canUse
		check(farthest(ConversionUnitStructure.MIN_DX, ConversionUnitStructure.MAX_DX, ConversionUnitStructure.MASTER_DX, ConversionUnitStructure.MIN_DY, ConversionUnitStructure.MAX_DY,
				ConversionUnitStructure.MASTER_DY, ConversionUnitStructure.MIN_DZ, ConversionUnitStructure.MAX_DZ, ConversionUnitStructure.MASTER_DZ) <= 14, "Conversion Unit's reach");
		MachineStructure e = EnrichmentUnitStructure.shape(EnrichmentUnitStructure.MAX_MODULES);
		check(farthest(e.minDx, e.maxDx, e.masterDx, e.minDy, e.maxDy, e.masterDy, e.minDz, e.maxDz, e.masterDz) <= immersiveatomic.common.gui.ContainerEnrichmentUnit.REACH, "Enrichment Unit's reach");
		immersiveatomic.common.multiblock.MachineStructure r = immersiveatomic.common.multiblock.ReductionUnitStructure.SHAPE;
		check(farthest(r.minDx, r.maxDx, r.masterDx, r.minDy, r.maxDy, r.masterDy, r.minDz, r.maxDz, r.masterDz) <= immersiveatomic.common.gui.ContainerReductionUnit.REACH, "Reduction Unit's reach");
		check(farthest(SulfuricAcidUnitStructure.SHAPE.minDx, SulfuricAcidUnitStructure.SHAPE.maxDx, SulfuricAcidUnitStructure.SHAPE.masterDx, SulfuricAcidUnitStructure.SHAPE.minDy, SulfuricAcidUnitStructure.SHAPE.maxDy,
				SulfuricAcidUnitStructure.SHAPE.masterDy, SulfuricAcidUnitStructure.SHAPE.minDz, SulfuricAcidUnitStructure.SHAPE.maxDz, SulfuricAcidUnitStructure.SHAPE.masterDz) <= 9, "Sulfuric Acid Unit's reach");
		MachineStructure p = PrecipitationUnitStructure.SHAPE;
		check(farthest(p.minDx, p.maxDx, p.masterDx, p.minDy, p.maxDy, p.masterDy, p.minDz, p.maxDz, p.masterDz) <= 9, "Precipitation Unit's reach");
		// a tank saved fuller than the config allows now is cut to its size
		net.minecraftforge.fluids.FluidTank big = new net.minecraftforge.fluids.FluidTank(new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 16000), 16000);
		net.minecraftforge.fluids.FluidTank small = new net.minecraftforge.fluids.FluidTank(4000);
		TileMachinePart.readTank(small, big.writeToNBT(new NBTTagCompound()));
		if(small.getFluidAmount() != 4000 || small.fill(new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 100), true) != 0)
			throw new AssertionError("tank over its size: " + small.getFluidAmount());
		System.out.println("MachinePartTest OK");
	}
}
