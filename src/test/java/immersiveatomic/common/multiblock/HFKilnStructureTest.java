package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.HFKilnStructure.*;

/** Run by the hfKilnStructureTest Gradle task (part of check). */
public class HFKilnStructureTest
{
	public static void main(String[] args)
	{
		// Counts read from the dev world build (x200..204, y4..8, z469..477, 14/11/2026, the octagonal model's build)
		expect(SHAPE.count('s'), 20, "steel scaffolding");
		expect(SHAPE.count('S'), 26, "steel sheetmetal");
		expect(SHAPE.count('C'), 27, "copper sheetmetal");
		expect(SHAPE.count('a'), 3, "aluminium sheetmetal");
		expect(SHAPE.count('b'), 2, "steel sheetmetal slabs");
		expect(SHAPE.count('A'), 3, "aluminium sheetmetal slabs");
		expect(SHAPE.count('L'), 15, "LV coils");
		expect(SHAPE.count('h'), 9, "furnace heaters");
		expect(SHAPE.count('f'), 6, "steel fences");
		expect(SHAPE.count('p'), 4, "fluid pipes");
		expect(SHAPE.count('l'), 10, "light engineering");
		expect(SHAPE.count('H'), 17, "heavy engineering");
		expect(SHAPE.count('Q'), 2, "chemical engineering");
		expect(SHAPE.count('R'), 1, "redstone engineering");
		expect(SHAPE.count('G'), 1, "generators");
		expect(SHAPE.count('T'), 7, "steel blocks");
		expect(SHAPE.count('B'), 0, "metal barrels");
		expect(SHAPE.count('r'), 0, "radiators");
		expect(SHAPE.totalParts(), 153, "total parts");

		expect(SHAPE.get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), 'C', "master is a drum sheet");
		expect(SHAPE.portAt(0, -1, -2), PORT_FLUORITE, "fluorite port");
		expect(SHAPE.get(0, -1, -2), 'l', "fluorite in at the elevator's foot");
		expect(SHAPE.portFace(0, -1, -2)[0], 1, "fluorite on the east face (back)");
		expect(SHAPE.portAt(-3, -1, -2), PORT_ACID, "sulfuric acid port");
		expect(SHAPE.get(-3, -1, -2), 'Q', "acid in through the chemical engineering block");
		expect(SHAPE.portFace(-3, -1, -2)[1], -1, "acid on the north face");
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
		expect(SHAPE.get(-1, 0, -1), 'T', "drive sound from the gearbox");
		expect(SHAPE.get(-3, 0, 2), 'h', "heater sound from a furnace heater");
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
