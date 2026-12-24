package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.DeconversionUnitStructure.*;

/** Run by the deconversionUnitStructureTest Gradle task (part of check). */
public class DeconversionUnitStructureTest
{
	public static void main(String[] args)
	{
		expect(SHAPE.count('s'), 48, "steel scaffolding");
		expect(SHAPE.count('S'), 75, "steel sheetmetal");
		expect(SHAPE.count('N'), 62, "nickel sheetmetal");
		expect(SHAPE.count('A'), 103, "aluminium sheetmetal");
		expect(SHAPE.count('C'), 18, "copper sheetmetal");
		expect(SHAPE.count('T'), 33, "steel blocks");
		expect(SHAPE.count('f'), 29, "steel fences");
		expect(SHAPE.count('p'), 31, "fluid pipes");
		expect(SHAPE.count('G'), 2, "generators");
		expect(SHAPE.count('H'), 45, "heavy engineering");
		expect(SHAPE.count('L'), 7, "light engineering");
		expect(SHAPE.count('B'), 12, "reinforced chromite bricks");
		expect(SHAPE.count('R'), 1, "redstone engineering");
		expect(SHAPE.count('X'), 2, "radioactive handling");
		expect(SHAPE.count('Q'), 10, "chemical engineering");
		expect(SHAPE.count('b'), 13, "steel scaffolding slabs");
		expect(SHAPE.count('a'), 5, "air for the ladder");
		expect(SHAPE.totalParts(), 496, "total parts");

		expect(SHAPE.get(0, 0, 0), TRIGGER, "trigger at origin");
		port(-7, -1, -4, PORT_UF6, 'Q', 0, -1);
		port(0, -1, -3, PORT_STEAM, 'Q', 1, 0);
		port(-7, -1, 6, PORT_HF, 'Q', 0, 1);
		port(-5, -1, 6, PORT_OXIDE, 'X', 0, 1);
		port(0, 2, 1, PORT_ENERGY, 'H', 0, 0);
		port(0, 0, 0, PORT_REDSTONE, TRIGGER, 0, 0);
		expect(SHAPE.portAt(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), PORT_NONE, "master is not a port");
		for(int[] p : PORTS)
			if((p[4] != 0 || p[5] != 0) && SHAPE.isPart(p[0] + p[4], p[1], p[2] + p[5]))
				throw new AssertionError("port face blocked at " + p[0] + "," + p[1] + "," + p[2]);
		for(int dy = 0; dy <= 5; dy++)
			for(int dz = -2; dz <= -1; dz++)
				if(!SHAPE.isLadder(-7, dy, dz) || SHAPE.get(-7, dy, dz) != (dz == -1 ? 's' : dy == 5 ? 'b' : 'a'))
					throw new AssertionError("ladder at " + dy + "," + dz);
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

	static void port(int dx, int dy, int dz, int port, char block, int faceX, int faceZ)
	{
		String at = "port " + port;
		expect(SHAPE.portAt(dx, dy, dz), port, at);
		expect(SHAPE.get(dx, dy, dz), block, at + "'s block");
		expect(SHAPE.portFace(dx, dy, dz)[0], faceX, at + "'s face x");
		expect(SHAPE.portFace(dx, dy, dz)[1], faceZ, at + "'s face z");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
