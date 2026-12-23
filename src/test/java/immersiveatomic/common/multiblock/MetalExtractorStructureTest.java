package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.MetalExtractorStructure.*;

/** Run by the metalExtractorStructureTest Gradle task (part of check). */
public class MetalExtractorStructureTest
{
	public static void main(String[] args)
	{
		expect(SHAPE.totalParts(), 129, "total parts");
		expect(SHAPE.count('S'), 40, "steel sheetmetal");
		expect(SHAPE.count('I'), 12, "iron sheetmetal");
		expect(SHAPE.count('P'), 2, "one pump, two halves");
		expect(SHAPE.get(-2, 0, 0), 'P', "pump at the right end (TileMetalExtractor.PUMP_D*)");
		expect(SHAPE.get(-2, 1, 0), 'P', "pump top half");
		expect(SHAPE.count('Q'), 8, "chemical engineering");
		expect(SHAPE.get(0, -1, -4), 'l', "deposit port on light engineering");
		expect(SHAPE.get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), 'S', "master in the base of the vat");
		expect(SHAPE.portAt(-3, -1, -6), PORT_EFFLUENT, "effluent port");
		expect(SHAPE.portAt(-3, -1, 0), PORT_DEPLETED, "depleted effluent port");
		expect(SHAPE.portAt(0, -1, -4), PORT_DEPOSIT, "deposit port");
		expect(SHAPE.portAt(-1, -1, -6), PORT_PLATES, "electrode port");
		expect(SHAPE.portAt(0, -1, -2), PORT_OIL, "insulating oil port");
		expect(SHAPE.portAt(-1, 2, 0), PORT_ENERGY, "energy port");
		expect(SHAPE.portAt(0, 0, 0), PORT_REDSTONE, "redstone port");
		expect(SHAPE.portAt(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), PORT_NONE, "master is not a port");
		for(int[] p : PORTS)
		{
			if(SHAPE.get(p[0], p[1], p[2]) == '.')
				throw new AssertionError("port on air at " + p[0] + "," + p[1] + "," + p[2]);
			// A port face must open to the outside of the structure
			if((p[4] != 0 || p[5] != 0) && SHAPE.isPart(p[0] + p[4], p[1], p[2] + p[5]))
				throw new AssertionError("port face blocked at " + p[0] + "," + p[1] + "," + p[2]);
		}
		expect(SHAPE.get(1, 0, 0), '.', "air east of trigger");
		expect(SHAPE.get(0, 0, 1), '.', "air south of trigger");

		for(int turns = 0; turns < 4; turns++)
			for(boolean mirror : new boolean[]{false, true})
				for(int dx = SHAPE.minDx; dx <= SHAPE.maxDx; dx++)
					for(int dz = SHAPE.minDz; dz <= SHAPE.maxDz; dz++)
					{
						int[] w = MachineStructure.rotate(dx, dz, turns, mirror);
						int[] back = MachineStructure.unrotate(w[0], w[1], turns, mirror);
						if(back[0] != dx || back[1] != dz)
							throw new AssertionError("rotate/unrotate mismatch turns=" + turns + " mirror=" + mirror + " dx=" + dx + " dz=" + dz);
					}

		System.out.println("MetalExtractorStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
