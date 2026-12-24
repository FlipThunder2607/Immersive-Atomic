package immersiveatomic.common.multiblock;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.BlockFluorinationUnit;
import immersiveatomic.common.block.BlockHydrofluorinator;
import immersiveatomic.common.block.FluorinationUnitProcess;
import immersiveatomic.common.block.HydrofluorinatorProcess;
import immersiveatomic.common.block.ReductionUnitProcess;
import immersiveatomic.common.block.TileFluorinationUnit;
import immersiveatomic.common.block.TileHydrofluorinator;
import net.minecraft.init.Bootstrap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

import static immersiveatomic.common.multiblock.FluorinationUnitStructure.*;
import static immersiveatomic.common.multiblock.ReductionUnitTest.check;

/** The Fluorination Unit: its build as in the save, formed and taken apart in all 8 orientations; the row of three and of two; its process (FluorinationUnitProcess). */
public class FluorinationUnitTest
{
	static void structure()
	{
		String codes = "SNfAspHGTbrQCXILRa";
		int[] counts = {96, 83, 78, 54, 46, 43, 26, 26, 17, 16, 12, 11, 8, 7, 3, 1, 1, 12};
		for(int i = 0; i < counts.length; i++)
			check(SHAPE.count(codes.charAt(i)) == counts[i], codes.charAt(i) + ": " + SHAPE.count(codes.charAt(i)));
		check(SHAPE.totalParts() - SHAPE.count('a') == 528, "parts: " + SHAPE.totalParts());
		check(SHAPE.get(0, 0, 0) == TRIGGER && SHAPE.portAt(0, 0, 0) == PORT_REDSTONE, "trigger");
		check(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz) == 'Q', "the master is in the flame reactor");
		for(int[] p : PORTS)
		{
			char c = SHAPE.get(p[0], p[1], p[2]);
			check(c == (p[3] == PORT_ENERGY ? 'H' : p[3] == PORT_REDSTONE ? 'R' : p[3] == PORT_OIL ? 'L' : p[3] == PORT_ACID || p[3] == PORT_HYDROGEN ? 'Q' : 'X'), "port " + p[3] + " on " + c);
			check(p[4] == 0 && p[5] == 0 || !SHAPE.isPart(p[0] + p[4], p[1], p[2] + p[5]), "port face blocked: " + p[3]);
			for(int[] q : PORTS)                 // the user's rule (23/12/2026): IE's pipes side by side join
				check(p == q || Math.abs(p[0] - q[0]) + Math.abs(p[1] - q[1]) + Math.abs(p[2] - q[2]) > 1, "ports " + p[3] + " and " + q[3] + " touch");
		}
		check(!SHAPE.isPart(0, 3, 1), "nothing over the socket");
		check(SHAPE.isPart(-7, 2, -3) && SHAPE.isPart(-4, 1, -3), "the sounds' parts (TileFluorinationUnit)");
		for(int dy = 0; dy <= 6; dy++)           // the model's ladder fills its own cells: who climbs stands in the ones before
			check(SHAPE.get(-8, dy, 2) == 'a' && SHAPE.isLadder(-8, dy, 2), "no room to climb at " + dy);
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
		IAContent.blockFluorinationUnit = new BlockFluorinationUnit();
		TileEntity.register("test_hydrofluorinator", TileHydrofluorinator.class);
		TileEntity.register("test_fluorination", TileFluorinationUnit.class);
		ReductionUnitProcess.content();
		HydrofluorinatorProcess.content();
		FluorinationUnitProcess.content();
		MachineMultiblock[] row = {MultiblockReductionUnit.instance, MultiblockHydrofluorinator.instance, MultiblockFluorinationUnit.instance};
		int[] at = {0, 10, 22};
		BlockPos trigger = EnrichmentUnitTest.TRIGGER;
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirror : new boolean[]{false, true})
			{
				ReductionUnitTest.forms(row[2], facing, mirror, world -> FluorinationUnitProcess.ports(world, PORTS, trigger, facing, mirror));
				for(int from = 0; from < 2; from++)
				{
					EnrichmentUnitTest.World world = new EnrichmentUnitTest.World();
					BlockPos[] triggers = new BlockPos[3];
					for(int i = from; i < 3; i++)
						ReductionUnitTest.build(row[i], world, triggers[i] = row[i].toWorld(trigger, facing, mirror, 0, 0, at[i]), facing, mirror);
					for(int i = 2; i >= from; i--)
						check(row[i].createStructure(world, triggers[i], EnumFacing.UP, new EnrichmentUnitTest.Player(world)), "forms in the row: " + i + ", " + facing + ", " + mirror);
					if(from == 0)
						FluorinationUnitProcess.row(world, world.tiles.values(), triggers, facing, mirror);
					else
						FluorinationUnitProcess.pair(world, triggers[1], triggers[2]);
				}
			}
		FluorinationUnitProcess.run();
		System.out.println("FluorinationUnitTest OK");
	}
}
