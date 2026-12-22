package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.SulfuricAcidUnitStructure.*;

/** Run by the sulfuricAcidUnitStructureTest Gradle task (part of check). */
public class SulfuricAcidUnitStructureTest
{
	public static void main(String[] args)
	{
		// Counts read from the dev world build ("Saa S", x380..384, y4..11, z1246..1254, 07/12/2026)
		expect(SHAPE.count('s'), 22, "steel scaffolding");
		expect(SHAPE.count('S'), 45, "steel sheetmetal");
		expect(SHAPE.count('I'), 50, "iron sheetmetal");
		expect(SHAPE.count('a'), 6, "aluminium sheetmetal");
		expect(SHAPE.count('c'), 1, "copper sheetmetal");
		expect(SHAPE.count('b'), 0, "steel sheetmetal slabs");
		expect(SHAPE.count('i'), 3, "iron sheetmetal slabs");
		expect(SHAPE.count('K'), 12, "blast bricks");
		expect(SHAPE.count('B'), 3, "metal barrels");
		expect(SHAPE.count('p'), 7, "fluid pipes");
		expect(SHAPE.count('l'), 4, "light engineering");
		expect(SHAPE.count('Q'), 9, "chemical engineering");
		expect(SHAPE.count('H'), 5, "heavy engineering");
		expect(SHAPE.count('R'), 1, "redstone engineering");
		expect(SHAPE.count('G'), 2, "generators");
		expect(SHAPE.count('r'), 0, "radiators");
		expect(SHAPE.count('f'), 4, "steel fences");
		expect(SHAPE.count('T'), 1, "steel blocks");
		expect(SHAPE.count('e'), 6, "aluminium sheetmetal slabs");
		expect(SHAPE.count('k'), 6, "reinforced blast brick slabs");
		expect(SHAPE.totalParts(), 187, "total parts");

		expect(SHAPE.get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), 'I', "master is the boiler's front block");
		expect(SHAPE.portAt(0, -1, 2), PORT_SULFUR, "sulfur port");
		expect(SHAPE.get(0, -1, 2), 'l', "sulfur in through light engineering on the back");
		expect(SHAPE.portFace(0, -1, 2)[0], 1, "sulfur on the east face (back)");
		expect(SHAPE.portAt(-1, -1, 0), PORT_WATER, "water port");
		expect(SHAPE.get(-1, -1, 0), 'l', "water in through light engineering");
		expect(SHAPE.portFace(-1, -1, 0)[1], -1, "water on the north face");
		expect(SHAPE.portAt(-2, -1, 8), PORT_ACID, "sulfuric acid port");
		expect(SHAPE.get(-2, -1, 8), 'Q', "acid out of the chemical engineering block");
		expect(SHAPE.portFace(-2, -1, 8)[1], 1, "acid on the south face");
		expect(SHAPE.portAt(0, -1, 8), PORT_STEAM, "steam port");
		expect(SHAPE.get(0, -1, 8), 'l', "steam out of light engineering");
		expect(SHAPE.portFace(0, -1, 8)[1], 1, "steam on the south face");
		expect(SHAPE.portAt(0, 2, 1), PORT_ENERGY, "energy port");
		expect(SHAPE.get(0, 2, 1), 'H', "energy on the cabinet's top heavy engineering");
		expect(SHAPE.get(0, 3, 1), '.', "open above the energy port");
		expect(SHAPE.portAt(0, 0, 0), PORT_REDSTONE, "redstone port is the trigger");
		expect(SHAPE.portAt(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), PORT_NONE, "master is not a port");
		// The sounds play from these parts (TileSulfuricAcidUnit.BURNER_PART, PUMP_PART, DRUM_PART)
		expect(SHAPE.get(-3, 0, 1), 'K', "burner sound from the burner's brick");
		expect(SHAPE.get(-1, 0, 7), 'I', "pump sound from the pump tank");
		expect(SHAPE.get(-3, 2, 3), 'B', "relief valve's hiss from the steam drum");
		for(int[] p : PORTS)
		{
			if(SHAPE.get(p[0], p[1], p[2]) == '.')
				throw new AssertionError("port on air at " + p[0] + "," + p[1] + "," + p[2]);
			// A port face must open to the outside of the structure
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

		System.out.println("SulfuricAcidUnitStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
