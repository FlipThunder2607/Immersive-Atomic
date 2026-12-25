package immersiveatomic.common.multiblock;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.BlockDownsCell;
import immersiveatomic.common.block.DownsCellProcess;
import immersiveatomic.common.block.TileDownsCell;
import net.minecraft.init.Bootstrap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;

import static immersiveatomic.common.multiblock.DownsCellStructure.*;
import static immersiveatomic.common.multiblock.ReductionUnitTest.check;

/** The Downs Cell: its build as in the save (which half each slab is in too), formed and taken apart in all 8 orientations; then its process. */
public class DownsCellTest
{
	static void structure()
	{
		String codes = "ACGHKLNPQRSbcfpst";
		int[] counts = {25, 48, 1, 17, 3, 1, 8, 2, 2, 1, 32, 15, 9, 16, 11, 18, 8};
		for(int i = 0; i < counts.length; i++)
			check(SHAPE.count(codes.charAt(i)) == counts[i], codes.charAt(i) + ": " + SHAPE.count(codes.charAt(i)));
		check(SHAPE.totalParts() == 217, "parts: " + SHAPE.totalParts());
		check(SHAPE.get(0, 0, 0) == TRIGGER && SHAPE.portAt(0, 0, 0) == PORT_REDSTONE, "trigger");
		check(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz) == 'c', "the master is the bottom of the vat");
		for(int[] p : PORTS)
		{
			check(SHAPE.isPart(p[0], p[1], p[2]), "port " + p[3] + " on a part");
			check(p[4] == 0 && p[5] == 0 || !SHAPE.isPart(p[0] + p[4], p[1], p[2] + p[5]), "port face blocked: " + p[3]);
		}
		for(int[] p : DownsCellProcess.SOUND_PARTS)
			check(SHAPE.isPart(p[0], p[1], p[2]), "a sound without its part");
		check(!SHAPE.isPart(0, 3, 1), "nothing over the socket");
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		structure();
		ReductionUnitTest.blocks();
		DownsCellProcess.content();
		IAContent.blockDownsCell = new BlockDownsCell();
		TileEntity.register("test_downs_cell", TileDownsCell.class);
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirror : new boolean[]{false, true})
				ReductionUnitTest.forms(MultiblockDownsCell.instance, facing, mirror, world -> DownsCellProcess.ports(world, EnrichmentUnitTest.TRIGGER, facing, mirror));
		DownsCellProcess.run();
		System.out.println("DownsCellTest OK");
	}
}
