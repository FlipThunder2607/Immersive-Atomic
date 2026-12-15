package immersiveatomic.common.multiblock;

/**
 * Filtration Unit (filter press), block by block: 5 deep x 6 high x 9 long, 161 blocks (the dev world build of
 * 14/12/2026, x401..405, y4..9, z1253..1261, model filter-press-v4). Hollow over the base: the 32 plates and their
 * cloths go in and out between the frame.
 *
 * Offsets are relative to the trigger (redstone engineering block at the back, layer 1, hit with the hammer on its
 * back face), in the reference orientation (facing NORTH): the front is WEST, the back EAST; dx grows east, dz grows
 * south. The press runs along dz: the pump end (slurry in) at dz -7 (north), the outlets at dz 1 (south).
 * Ports: slurry in at the pump end (-2,-1,-7, north face); crude solution out (-3,-1,1) and residue out (-1,-1,1) on
 * the south face; on the back (east face) chemical effluent out (0,-1,1, under the electrical panel), wash water in (0,-1,-5), hydraulic fluid in (0,-1,-3) and
 * the cloths in and out (0,-1,-1); energy on top of the electrical panel (0,2,0) and (0,2,1); redstone = the trigger.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class FilterPressStructure
{
	public static final int MIN_DX = -4, MAX_DX = 0;
	public static final int MIN_DY = -1, MAX_DY = 4;
	public static final int MIN_DZ = -7, MAX_DZ = 1;

	/** Master part (base sheetmetal under the middle of the plates, x403 y4 z1257); draws the whole model. */
	public static final int MASTER_DX = -2, MASTER_DY = -1, MASTER_DZ = -3;

	/**
	 * l light engineering, s steel scaffolding, a steel scaffolding slab (lower half), H heavy engineering,
	 * S steel sheetmetal, I iron sheetmetal, T steel block, C conveyor belt (any direction), P fluid pump (both halves),
	 * G generator, F steel fence, R redstone engineering (trigger), Q chemical engineering, p fluid pipe, . air (not checked).
	 * LAYERS[dy - MIN_DY][dz - MIN_DZ].charAt(dx - MIN_DX); layer 0 is the bottom, row 0 the pump end (north), column 0 the front (west).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sSQSs",
					"sSSSs",
					"sSSSl",
					"sSSSs",
					"sSSSl",
					"sSSSs",
					"sSSSl",
					"sSSSs",
					"sQSQQ"},
			{ // y 5
					"FTTTI",
					"F.CF.",
					"..C.S",
					"F.CFS",
					"..C.S",
					"F.CFP",
					"..C.l",
					"F.CFR",
					"ITTTH"},
			{ // y 6
					"FlllI",
					"F..F.",
					"....S",
					"F..F.",
					".....",
					"F..FP",
					"....l",
					"F..FH",
					"IlllH"},
			{ // y 7
					"FppFI",
					"F..Fp",
					"....p",
					"F..Fp",
					"....p",
					"F..Fp",
					"....p",
					"F..FH",
					"IpppH"},
			{ // y 8
					"FFFF.",
					"F..F.",
					"F..F.",
					"F..F.",
					"F..F.",
					"F..F.",
					"F..F.",
					"FFFF.",
					"....."},
			{ // y 9
					".lGa.",
					".a.a.",
					".a.a.",
					".a.a.",
					".a.a.",
					".a.a.",
					".a.a.",
					".aaa.",
					"....."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_SLURRY = 1, PORT_SOLUTION = 2, PORT_RESIDUE = 3, PORT_FILTER = 4, PORT_ENERGY = 5, PORT_REDSTONE = 6, PORT_WASH = 7, PORT_HYDRAULIC = 8, PORT_EFFLUENT = 9;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side). The residue port gives the residue (items) and the chemical effluent (fluid); the cloth
	 * port takes new cloths and gives the spent ones; energy takes any side of the panel's two top blocks.
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-2, -1, -7, PORT_SLURRY, 0, -1},
			{-3, -1, 1, PORT_SOLUTION, 0, 1},
			{-1, -1, 1, PORT_RESIDUE, 0, 1},
			{0, -1, -5, PORT_WASH, 1, 0},
			{0, -1, -3, PORT_HYDRAULIC, 1, 0},
			{0, -1, -1, PORT_FILTER, 1, 0},
			{0, -1, 1, PORT_EFFLUENT, 1, 0},
			{0, 2, 0, PORT_ENERGY, 0, 0},
			{0, 2, 1, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	private FilterPressStructure()
	{
	}

	public static int portAt(int dx, int dy, int dz)
	{
		int[] p = portRow(dx, dy, dz);
		return p == null ? PORT_NONE : p[3];
	}

	/** Reference-orientation {dx, dz} of the face a port works on; {0, 0} for every side, null if not a port. */
	public static int[] portFace(int dx, int dy, int dz)
	{
		int[] p = portRow(dx, dy, dz);
		return p == null ? null : new int[]{p[4], p[5]};
	}

	private static int[] portRow(int dx, int dy, int dz)
	{
		for(int[] p : PORTS)
			if(p[0] == dx && p[1] == dy && p[2] == dz)
				return p;
		return null;
	}

	public static char get(int dx, int dy, int dz)
	{
		if(dx < MIN_DX || dx > MAX_DX || dy < MIN_DY || dy > MAX_DY || dz < MIN_DZ || dz > MAX_DZ)
			return '.';
		return LAYERS[dy - MIN_DY][dz - MIN_DZ].charAt(dx - MIN_DX);
	}

	public static boolean isPart(int dx, int dy, int dz)
	{
		return get(dx, dy, dz) != '.';
	}

	public static int count(char c)
	{
		int n = 0;
		for(String[] layer : LAYERS)
			for(String row : layer)
				for(int i = 0; i < row.length(); i++)
					if(row.charAt(i) == c)
						n++;
		return n;
	}

	public static int totalParts()
	{
		int n = 0;
		for(String[] layer : LAYERS)
			for(String row : layer)
				for(int i = 0; i < row.length(); i++)
					if(row.charAt(i) != '.')
						n++;
		return n;
	}

	/**
	 * Horizontal world offset {x, z} of a template offset. {@code turns} = clockwise quarter turns from
	 * the reference orientation (NORTH 0, EAST 1, SOUTH 2, WEST 3); {@code mirror} flips dx first.
	 */
	public static int[] rotate(int dx, int dz, int turns, boolean mirror)
	{
		return ChemicalProcessorStructure.rotate(dx, dz, turns, mirror);
	}

	/** Inverse of {@link #rotate}: template {dx, dz} of a world offset. */
	public static int[] unrotate(int x, int z, int turns, boolean mirror)
	{
		return ChemicalProcessorStructure.unrotate(x, z, turns, mirror);
	}
}
