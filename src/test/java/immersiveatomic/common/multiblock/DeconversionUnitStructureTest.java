package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.DeconversionUnitStructure.*;

/** Run by the deconversionUnitStructureTest Gradle task (part of check). */
public class DeconversionUnitStructureTest
{
	public static void main(String[] args)
	{
		// Counts read from the dev world build ("Saa S", x388..392, y4..10, z1258..1266, 07/12/2026)
		expect(SHAPE.count('S'), 27, "steel sheetmetal");
		expect(SHAPE.count('I'), 4, "iron sheetmetal");
		expect(SHAPE.count('s'), 19, "steel scaffolding");
		expect(SHAPE.count('p'), 19, "fluid pipes");
		expect(SHAPE.count('L'), 9, "LV coils");
		expect(SHAPE.count('T'), 4, "steel blocks");
		expect(SHAPE.count('h'), 6, "furnace heaters");
		expect(SHAPE.count('l'), 7, "light engineering");
		expect(SHAPE.count('P'), 8, "lead sheetmetal");
		expect(SHAPE.count('q'), 8, "lead sheetmetal slabs");
		expect(SHAPE.count('H'), 13, "heavy engineering");
		expect(SHAPE.count('X'), 2, "radioactive handling");
		expect(SHAPE.count('f'), 4, "steel fences");
		expect(SHAPE.count('c'), 2, "copper sheetmetal slabs");
		expect(SHAPE.count('i'), 2, "iron sheetmetal slabs");
		expect(SHAPE.count('G'), 2, "generators");
		expect(SHAPE.count('b'), 1, "steel sheetmetal slabs");
		expect(SHAPE.count('t'), 0, "steel block slabs");
		expect(SHAPE.count('R'), 1, "redstone engineering");
		expect(SHAPE.count('Q'), 1, "chemical engineering");
		expect(SHAPE.count('B'), 17, "metal barrels");
		expect(SHAPE.count('C'), 0, "copper sheetmetal");
		expect(SHAPE.totalParts(), 156, "total parts");

		expect(SHAPE.get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), 'L', "master is a furnace coil");
		expect(SHAPE.portAt(-3, -1, -4), PORT_UF6, "depleted UF6 port");
		expect(SHAPE.get(-3, -1, -4), 'X', "UF6 on radioactive handling");
		expect(SHAPE.portFace(-3, -1, -4)[1], -1, "UF6 on the north face");
		expect(SHAPE.portAt(-1, -1, -4), PORT_STEAM, "steam port");
		expect(SHAPE.get(-1, -1, -4), 'l', "steam on light engineering");
		expect(SHAPE.portAt(-3, -1, 4), PORT_HF, "hydrofluoric acid port");
		expect(SHAPE.get(-3, -1, 4), 'Q', "HF on chemical engineering");
		expect(SHAPE.portFace(-3, -1, 4)[1], 1, "HF on the south face");
		expect(SHAPE.portAt(0, -1, 3), PORT_OXIDE, "oxide port");
		expect(SHAPE.get(0, -1, 3), 'X', "oxide on radioactive handling");
		expect(SHAPE.portFace(0, -1, 3)[0], 1, "oxide on the east (back) face");
		expect(SHAPE.portAt(0, 2, 1), PORT_ENERGY, "energy port");
		expect(SHAPE.get(0, 2, 1), 'H', "energy on the cabinet's top heavy engineering");
		expect(SHAPE.portAt(0, 0, 0), PORT_REDSTONE, "redstone port is the trigger");
		expect(SHAPE.portAt(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), PORT_NONE, "master is not a port");
		for(int[] p : PORTS)
		{
			if(SHAPE.get(p[0], p[1], p[2]) == '.')
				throw new AssertionError("port on air at " + p[0] + "," + p[1] + "," + p[2]);
			if((p[4] != 0 || p[5] != 0) && SHAPE.isPart(p[0] + p[4], p[1], p[2] + p[5]))
				throw new AssertionError("port face blocked at " + p[0] + "," + p[1] + "," + p[2]);
		}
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
		System.out.println("DeconversionUnitStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
