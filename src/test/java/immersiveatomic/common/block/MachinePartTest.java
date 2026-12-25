package immersiveatomic.common.block;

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
		MachineStructure e = EnrichmentUnitStructure.shape(EnrichmentUnitStructure.MAX_MODULES);
		check(farthest(e.minDx, e.maxDx, e.masterDx, e.minDy, e.maxDy, e.masterDy, e.minDz, e.maxDz, e.masterDz) <= immersiveatomic.common.gui.ContainerEnrichmentUnit.REACH, "Enrichment Unit's reach");
		immersiveatomic.common.multiblock.MachineStructure r = immersiveatomic.common.multiblock.ReductionUnitStructure.SHAPE;
		check(farthest(r.minDx, r.maxDx, r.masterDx, r.minDy, r.maxDy, r.masterDy, r.minDz, r.maxDz, r.masterDz) <= immersiveatomic.common.gui.ContainerReductionUnit.REACH, "Reduction Unit's reach");
		MachineStructure h = immersiveatomic.common.multiblock.HydrofluorinatorStructure.SHAPE;
		check(farthest(h.minDx, h.maxDx, h.masterDx, h.minDy, h.maxDy, h.masterDy, h.minDz, h.maxDz, h.masterDz) <= immersiveatomic.common.gui.ContainerHydrofluorinator.REACH, "Hydrofluorinator's reach");
		MachineStructure n = immersiveatomic.common.multiblock.NeutralizerStructure.SHAPE;
		check(farthest(n.minDx, n.maxDx, n.masterDx, n.minDy, n.maxDy, n.masterDy, n.minDz, n.maxDz, n.masterDz) <= immersiveatomic.common.gui.ContainerNeutralizer.REACH, "Neutralizer's reach");
		MachineStructure dc = immersiveatomic.common.multiblock.DownsCellStructure.SHAPE;
		check(farthest(dc.minDx, dc.maxDx, dc.masterDx, dc.minDy, dc.maxDy, dc.masterDy, dc.minDz, dc.maxDz, dc.masterDz) <= immersiveatomic.common.gui.ContainerDownsCell.REACH, "Downs Cell's reach");
		MachineStructure ds = immersiveatomic.common.multiblock.DistillerStructure.SHAPE;
		check(farthest(ds.minDx, ds.maxDx, ds.masterDx, ds.minDy, ds.maxDy, ds.masterDy, ds.minDz, ds.maxDz, ds.masterDz) <= immersiveatomic.common.gui.ContainerDistiller.REACH, "Distiller's reach");
		MachineStructure y = immersiveatomic.common.multiblock.IndustrialDryerStructure.SHAPE;
		check(farthest(y.minDx, y.maxDx, y.masterDx, y.minDy, y.maxDy, y.masterDy, y.minDz, y.maxDz, y.masterDz) <= immersiveatomic.common.gui.ContainerIndustrialDryer.REACH, "Industrial Dryer's reach");
		MachineStructure f = immersiveatomic.common.multiblock.FluorinationUnitStructure.SHAPE;
		check(farthest(f.minDx, f.maxDx, f.masterDx, f.minDy, f.maxDy, f.masterDy, f.minDz, f.maxDz, f.masterDz) <= immersiveatomic.common.gui.ContainerFluorinationUnit.REACH, "Fluorination Unit's reach");
		MachineStructure d = immersiveatomic.common.multiblock.DeconversionUnitStructure.SHAPE;
		check(farthest(d.minDx, d.maxDx, d.masterDx, d.minDy, d.maxDy, d.masterDy, d.minDz, d.maxDz, d.masterDz) <= immersiveatomic.common.gui.ContainerDeconversionUnit.REACH, "Deconversion Unit's reach");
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
