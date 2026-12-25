package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.HFKilnStructure.*;

/** Run by the hfKilnStructureTest Gradle task (part of check). */
public class HFKilnStructureTest
{
	public static void main(String[] args)
	{
		// Counts read from the dev world build ("Saa S", x380..384, y4..8, z1258..1266, 25/12/2026)
		expect(SHAPE.count('s'), 19, "steel scaffolding");
		expect(SHAPE.count('S'), 31, "steel sheetmetal");
		expect(SHAPE.count('N'), 28, "nickel sheetmetal");
		expect(SHAPE.count('n'), 2, "nickel sheetmetal slabs");
		expect(SHAPE.count('L'), 24, "LV coils");
		expect(SHAPE.count('p'), 5, "fluid pipes");
		expect(SHAPE.count('l'), 10, "light engineering");
		expect(SHAPE.count('H'), 17, "heavy engineering");
		expect(SHAPE.count('Q'), 7, "chemical engineering");
		expect(SHAPE.count('R'), 1, "redstone engineering");
		expect(SHAPE.count('G'), 1, "generators");
		expect(SHAPE.count('T'), 6, "steel blocks");
		expect(SHAPE.totalParts(), 151, "total parts");

		expect(SHAPE.get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), 'Q', "master is in the drum's core");
		expect(SHAPE.portAt(0, -1, -2), PORT_FLUORITE, "fluorite port");
		expect(SHAPE.get(0, -1, -2), 'l', "fluorite in at the elevator's foot");
		expect(SHAPE.portFace(0, -1, -2)[1], -1, "fluorite on the north face");
		expect(SHAPE.portAt(-3, -1, -2), PORT_ACID, "sulfuric acid port");
		expect(SHAPE.get(-3, -1, -2), 'Q', "acid in through the chemical engineering block");
		expect(SHAPE.portFace(-3, -1, -2)[1], -1, "acid on the north face");
		expect(SHAPE.portAt(0, -1, 2), PORT_DILUTE, "dilute acid port");
		expect(SHAPE.get(0, -1, 2), 'Q', "dilute acid in through the chemical engineering block");
		expect(SHAPE.portFace(0, -1, 2)[0], 1, "dilute acid on the east face (back)");
		expect(SHAPE.portAt(-3, -1, 6), PORT_GYPSUM, "gypsum port");
		expect(SHAPE.portFace(-3, -1, 6)[1], 1, "gypsum on the south face");
		expect(SHAPE.portAt(-1, -1, 6), PORT_HF, "hydrofluoric acid port");
		expect(SHAPE.get(-1, -1, 6), 'Q', "hydrofluoric acid out of the chemical engineering block");
		expect(SHAPE.portFace(-1, -1, 6)[1], 1, "hydrofluoric acid on the south face");
		expect(SHAPE.portAt(0, 2, 1), PORT_ENERGY, "energy port");
		expect(SHAPE.get(0, 2, 1), 'H', "energy on the cabinet's top heavy engineering");
		expect(SHAPE.get(0, 3, 1), '.', "open above the energy port");
		expect(SHAPE.portAt(0, 0, 0), PORT_REDSTONE, "redstone port is the trigger");
		expect(SHAPE.portAt(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), PORT_NONE, "master is not a port");
		// The sounds play from these parts (TileHFKiln.DRIVE_PART, HEATER_PART, DRUM_PART)
		expect(SHAPE.get(-1, 0, -1), 'l', "drive sound from the gearbox");
		expect(SHAPE.get(-3, 0, 2), 'L', "heater sound from a heating coil under the drum");
		expect(SHAPE.get(-2, 1, 1), 'L', "drum sound from a heating coil on the drum");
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
		System.out.println("HFKilnStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
