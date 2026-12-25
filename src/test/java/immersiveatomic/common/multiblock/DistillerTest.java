package immersiveatomic.common.multiblock;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.BlockDistiller;
import immersiveatomic.common.block.DistillerProcess;
import immersiveatomic.common.block.TileDistiller;
import net.minecraft.init.Bootstrap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;

import static immersiveatomic.common.multiblock.DistillerStructure.*;
import static immersiveatomic.common.multiblock.ReductionUnitTest.check;

/** The Distiller: its build as in the save, formed and taken apart in all 8 orientations; then its process. */
public class DistillerTest
{
	static void structure()
	{
		String codes = "ACGHLNPRSps";
		int[] counts = {22, 18, 1, 7, 5, 18, 2, 1, 59, 26, 18};
		for(int i = 0; i < counts.length; i++)
			check(SHAPE.count(codes.charAt(i)) == counts[i], codes.charAt(i) + ": " + SHAPE.count(codes.charAt(i)));
		check(SHAPE.totalParts() == 177, "parts: " + SHAPE.totalParts());
		check(SHAPE.get(0, 0, 0) == TRIGGER && SHAPE.portAt(0, 0, 0) == PORT_REDSTONE, "trigger");
		check(SHAPE.isPart(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), "the master is the column's foot");
		for(int[] p : PORTS)
		{
			check(SHAPE.isPart(p[0], p[1], p[2]), "port " + p[3] + " on a part");
			check(p[4] == 0 && p[5] == 0 || !SHAPE.isPart(p[0] + p[4], p[1], p[2] + p[5]), "port face blocked: " + p[3]);
		}
		for(int[] p : DistillerProcess.SOUND_PARTS)
			check(SHAPE.isPart(p[0], p[1], p[2]), "a sound without its part");
		check(!SHAPE.isPart(0, 3, 1), "nothing over the socket");
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		structure();
		ReductionUnitTest.blocks();
		DistillerProcess.content();
		IAContent.blockDistiller = new BlockDistiller();
		TileEntity.register("test_distiller", TileDistiller.class);
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirror : new boolean[]{false, true})
				ReductionUnitTest.forms(MultiblockDistiller.instance, facing, mirror, world -> DistillerProcess.ports(world, EnrichmentUnitTest.TRIGGER, facing, mirror));
		DistillerProcess.run();
		System.out.println("DistillerTest OK");
	}
}
