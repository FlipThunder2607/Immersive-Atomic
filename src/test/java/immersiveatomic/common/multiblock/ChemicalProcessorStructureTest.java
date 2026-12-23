package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.ChemicalProcessorStructure.*;

import java.util.Arrays;
import java.util.Random;

/** Run by the chemicalProcessorStructureTest Gradle task (part of check). */
public class ChemicalProcessorStructureTest
{
	public static void main(String[] args)
	{
		// Counts read from the dev world build (x401..404, y4..9, z1246..1249)
		expect(SHAPE.count('F'), 16, "steel fences");
		expect(SHAPE.count('I'), 16, "iron sheetmetal");
		expect(SHAPE.count('s'), 6, "steel scaffolding");
		expect(SHAPE.count('S'), 9, "steel sheetmetal");
		expect(SHAPE.count('b'), 10, "steel sheetmetal slabs");
		expect(SHAPE.count('l'), 7, "light engineering");
		expect(SHAPE.count('H'), 2, "heavy engineering");
		expect(SHAPE.count('G'), 2, "generators");
		expect(SHAPE.count('P'), 2, "one pump, two halves");
		expect(SHAPE.count('p'), 3, "fluid pipes");
		expect(SHAPE.get(-3, 0, -3), 'P', "pump at the left front corner");
		expect(SHAPE.count('Q'), 10, "chemical engineering");
		expect(SHAPE.count('R'), 1, "redstone engineering");
		expect(SHAPE.totalParts(), 84, "total parts");

		expect(SHAPE.get(0, 0, 0), TRIGGER, "trigger at origin");
		expect(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), 'Q', "master is in the reactor's core");
		// Ports, as on the model
		port(-1, -1, -3, 'l', PORT_WATER, 0, -1);
		port(-2, -1, -3, 'Q', PORT_EFFLUENT, 0, -1);
		port(0, -1, -2, 'l', PORT_URANIUM, 1, 0);
		port(0, -1, -1, 'l', PORT_REAGENT, 1, 0);
		port(-3, -1, -2, 'Q', PORT_SLURRY, -1, 0);
		port(0, 1, 0, 'H', PORT_ENERGY, 0, 0);
		port(0, 0, 0, 'R', PORT_REDSTONE, 0, 0);
		expect(SHAPE.portAt(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz), PORT_NONE, "master is not a port");
		for(int[] p : PORTS)
			if((p[4] != 0 || p[5] != 0) && SHAPE.get(p[0] + p[4], p[1], p[2] + p[5]) != '.')
				throw new AssertionError("port face covered at " + p[0] + "," + p[1] + "," + p[2]);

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

		// One clockwise turn takes the reference "north" (dz -1) to east (x +1)
		int[] east = MachineStructure.rotate(0, -1, 1, false);
		if(east[0] != 1 || east[1] != 0)
			throw new AssertionError("north should rotate to east, got " + east[0] + "," + east[1]);

		sharedTanks();
		System.out.println("ChemicalProcessorStructureTest OK");
	}

	/** The row's shared liquid: nothing made or lost, reserves kept, no tank overfilled, the rest level. */
	static void sharedTanks()
	{
		same(new int[]{12000, 0, 0}, new int[3], 4000, 4000, 4000);
		same(new int[]{5, 0}, new int[2], 3, 2);
		same(new int[]{4000, 0}, new int[]{4000, 0}, 4000, 0);
		same(new int[]{4000, 2000, 0}, new int[]{3000, 0, 0}, 3000, 1500, 1500);
		Random r = new Random(1);
		for(int run = 0; run < 20000; run++)
		{
			int n = 1 + r.nextInt(8);
			int[] amounts = new int[n], reserved = new int[n];
			for(int i = 0; i < n; i++)
			{
				amounts[i] = r.nextInt(3) == 0 ? 0 : r.nextInt(12001);
				reserved[i] = r.nextBoolean() ? 0 : Math.min(amounts[i], r.nextInt(4001));
			}
			int[] out = SharedTanks.level(amounts, reserved);
			expect(Arrays.stream(out).sum(), Arrays.stream(amounts).sum(), "shared total");
			int low = Arrays.stream(out).min().getAsInt();
			for(int i = 0; i < n; i++)
				if(out[i] < reserved[i] || out[i] > 12000 || out[i] > low + 1 && out[i] != reserved[i])
					throw new AssertionError("uneven share " + Arrays.toString(amounts) + " " + Arrays.toString(reserved) + " -> " + Arrays.toString(out));
		}
	}

	static void same(int[] amounts, int[] reserved, int... expected)
	{
		int[] out = SharedTanks.level(amounts, reserved);
		if(!Arrays.equals(out, expected))
			throw new AssertionError("shared " + Arrays.toString(amounts) + " -> " + Arrays.toString(out));
	}

	static void port(int dx, int dy, int dz, char block, int port, int faceX, int faceZ)
	{
		expect(SHAPE.get(dx, dy, dz), block, "block of port " + port);
		expect(SHAPE.portAt(dx, dy, dz), port, "port at " + dx + "," + dy + "," + dz);
		expect(SHAPE.portFace(dx, dy, dz)[0], faceX, "face dx of port " + port);
		expect(SHAPE.portFace(dx, dy, dz)[1], faceZ, "face dz of port " + port);
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
