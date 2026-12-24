package immersiveatomic.common.multiblock;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.BlockHydrofluorinator;
import immersiveatomic.common.block.HydrofluorinatorProcess;
import immersiveatomic.common.block.ReductionUnitProcess;
import immersiveatomic.common.block.TileHydrofluorinator;
import net.minecraft.init.Bootstrap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

import static immersiveatomic.common.multiblock.HydrofluorinatorStructure.*;
import static immersiveatomic.common.multiblock.ReductionUnitTest.check;

/** The Hydrofluorinator: its build as in the save, formed and taken apart in all 8 orientations, alone and beside the Reduction Unit; then its process. */
public class HydrofluorinatorTest
{
	static void structure()
	{
		String codes = "sSNATfpHQCXGbaR";
		int[] counts = {53, 94, 101, 34, 12, 142, 23, 18, 15, 56, 6, 3, 23, 11, 1};
		for(int i = 0; i < counts.length; i++)
			check(SHAPE.count(codes.charAt(i)) == counts[i], codes.charAt(i) + ": " + SHAPE.count(codes.charAt(i)));
		check(SHAPE.totalParts() - SHAPE.count('a') == 581, "parts: " + SHAPE.totalParts());
		check(SHAPE.get(0, 0, 0) == TRIGGER && SHAPE.portAt(0, 0, 0) == PORT_REDSTONE, "trigger");
		check(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz) == 'Q', "the master is the lower reactor's core");
		for(int[] p : PORTS)
		{
			char c = SHAPE.get(p[0], p[1], p[2]);
			check(c == (p[3] == PORT_ENERGY ? 'H' : p[3] == PORT_REDSTONE ? 'R' : p[3] == PORT_ACID || p[3] == PORT_DILUTE ? 'Q' : 'X'), "port " + p[3] + " on " + c);
			check(p[4] == 0 && p[5] == 0 || !SHAPE.isPart(p[0] + p[4], p[1], p[2] + p[5]), "port face blocked: " + p[3]);
		}
		check(!SHAPE.isPart(0, 3, 1), "nothing over the socket");
		for(int[] l : SHAPE.ladders)
			for(int dy = l[2]; dy <= l[3]; dy++)
				check(SHAPE.isPart(l[0], dy, l[1]), "a gap in the ladder at " + l[0] + ", " + dy + ", " + l[1]);
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		structure();
		ReductionUnitTest.blocks();
		IAContent.blockHydrofluorinator = new BlockHydrofluorinator();
		TileEntity.register("test_hydrofluorinator", TileHydrofluorinator.class);
		ReductionUnitProcess.content();
		HydrofluorinatorProcess.content();
		BlockPos trigger = EnrichmentUnitTest.TRIGGER;
		MultiblockHydrofluorinator m = MultiblockHydrofluorinator.instance;
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirror : new boolean[]{false, true})
			{
				ReductionUnitTest.forms(m, facing, mirror, world -> HydrofluorinatorProcess.ports(world, trigger, facing, mirror));
				// against the Reduction Unit's powder end, as in the save: 10 blocks on
				EnrichmentUnitTest.World world = new EnrichmentUnitTest.World();
				BlockPos beside = m.toWorld(trigger, facing, mirror, 0, 0, 10);
				ReductionUnitTest.build(MultiblockReductionUnit.instance, world, trigger, facing, mirror);
				ReductionUnitTest.build(m, world, beside, facing, mirror);
				check(MultiblockReductionUnit.instance.createStructure(world, trigger, EnumFacing.UP, new EnrichmentUnitTest.Player(world))
						&& m.createStructure(world, beside, EnumFacing.UP, new EnrichmentUnitTest.Player(world)), "both form: " + facing + ", " + mirror);
				HydrofluorinatorProcess.handOver(world, trigger, beside, facing, mirror);
			}
		HydrofluorinatorProcess.run();
		System.out.println("HydrofluorinatorTest OK");
	}
}
