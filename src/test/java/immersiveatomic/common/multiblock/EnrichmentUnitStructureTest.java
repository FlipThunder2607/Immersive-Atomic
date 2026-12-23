package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.EnrichmentUnitStructure.*;

/** Run by the enrichmentUnitStructureTest Gradle task (part of check). */
public class EnrichmentUnitStructureTest
{
	public static void main(String[] args)
	{
		MachineStructure one = shape(1);
		// Counts read from the dev world build (save Saa S, x416..422 y4..10 z1246..1256, 22/12/2026)
		String codes = "SHNpAsfQlGuPR";
		int[] counts = {52, 39, 36, 33, 30, 20, 20, 17, 12, 10, 7, 4, 1};
		for(int i = 0; i < counts.length; i++)
			expect(one.count(codes.charAt(i)), counts[i], "count of " + codes.charAt(i));
		for(int n = 1; n <= MAX_MODULES; n++)
		{
			MachineStructure s = shape(n);
			expect(s.totalParts(), 281 + 151 * (n - 1), n + " modules");
			expect(s.maxDz - s.minDz + 1, HEAD_LENGTH + n * MODULE_LENGTH, "length of " + n);
			expect(s.count(TRIGGER), 1, "triggers");
			MachineStructure all = shape(MAX_MODULES);
			for(int dy = s.minDy; dy <= s.maxDy; dy++)
				for(int dx = s.minDx; dx <= s.maxDx; dx++)
					for(int dz = s.minDz; dz <= s.maxDz; dz++)
						expect(s.get(dx, dy, dz), all.get(dx, dy, dz), "same part in every size");
			for(int[] p : PORTS)
			{
				if(!s.isPart(p[0], p[1], p[2]))
					throw new AssertionError("port on air at " + p[0] + "," + p[1] + "," + p[2]);
				if((p[4] != 0 || p[5] != 0) && s.isPart(p[0] + p[4], p[1], p[2] + p[5]))
					throw new AssertionError("port face blocked at " + p[0] + "," + p[1] + "," + p[2]);
				if(p[3] == PORT_ENERGY && s.isPart(p[0], p[1] + 1, p[2]))
					throw new AssertionError("socket covered at " + p[2]);
			}
			expect(s.get(s.masterDx, s.masterDy, s.masterDz), 'N', "master");
			expect(s.get(-1, 0, 0), '.', "the trigger's back is free");
			// the parts that sound (TileEnrichmentUnit)
			for(int m = 0; m < n; m++)
				expect(s.get(4, 1, 4 + m * MODULE_LENGTH), 'A', "centrifuges of module " + (m + 1));
			expect(s.get(1, 1, 2), CONVERTER, "converters");
			expect(s.get(2, 0, 1), 'P', "pump");
		}
		int moduleBlocks = 0;          // the manual's module is what a machine grows by
		MachineStructure module = EnrichmentUnitStructure.module(), grown = EnrichmentUnitStructure.shape(2);
		for(int y = 0; y <= module.maxDy; y++)
			for(int z = 0; z <= module.maxDz; z++)
				for(int x = 0; x <= module.maxDx; x++)
				{
					if(module.get(x, y, z) != grown.get(x, y - 1, z + grown.maxDz - module.maxDz))
						throw new AssertionError("module " + x + " " + y + " " + z);
					moduleBlocks += module.isPart(x, y, z) ? 1 : 0;
				}
		if(moduleBlocks != 151)
			throw new AssertionError("module blocks " + moduleBlocks);
		System.out.println("EnrichmentUnitStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
