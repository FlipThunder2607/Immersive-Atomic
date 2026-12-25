package immersiveatomic.common.multiblock;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.BlockIndustrialDryer;
import immersiveatomic.common.block.IndustrialDryerProcess;
import immersiveatomic.common.block.TileIndustrialDryer;
import net.minecraft.init.Bootstrap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;

import static immersiveatomic.common.multiblock.IndustrialDryerStructure.*;
import static immersiveatomic.common.multiblock.ReductionUnitTest.check;

/** The Industrial Dryer: its build as in the save, formed and taken apart in all 8 orientations, its ports and drums; then its process. */
public class IndustrialDryerTest
{
	static void structure()
	{
		String codes = "sSILHRGFpPXc";
		int[] counts = {31, 41, 61, 7, 6, 1, 4, 9, 9, 2, 9, 9};
		for(int i = 0; i < counts.length; i++)
			check(SHAPE.count(codes.charAt(i)) == counts[i], codes.charAt(i) + ": " + SHAPE.count(codes.charAt(i)));
		check(SHAPE.totalParts() == 189, "parts: " + SHAPE.totalParts());
		check(SHAPE.get(0, 0, 0) == TRIGGER && SHAPE.portAt(0, 0, 0) == PORT_REDSTONE, "trigger");
		check(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz) == 'X', "the master is in the chamber");
		for(int[] p : PORTS)
		{
			char c = SHAPE.get(p[0], p[1], p[2]);
			boolean belt = p[3] == PORT_BELT || p[3] == PORT_DRUM && p[1] == 0;
			check(belt == (c == 'c') && c != '.', "port " + p[3] + " on " + c);
			check(p[4] == 0 && p[5] == 0 || !SHAPE.isPart(p[0] + p[4], p[1], p[2] + p[5]), "port face blocked: " + p[3]);
		}
		for(int dz = SHAPE.minDz; dz <= SHAPE.maxDz; dz++)
			check(SHAPE.get(-2, 0, dz) == 'c', "the conveyor runs from end to end");
		check(!SHAPE.isPart(0, 3, 1), "nothing over the socket");
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		structure();
		ReductionUnitTest.blocks();
		IAContent.blockIndustrialDryer = new BlockIndustrialDryer();
		TileEntity.register("test_dryer", TileIndustrialDryer.class);
		IndustrialDryerProcess.content();
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirror : new boolean[]{false, true})
				ReductionUnitTest.forms(MultiblockIndustrialDryer.instance, facing, mirror, world -> IndustrialDryerProcess.ports(world, EnrichmentUnitTest.TRIGGER, facing, mirror));
		IndustrialDryerProcess.run();
		System.out.println("IndustrialDryerTest OK");
	}
}
