package immersiveatomic.common.multiblock;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.BlockNeutralizer;
import immersiveatomic.common.block.NeutralizerProcess;
import immersiveatomic.common.block.TileNeutralizer;
import net.minecraft.init.Bootstrap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;

import static immersiveatomic.common.multiblock.NeutralizerStructure.*;
import static immersiveatomic.common.multiblock.ReductionUnitTest.check;

/** The Neutralizer: its build as in the save (which half each slab is in too), formed and taken apart in all 8 orientations; then its process. */
public class NeutralizerTest
{
	static void structure()
	{
		String codes = "sSNIAPpfLHGRQbt";
		int[] counts = {16, 27, 27, 17, 6, 4, 13, 8, 4, 6, 3, 1, 6, 5, 6};
		for(int i = 0; i < counts.length; i++)
			check(SHAPE.count(codes.charAt(i)) == counts[i], codes.charAt(i) + ": " + SHAPE.count(codes.charAt(i)));
		check(SHAPE.totalParts() == 149, "parts: " + SHAPE.totalParts());
		check(SHAPE.get(0, 0, 0) == TRIGGER && SHAPE.portAt(0, 0, 0) == PORT_REDSTONE, "trigger");
		check(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz) == 'Q', "the master is the core under the vat");
		for(int[] p : PORTS)
		{
			char c = SHAPE.get(p[0], p[1], p[2]);
			check(c == (p[3] == PORT_ENERGY ? 'H' : p[3] == PORT_REDSTONE ? 'R' : 'Q'), "port " + p[3] + " on " + c);
			check(p[4] == 0 && p[5] == 0 || !SHAPE.isPart(p[0] + p[4], p[1], p[2] + p[5]), "port face blocked: " + p[3]);
		}
		check(!SHAPE.isPart(0, 3, 1), "nothing over the socket");
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		structure();
		ReductionUnitTest.blocks();
		IAContent.blockNeutralizer = new BlockNeutralizer();
		TileEntity.register("test_neutralizer", TileNeutralizer.class);
		NeutralizerProcess.content();
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirror : new boolean[]{false, true})
				ReductionUnitTest.forms(MultiblockNeutralizer.instance, facing, mirror, world -> NeutralizerProcess.ports(world, EnrichmentUnitTest.TRIGGER, facing, mirror));
		NeutralizerProcess.run();
		System.out.println("NeutralizerTest OK");
	}
}
