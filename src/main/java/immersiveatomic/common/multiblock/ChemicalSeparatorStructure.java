package immersiveatomic.common.multiblock;

/**
 * Chemical Separation Unit, block by block: 6 deep x 5 high x 9 long, 157 blocks (the 16/12/2026 build, x401..406
 * y4..8 z1265..1273). Two mixer-settlers side by side along the machine: the extraction settler at the front, the
 * stripping one at the back, each with its mixer at the left (north) end; the solvent tank, the two pumps and the
 * exhaust stack between them; the electrical cabinet on the left end.
 *
 * Offsets are relative to the trigger (redstone engineering block on the cabinet, layer 2, hit with the hammer on its
 * left (north) face), in the reference orientation (facing NORTH): the front is WEST, so the player stands west of the
 * structure looking east; right = south, back = east, left = north. dx grows east, dz grows south.
 * Ports, all on the bottom layer: crude solution (-1,-1,0) and stripping solution (2,-1,0) in on the left end, solvent
 * (3,-1,4) in on the back, effluent (-1,-1,8) and purified solution (2,-1,8) out on the right end; energy on the top
 * heavy engineering blocks of the cabinet (0..1,2,0).
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class ChemicalSeparatorStructure
{
	public static final int MIN_DX = -2, MAX_DX = 3;
	public static final int MIN_DY = -1, MAX_DY = 3;
	public static final int MIN_DZ = 0, MAX_DZ = 8;

	/** Master part (base sheetmetal in the middle, x403 y4 z1269); draws the whole model. */
	public static final int MASTER_DX = 0, MASTER_DY = -1, MASTER_DZ = 4;

	/**
	 * s steel scaffolding, l light engineering, H heavy engineering, R redstone engineering (trigger), G generator,
	 * S steel sheetmetal, I iron sheetmetal, i iron sheetmetal slab (lower half), T steel block, B metal barrel,
	 * P fluid pump (either half), p fluid pipe, Q chemical engineering, . air (not checked).
	 * LAYERS[dy - MIN_DY][dz - MIN_DZ].charAt(dx - MIN_DX); layer 0 is the bottom, row 0 the left end (north), column 0 the front (west).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sQSSls",
					"sSSSSs",
					"sSSSSs",
					"sSSSSs",
					"sSSSSl",
					"sSSSSs",
					"sSSSSs",
					"sSPPSs",
					"sQSSQs"},
			{ // y 5
					"..RH..",
					"SS..SS",
					"SSppSS",
					"II.BII",
					"II.BII",
					"II..II",
					"II.TII",
					"IIPPII",
					"..ll.."},
			{ // y 6
					"..HH..",
					"SS..SS",
					"SSp.SS",
					"IIp.II",
					"IIp.II",
					"IIp.II",
					"IIppII",
					"IIppII",
					"......"},
			{ // y 7
					"..HH..",
					".G..G.",
					"......",
					"ii..ii",
					"ii..ii",
					"ii..ii",
					"ii.pii",
					"ii..ii",
					"......"},
			{ // y 8
					"......",
					"......",
					"......",
					"......",
					"......",
					"......",
					"...p..",
					"......",
					"......"},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_CRUDE = 1, PORT_STRIPPING = 2, PORT_SOLVENT = 3, PORT_EFFLUENT = 4, PORT_PURIFIED = 5, PORT_ENERGY = 6, PORT_REDSTONE = 7;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side). Faces follow the model: the inputs on the left end (north) and the back (east), the
	 * outputs on the right end (south); energy takes any side of the cabinet's two top heavy engineering blocks; the
	 * redstone port is the trigger block.
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-1, -1, 0, PORT_CRUDE, 0, -1},
			{2, -1, 0, PORT_STRIPPING, 0, -1},
			{3, -1, 4, PORT_SOLVENT, 1, 0},
			{-1, -1, 8, PORT_EFFLUENT, 0, 1},
			{2, -1, 8, PORT_PURIFIED, 0, 1},
			{0, 2, 0, PORT_ENERGY, 0, 0},
			{1, 2, 0, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	private ChemicalSeparatorStructure()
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
