package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.MetalExtractorStructure.*;

/** Run by the metalExtractorStructureTest Gradle task (part of check). */
public class MetalExtractorStructureTest
{
	public static void main(String[] args)
	{
		expect(totalParts(), 123, "total parts");
		expect(count('S'), 40, "steel sheetmetal");
		expect(count('I'), 12, "iron sheetmetal");
		expect(count('P'), 2, "one pump, two halves");
		expect(get(-2, 0, 0), 'P', "pump at the right end (TileMetalExtractor.PUMP_D*)");
		expect(get(-2, 1, 0), 'P', "pump top half");
		expect(count('Q'), 2, "chemical engineering");
		expect(get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(get(MASTER_DX, MASTER_DY, MASTER_DZ), 'S', "master in the base of the vat");
		expect(portAt(-3, -1, -6), PORT_EFFLUENT, "effluent port");
		expect(portAt(-3, -1, 0), PORT_DEPLETED, "depleted effluent port");
		expect(portAt(0, -1, -4), PORT_DEPOSIT, "deposit port");
		expect(portAt(-1, -1, -6), PORT_PLATES, "electrode port");
		expect(portAt(0, -1, -2), PORT_OIL, "insulating oil port");
		expect(portAt(-1, 2, 0), PORT_ENERGY, "energy port");
		expect(portAt(0, 0, 0), PORT_REDSTONE, "redstone port");
		expect(portAt(MASTER_DX, MASTER_DY, MASTER_DZ), PORT_NONE, "master is not a port");
		for(int[] p : PORTS)
		{
			if(get(p[0], p[1], p[2]) == '.')
				throw new AssertionError("port on air at " + p[0] + "," + p[1] + "," + p[2]);
			// A port face must open to the outside of the structure
			if((p[4] != 0 || p[5] != 0) && isPart(p[0] + p[4], p[1], p[2] + p[5]))
				throw new AssertionError("port face blocked at " + p[0] + "," + p[1] + "," + p[2]);
		}
		expect(get(1, 0, 0), '.', "air east of trigger");
		expect(get(0, 0, 1), '.', "air south of trigger");

		for(int turns = 0; turns < 4; turns++)
			for(boolean mirror : new boolean[]{false, true})
				for(int dx = MIN_DX; dx <= MAX_DX; dx++)
					for(int dz = MIN_DZ; dz <= MAX_DZ; dz++)
					{
						int[] w = rotate(dx, dz, turns, mirror);
						int[] back = unrotate(w[0], w[1], turns, mirror);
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
