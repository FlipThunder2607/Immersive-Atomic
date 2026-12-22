package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.FilterPressStructure.*;

/** Run by the filterPressStructureTest Gradle task (part of check). */
public class FilterPressStructureTest
{
	public static void main(String[] args)
	{
		// Counts read from the dev world build (save "Saa S", x401..405, y4..9, z1253..1261, 20/12/2026)
		expect(count('l'), 12, "light engineering");
		expect(count('s'), 14, "steel scaffolding");
		expect(count('H'), 6, "heavy engineering");
		expect(count('I'), 6, "iron sheetmetal");
		expect(count('a'), 16, "steel scaffolding slabs");
		expect(count('S'), 30, "steel sheetmetal");
		expect(count('T'), 6, "steel blocks");
		expect(count('C'), 7, "conveyor belts");
		expect(count('P'), 2, "fluid pump halves");
		expect(count('G'), 1, "generators");
		expect(count('F'), 46, "steel fences");
		expect(count('R'), 1, "redstone engineering");
		expect(count('Q'), 4, "chemical engineering");
		expect(count('p'), 12, "fluid pipes");
		expect(totalParts(), 163, "total parts");

		expect(get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(get(MASTER_DX, MASTER_DY, MASTER_DZ), 'S', "master is the base sheetmetal under the plates");
		expect(get(0, 0, -2), 'P', "pump at the back");
		expect(get(0, 1, -2), 'P', "pump top half");
		for(int dz = -6; dz <= 0; dz++)
			expect(get(-2, 0, dz), 'C', "conveyor under the plates");
		expect(get(-2, 1, -3), '.', "hollow over the conveyor (the plates)");
		// Ports, as on the model
		expect(get(-2, -1, -7), 'Q', "slurry input, chemical engineering at the pump end");
		expect(get(-3, -1, 1), 'Q', "crude solution output");
		expect(get(-1, -1, 1), 'Q', "residue output");
		expect(get(0, -1, 1), 'Q', "chemical effluent output, under the electrical panel");
		expect(get(-3, 4, -6), 'a', "carriage sound part (TileFilterPress.CART_SOUND_PART)");
		expect(get(-1, 4, -6), 'a', "jet sound part (TileFilterPress.JET_SOUND_PART)");
		expect(get(0, -1, -5), 'l', "wash water input");
		expect(get(0, -1, -3), 'l', "hydraulic input");
		expect(get(0, -1, -1), 'l', "cloth port");
		expect(get(0, 2, 0), 'H', "energy, top of the electrical panel");
		expect(get(0, 2, 1), 'H', "energy, top of the electrical panel");
		expect(portAt(-2, -1, -7), PORT_SLURRY, "slurry port");
		expect(portFace(-2, -1, -7)[1], -1, "slurry on the north face");
		expect(portAt(-3, -1, 1), PORT_SOLUTION, "solution port");
		expect(portFace(-3, -1, 1)[1], 1, "solution on the south face");
		expect(portAt(-1, -1, 1), PORT_RESIDUE, "residue port");
		expect(portFace(-1, -1, 1)[1], 1, "residue on the south face");
		expect(portAt(0, -1, -5), PORT_WASH, "wash water port");
		expect(portAt(0, -1, -3), PORT_HYDRAULIC, "hydraulic port");
		expect(portAt(0, -1, -1), PORT_FILTER, "cloth port");
		expect(portFace(0, -1, -1)[0], 1, "cloths on the east face");
		expect(portAt(0, -1, 1), PORT_EFFLUENT, "effluent port");
		expect(portFace(0, -1, 1)[0], 1, "effluent on the east face");
		expect(portAt(0, 0, 0), PORT_REDSTONE, "redstone port is the trigger");
		expect(portAt(MASTER_DX, MASTER_DY, MASTER_DZ), PORT_NONE, "master is not a port");
		for(int[] p : PORTS)
		{
			if(get(p[0], p[1], p[2]) == '.')
				throw new AssertionError("port on air at " + p[0] + "," + p[1] + "," + p[2]);
			// A port face must open to the outside of the structure
			if((p[4] != 0 || p[5] != 0) && isPart(p[0] + p[4], p[1], p[2] + p[5]))
				throw new AssertionError("port face blocked at " + p[0] + "," + p[1] + "," + p[2]);
		}
		// The hammer face (east of the trigger, the back) must be open, otherwise the build cannot be triggered from there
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

		// The mirror swaps left and right (along the press, dz) and keeps the front at the front (dx)
		int[] m = rotate(-2, -3, 0, true);
		if(m[0] != -2 || m[1] != 3)
			throw new AssertionError("mirror should flip dz only, got " + m[0] + "," + m[1]);

		System.out.println("FilterPressStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
