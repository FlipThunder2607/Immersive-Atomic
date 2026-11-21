package immersivenuclear.common.multiblock;

import static immersivenuclear.common.multiblock.ElectrolyzerStructure.*;

/** Run by the electrolyzerStructureTest Gradle task (part of check). */
public class ElectrolyzerStructureTest
{
	public static void main(String[] args)
	{
		// Counts read from the dev world build ("Saa S", x388..392, y4..8, z1246..1254, 18/11)
		expect(count('S'), 45, "steel sheetmetal");
		expect(count('c'), 28, "HV capacitors");
		expect(count('s'), 18, "steel scaffolding");
		expect(count('p'), 18, "fluid pipes");
		expect(count('Q'), 16, "chemical engineering");
		expect(count('B'), 11, "metal barrels");
		expect(count('H'), 5, "heavy engineering");
		expect(count('A'), 2, "aluminium sheetmetal");
		expect(count('G'), 2, "generators");
		expect(count('l'), 1, "light engineering");
		expect(count('R'), 1, "redstone engineering");
		expect(totalParts(), 147, "total parts");

		expect(get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(get(MASTER_DX, MASTER_DY, MASTER_DZ), 'Q', "master is the battery's middle (chemical engineering)");
		expect(portAt(-3, -1, 0), PORT_WATER, "water port");
		expect(get(-3, -1, 0), 'l', "water on light engineering");
		expect(portFace(-3, -1, 0)[1], -1, "water on the north face");
		expect(portAt(-3, -1, 8), PORT_OXYGEN, "oxygen port");
		expect(get(-3, -1, 8), 'Q', "oxygen on chemical engineering");
		expect(portFace(-3, -1, 8)[1], 1, "oxygen on the south face");
		expect(portAt(-1, -1, 8), PORT_HYDROGEN, "hydrogen port");
		expect(get(-1, -1, 8), 'Q', "hydrogen on chemical engineering");
		expect(portFace(-1, -1, 8)[1], 1, "hydrogen on the south face");
		for(int[] p : PORTS)
			if(p[3] == PORT_ENERGY)
				expect(get(p[0], p[1], p[2]), 'H', "energy on heavy engineering");
		expect(portAt(0, 2, 1), PORT_ENERGY, "energy on the cabinet's top (the model's power plate)");
		expect(get(0, 3, 1), '.', "the block over the energy is free for the connector");
		int energy = 0;
		for(int[] p : PORTS)
			if(p[3] == PORT_ENERGY)
				energy++;
		expect(energy, 1, "one energy part only");
		expect(portAt(0, 0, 0), PORT_REDSTONE, "redstone port is the trigger");
		expect(portAt(MASTER_DX, MASTER_DY, MASTER_DZ), PORT_NONE, "master is not a port");
		// The sounds play from these parts (TileElectrolyzer)
		expect(get(-1, 0, 0), 'G', "rectifier sound from the rectifier");
		expect(get(0, 0, 7), 'p', "pump sound from the circulation line");
		for(int[] p : PORTS)
		{
			if(get(p[0], p[1], p[2]) == '.')
				throw new AssertionError("port on air at " + p[0] + "," + p[1] + "," + p[2]);
			if((p[4] != 0 || p[5] != 0) && isPart(p[0] + p[4], p[1], p[2] + p[5]))
				throw new AssertionError("port face blocked at " + p[0] + "," + p[1] + "," + p[2]);
		}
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
		System.out.println("ElectrolyzerStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
