package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.IndustrialDryerStructure.*;

/** Run by the industrialDryerStructureTest Gradle task (part of check). */
public class IndustrialDryerStructureTest
{
	public static void main(String[] args)
	{
		// Counts read from the dev world build (x200..204, y4..7, z449..455, 27/10, fourth layer and front fence)
		expect(SHAPE.count('s'), 11, "steel scaffolding");
		expect(SHAPE.count('F'), 3, "furnace heaters");
		expect(SHAPE.count('l'), 4, "light engineering");
		expect(SHAPE.count('H'), 3, "heavy engineering");
		expect(SHAPE.count('R'), 1, "redstone engineering");
		expect(SHAPE.count('G'), 1, "generators");
		expect(SHAPE.count('r'), 3, "radiators");
		expect(SHAPE.count('B'), 4, "metal barrels");
		expect(SHAPE.count('p'), 4, "fluid pipes");
		expect(SHAPE.count('I'), 12, "iron sheetmetal");
		expect(SHAPE.count('c'), 5, "conveyors");
		expect(SHAPE.count('f'), 6, "steel fences");
		expect(SHAPE.count('X'), 2, "radioactive handling");
		expect(SHAPE.count('a'), 11, "iron sheetmetal slabs");
		expect(SHAPE.count('b'), 2, "steel sheetmetal slabs");
		expect(SHAPE.count('T'), 1, "steel blocks");
		expect(SHAPE.totalParts(), 86, "total parts");

		expect(SHAPE.get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), 'a', "master is a roof slab of the chamber");
		expect(SHAPE.portAt(2, 1, 2), PORT_WET, "wet concentrate port");
		expect(SHAPE.portAt(1, 1, 2), PORT_WET, "wet concentrate under the hopper");
		expect(SHAPE.get(1, 1, 2), 'l', "wet concentrate through the feed hopper on the chamber's roof");
		expect(SHAPE.portAt(4, -1, 1), PORT_DRUM, "empty drum port");
		expect(SHAPE.portFace(4, -1, 1)[0], 1, "empty drums on the east face (back), at the conveyor's start");
		expect(SHAPE.get(3, 0, 1), 'c', "the conveyor starts by the drum port");
		expect(SHAPE.portAt(2, -1, 6), PORT_YELLOWCAKE, "yellowcake port");
		expect(SHAPE.portFace(2, -1, 6)[1], 1, "yellowcake and full drums on the south face");
		expect(SHAPE.portAt(4, -1, 5), PORT_CONDENSATE, "condensate port");
		expect(SHAPE.portFace(4, -1, 5)[0], 1, "condensate on the east face (back)");
		expect(SHAPE.portAt(4, -1, 0), PORT_ENERGY, "energy port (bottom)");
		expect(SHAPE.portAt(4, 0, 0), PORT_ENERGY, "energy port (top)");
		expect(SHAPE.get(4, 0, 0), 'H', "energy on heavy engineering");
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
		// The wet concentrate goes in from above: nothing on top of its port
		expect(SHAPE.get(1, 2, 2), '.', "open above the feed");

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

		System.out.println("IndustrialDryerStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
