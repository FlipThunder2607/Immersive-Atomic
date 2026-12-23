package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.ChemicalSeparatorStructure.*;

/** Run by the chemicalSeparatorStructureTest Gradle task (part of check). */
public class ChemicalSeparatorStructureTest
{
	public static void main(String[] args)
	{
		// Counts read from the dev world build (save "Saa S", x401..406, y4..8, z1265..1273, 23/12/2026)
		expect(SHAPE.count('s'), 17, "steel scaffolding");
		expect(SHAPE.count('l'), 2, "light engineering");
		expect(SHAPE.count('H'), 7, "heavy engineering");
		expect(SHAPE.count('R'), 1, "redstone engineering");
		expect(SHAPE.count('G'), 2, "generators");
		expect(SHAPE.count('S'), 52, "steel sheetmetal");
		expect(SHAPE.count('I'), 40, "iron sheetmetal");
		expect(SHAPE.count('i'), 20, "iron sheetmetal slabs");
		expect(SHAPE.count('T'), 1, "steel block");
		expect(SHAPE.count('B'), 2, "metal barrels");
		expect(SHAPE.count('P'), 4, "fluid pump halves");
		expect(SHAPE.count('p'), 12, "fluid pipes");
		expect(SHAPE.count('Q'), 5, "chemical engineering");
		expect(SHAPE.totalParts(), 165, "total parts");

		expect(SHAPE.get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), 'S', "master is the middle base sheetmetal");
		// Ports, as on the model
		expect(SHAPE.get(-1, -1, 0), 'Q', "crude solution input");
		expect(SHAPE.get(2, -1, 0), 'Q', "stripping solution input");
		expect(SHAPE.get(3, -1, 4), 'Q', "solvent input");
		expect(SHAPE.get(-1, -1, 8), 'Q', "effluent output");
		expect(SHAPE.get(2, -1, 8), 'Q', "purified solution output");
		expect(SHAPE.get(0, 2, 0), 'H', "energy, left top heavy engineering");
		expect(SHAPE.get(1, 2, 0), 'H', "energy, right top heavy engineering");
		expect(SHAPE.portAt(-1, -1, 0), PORT_CRUDE, "crude solution port");
		expect(SHAPE.portFace(-1, -1, 0)[1], -1, "crude solution on the north face");
		expect(SHAPE.portAt(2, -1, 0), PORT_STRIPPING, "stripping solution port");
		expect(SHAPE.portFace(2, -1, 0)[1], -1, "stripping solution on the north face");
		expect(SHAPE.portAt(3, -1, 4), PORT_SOLVENT, "solvent port");
		expect(SHAPE.portFace(3, -1, 4)[0], 1, "solvent on the east face");
		expect(SHAPE.portAt(-1, -1, 8), PORT_EFFLUENT, "effluent port");
		expect(SHAPE.portFace(-1, -1, 8)[1], 1, "effluent on the south face");
		expect(SHAPE.portAt(2, -1, 8), PORT_PURIFIED, "purified solution port");
		expect(SHAPE.portFace(2, -1, 8)[1], 1, "purified solution on the south face");
		expect(SHAPE.portAt(0, 2, 0), PORT_ENERGY, "energy port");
		expect(SHAPE.portAt(0, 0, 0), PORT_REDSTONE, "redstone port is the trigger");
		expect(SHAPE.portAt(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), PORT_NONE, "master is not a port");
		for(int[] p : PORTS)
		{
			if(SHAPE.get(p[0], p[1], p[2]) == '.')
				throw new AssertionError("port on air at " + p[0] + "," + p[1] + "," + p[2]);
			// A port face must open to the outside of the structure
			if((p[4] != 0 || p[5] != 0) && SHAPE.isPart(p[0] + p[4], p[1], p[2] + p[5]))
				throw new AssertionError("port face blocked at " + p[0] + "," + p[1] + "," + p[2]);
		}
		// The hammer face (north of the trigger) must be open, otherwise the build cannot be triggered from there
		expect(SHAPE.get(0, 0, -1), '.', "air north of trigger");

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

		System.out.println("ChemicalSeparatorStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
