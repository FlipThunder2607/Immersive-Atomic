package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.ElectrolyzerStructure.*;

/** Run by the electrolyzerStructureTest Gradle task (part of check). */
public class ElectrolyzerStructureTest
{
	public static void main(String[] args)
	{
		// Counts read from the dev world build ("Saa S", x388..392, y4..8, z1246..1254, 24/12)
		expect(SHAPE.count('S'), 35, "steel sheetmetal");
		expect(SHAPE.count('C'), 24, "copper sheetmetal");
		expect(SHAPE.count('c'), 24, "HV capacitors");
		expect(SHAPE.count('s'), 17, "steel scaffolding");
		expect(SHAPE.count('A'), 17, "aluminium sheetmetal");
		expect(SHAPE.count('p'), 16, "fluid pipes");
		expect(SHAPE.count('G'), 12, "generators");
		expect(SHAPE.count('H'), 5, "heavy engineering");
		expect(SHAPE.count('a'), 4, "aluminium sheetmetal slabs");
		expect(SHAPE.count('r'), 4, "radiators");
		expect(SHAPE.count('Q'), 15, "chemical engineering");
		expect(SHAPE.count('l'), 2, "light engineering");
		expect(SHAPE.count('R'), 1, "redstone engineering");
		expect(SHAPE.totalParts(), 176, "total parts");

		expect(SHAPE.get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), 'C', "master is the batteries' middle (copper sheetmetal)");
		expect(SHAPE.portAt(-3, -1, 0), PORT_WATER, "water port");
		expect(SHAPE.get(-3, -1, 0), 'l', "water on light engineering");
		expect(SHAPE.portFace(-3, -1, 0)[1], -1, "water on the north face");
		expect(SHAPE.portAt(-1, -1, 0), PORT_OIL, "oil port");
		expect(SHAPE.get(-1, -1, 0), 'l', "oil on light engineering");
		expect(SHAPE.portFace(-1, -1, 0)[1], -1, "oil on the north face");
		expect(SHAPE.portAt(0, -1, 4), PORT_HEAVY_WATER, "heavy water port");
		expect(SHAPE.get(0, -1, 4), 'Q', "heavy water on chemical engineering");
		expect(SHAPE.portFace(0, -1, 4)[0], 1, "heavy water on the back (east) face");
		expect(SHAPE.portAt(-3, -1, 8), PORT_OXYGEN, "oxygen port");
		expect(SHAPE.get(-3, -1, 8), 'Q', "oxygen on chemical engineering");
		expect(SHAPE.portFace(-3, -1, 8)[1], 1, "oxygen on the south face");
		expect(SHAPE.portAt(-1, -1, 8), PORT_HYDROGEN, "hydrogen port");
		expect(SHAPE.get(-1, -1, 8), 'Q', "hydrogen on chemical engineering");
		expect(SHAPE.portFace(-1, -1, 8)[1], 1, "hydrogen on the south face");
		for(int[] p : PORTS)
			if(p[3] == PORT_ENERGY)
				expect(SHAPE.get(p[0], p[1], p[2]), 'H', "energy on heavy engineering");
		expect(SHAPE.portAt(0, 2, 1), PORT_ENERGY, "energy on the cabinet's top (the model's power plate)");
		expect(SHAPE.get(0, 3, 1), '.', "the block over the energy is free for the connector");
		int energy = 0;
		for(int[] p : PORTS)
			if(p[3] == PORT_ENERGY)
				energy++;
		expect(energy, 1, "one energy part only");
		expect(SHAPE.portAt(0, 0, 0), PORT_REDSTONE, "redstone port is the trigger");
		expect(SHAPE.portAt(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), PORT_NONE, "master is not a port");
		// The sounds play from these parts (TileElectrolyzer)
		expect(SHAPE.get(-1, 0, 0), 'G', "rectifier sound from the rectifier");
		expect(SHAPE.get(0, 0, 7), 'p', "pump sound from the circulation line");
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
		System.out.println("ElectrolyzerStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
