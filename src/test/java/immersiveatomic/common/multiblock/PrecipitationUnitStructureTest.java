package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.PrecipitationUnitStructure.*;

/** Run by the precipitationUnitStructureTest Gradle task (part of check). */
public class PrecipitationUnitStructureTest
{
	public static void main(String[] args)
	{
		// Counts read from the dev world build (save Saa S, x401..405 y4..10 z1287..1295, 22/12/2026)
		expect(count('s'), 15, "steel scaffolding");
		expect(count('f'), 4, "steel fences");
		expect(count('l'), 13, "light engineering");
		expect(count('H'), 6, "heavy engineering");
		expect(count('R'), 1, "redstone engineering");
		expect(count('G'), 5, "generators");
		expect(count('r'), 6, "radiators");
		expect(count('P'), 2, "fluid pump halves (1 pump)");
		expect(count('p'), 5, "fluid pipes");
		expect(count('S'), 41, "steel sheetmetal");
		expect(count('I'), 34, "iron sheetmetal");
		expect(count('a'), 8, "iron sheetmetal slabs");
		expect(count('Q'), 5, "chemical engineering");
		expect(totalParts(), 145, "total parts");

		expect(get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(get(MASTER_DX, MASTER_DY, MASTER_DZ), 'Q', "master is the tank's core (chemical engineering)");
		expect(portAt(-2, -1, -7), PORT_SOLUTION, "solution port");
		expect(portFace(-2, -1, -7)[1], -1, "solution on the north face");
		expect(portAt(0, -1, -6), PORT_AGENT, "agent port");
		expect(portFace(0, -1, -6)[0], 1, "agent on the east face (back)");
		expect(portAt(0, -1, -3), PORT_EFFLUENT, "liquid port");
		expect(portFace(0, -1, -3)[0], 1, "liquid on the east face (back)");
		expect(portAt(-3, -1, 1), PORT_CONCENTRATE, "concentrate port");
		expect(portFace(-3, -1, 1)[1], 1, "concentrate on the south face");
		for(int[] e : new int[][]{{0, 1, 0}, {0, 2, 0}, {0, 0, 1}, {0, 1, 1}, {0, 2, 1}})
		{
			expect(portAt(e[0], e[1], e[2]), PORT_ENERGY, "energy port");
			expect(get(e[0], e[1], e[2]), 'H', "energy on heavy engineering");
		}
		expect(portAt(0, 0, 0), PORT_REDSTONE, "redstone port is the trigger");
		expect(portAt(MASTER_DX, MASTER_DY, MASTER_DZ), PORT_NONE, "master is not a port");
		expect(portAt(-4, 0, -6), PORT_NONE, "the control panel's heavy engineering takes no energy");
		// The parts that sound (TilePrecipitationUnit) must be there, or the machine is silent
		expect(get(-2, 5, -6), 'G', "agitator's motor");
		expect(get(0, 0, -1), 'P', "filtrate pump");
		expect(get(-2, 0, 0), 'l', "drum filter");
		// The pumps are two high: every pump half has its other half above or below
		for(int dy = MIN_DY; dy <= MAX_DY; dy++)
			for(int dz = MIN_DZ; dz <= MAX_DZ; dz++)
				for(int dx = MIN_DX; dx <= MAX_DX; dx++)
					if(get(dx, dy, dz) == 'P' && get(dx, dy - 1, dz) != 'P' && get(dx, dy + 1, dz) != 'P')
						throw new AssertionError("lone pump half at " + dx + "," + dy + "," + dz);
		for(int[] p : PORTS)
		{
			if(get(p[0], p[1], p[2]) == '.')
				throw new AssertionError("port on air at " + p[0] + "," + p[1] + "," + p[2]);
			// A port face must open to the outside of the structure
			if((p[4] != 0 || p[5] != 0) && isPart(p[0] + p[4], p[1], p[2] + p[5]))
				throw new AssertionError("port face blocked at " + p[0] + "," + p[1] + "," + p[2]);
		}
		// The trigger is on the outside (back, east face), so the hammer can reach it
		expect(get(1, 0, 0), '.', "air east of trigger");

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

		System.out.println("PrecipitationUnitStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
