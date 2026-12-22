package immersiveatomic.common.multiblock;

/**
 * Chemical Processing Unit, block by block: 4 wide x 4 deep x 7 high, 84 blocks (17/12/2026: the agitator's motor, two
 * generators, stands on the lid). On a scaffolding and steel
 * sheetmetal floor: the reactor (iron sheetmetal) between its portal's legs (steel fences), the agitator's motor on its
 * lid, the slurry pump (IE fluid pump) and the instrument panel (heavy engineering) at the front, the bucket elevator (steel
 * sheetmetal) and the electric cabinet (redstone and heavy engineering) at the back, the vapour header (fluid pipes) above.
 *
 * Offsets are relative to the trigger (redstone engineering block, the cabinet's foot at the back right, one block above
 * the floor; hit with the hammer), in the reference orientation (facing NORTH): the front is WEST, so the player stands
 * west of the structure looking east; right = south, back = east, left = north. dx grows east, dz grows south.
 * Ports: water (-1,-1,-3) and recycled liquor (-2,-1,-3, chemical engineering) in on the left, uranium powder (0,-1,-2) and reagent (0,-1,-1) in at the back, slurry
 * (-3,-1,-2) out at the front (chemical engineering), energy on the cabinet's top (0,1,0), redstone on the trigger.
 * Machines standing side by side, WIDTH apart and turned the same way, join (see TileChemicalProcessor).
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class ChemicalProcessorStructure
{
	public static final int MIN_DX = -3, MAX_DX = 0;
	public static final int MIN_DY = -1, MAX_DY = 5;
	public static final int MIN_DZ = -3, MAX_DZ = 0;
	public static final int WIDTH = MAX_DZ - MIN_DZ + 1;

	/** Master part (a block of the reactor, in the middle of the structure); holds the machine. */
	public static final int MASTER_DX = -2, MASTER_DY = 1, MASTER_DZ = -2;

	/**
	 * s steel scaffolding, S steel sheetmetal, b its slab (lower half), I iron sheetmetal, F steel fence, l light
	 * engineering, H heavy engineering, R redstone engineering (trigger), G generator, Q chemical engineering, P fluid
	 * pump (either half), p fluid pipe, . air (not checked).
	 * LAYERS[dy - MIN_DY][dz - MIN_DZ].charAt(dx - MIN_DX); layer 0 is the bottom, row 0 the left side.
	 * Read from the build in the world "Saa S", x401..404, y4..10, z1246..1249 (20/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"PQls",
					"QSSl",
					"sSSl",
					"ssss"},
			{ // y 5
					"PFFS",
					"IIIb",
					"IIIb",
					"HFFR"},
			{ // y 6
					".FFS",
					"III.",
					"III.",
					".FFH"},
			{ // y 7
					".FFS",
					"III.",
					"III.",
					".FF."},
			{ // y 8
					".FFS",
					"III.",
					"III.",
					".FF."},
			{ // y 9
					"bbbS",
					"bllp",
					"bllp",
					"bbbp"},
			{ // y 10
					"....",
					".G..",
					".G..",
					"...."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_WATER = 1, PORT_URANIUM = 2, PORT_REAGENT = 3, PORT_SLURRY = 4, PORT_ENERGY = 5, PORT_REDSTONE = 6, PORT_EFFLUENT = 7;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side), where the model draws them.
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-1, -1, -3, PORT_WATER, 0, -1},
			{-2, -1, -3, PORT_EFFLUENT, 0, -1},
			{0, -1, -2, PORT_URANIUM, 1, 0},
			{0, -1, -1, PORT_REAGENT, 1, 0},
			{-3, -1, -2, PORT_SLURRY, -1, 0},
			{0, 1, 0, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	private ChemicalProcessorStructure()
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
	 * the reference orientation (NORTH 0, EAST 1, SOUTH 2, WEST 3); {@code mirror} first swaps left and right
	 * (flips dz, which runs from the left to the right of the front), so the front stays the front.
	 */
	public static int[] rotate(int dx, int dz, int turns, boolean mirror)
	{
		int x = dx;
		int z = mirror ? -dz : dz;
		for(int i = 0; i < (turns & 3); i++)
		{
			int t = x;
			x = -z;
			z = t;
		}
		return new int[]{x, z};
	}

	/** Inverse of {@link #rotate}: template {dx, dz} of a world offset. */
	public static int[] unrotate(int x, int z, int turns, boolean mirror)
	{
		for(int i = 0; i < (turns & 3); i++)
		{
			int t = z;
			z = -x;
			x = t;
		}
		return new int[]{x, mirror ? -z : z};
	}
}
