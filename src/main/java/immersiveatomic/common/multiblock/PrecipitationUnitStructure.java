package immersiveatomic.common.multiblock;

/**
 * Precipitation Unit, block by block: 5 wide x 9 long x 7 high, 145 blocks (the dev world build in save Saa S,
 * x401..405 y4..10 z1287..1295, read 22/12/2026). On a scaffolding and steel floor: the drum filter (radiators) at the
 * south end, the thickener (iron sheetmetal on steel fences) in the middle, the crystalliser (iron sheetmetal, chemical
 * engineering core, slabs on top) at the north end with the control panel in front of it, the electrical cabinet (heavy engineering,
 * redstone engineering trigger) at the south-east corner, the filtrate pump beside it.
 *
 * Offsets are relative to the trigger (redstone engineering block at x405 y5 z1294), in the reference orientation
 * (facing NORTH): the template is the world build as saved, rows north to south (dz), columns west to east (dx).
 * The front is WEST (dx -4); the back is EAST (dx 0). The hammer may hit any face: every turn is tried.
 * Ports, where the model draws them: purified solution (-2,-1,-7) in on the north face; precipitating agent (0,-1,-6)
 * in on the back (east); liquid (liquor or effluent) (0,-1,-3) out on the back; concentrate (-3,-1,1) out on the south
 * face, by the drum filter; energy on the cabinet's heavy engineering; redstone on the trigger.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class PrecipitationUnitStructure
{
	public static final int MIN_DX = -4, MAX_DX = 0;
	public static final int MIN_DY = -1, MAX_DY = 5;
	public static final int MIN_DZ = -7, MAX_DZ = 1;

	/** Master part (the crystalliser's chemical engineering core); draws the whole model. */
	public static final int MASTER_DX = -2, MASTER_DY = 2, MASTER_DZ = -6;

	/**
	 * s steel scaffolding, l light engineering, H heavy engineering, R redstone engineering (trigger), G generator,
	 * S steel sheetmetal, I iron sheetmetal, a iron sheetmetal slab (lower half), f steel fence, r radiator, P fluid pump (either half), p fluid pipe,
	 * Q chemical engineering, . air (not checked).
	 * LAYERS[dy - MIN_DY][dz - MIN_DZ].charAt(dx - MIN_DX); layer 0 is the bottom, row 0 the north end.
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sSQSs", "sSSSl", "sSSSs", "sSSSs", "sSSSQ", "sSSSs", "sSSSP", "sSSSs", "slSSs"},
			{ // y 5
					".SSS.", "HSSSS", ".SSS.", ".f.f.", "..S.p", "..S..", ".f.fP", "llllR", "llllH"},
			{ // y 6
					".III.", ".IQIS", ".III.", ".III.", ".IlIp", ".IlI.", ".III.", "GrrrH", "GrrrH"},
			{ // y 7
					".III.", ".IQIS", ".III.", ".p...", ".pG..", "..G..", ".....", "....H", "....H"},
			{ // y 8
					".III.", ".IQIS", ".III.", ".....", ".....", ".....", ".....", ".....", "....."},
			{ // y 9
					".aaa.", ".alaS", ".aaa.", ".....", ".....", ".....", ".....", ".....", "....."},
			{ // y 10
					".....", "..G..", "..p..", ".....", ".....", ".....", ".....", ".....", "....."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_SOLUTION = 1, PORT_AGENT = 2, PORT_EFFLUENT = 3, PORT_CONCENTRATE = 4, PORT_ENERGY = 5,
			PORT_REDSTONE = 6;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side). Faces follow the model's port marks (blue in, orange out).
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-2, -1, -7, PORT_SOLUTION, 0, -1},
			{0, -1, -6, PORT_AGENT, 1, 0},
			{0, -1, -3, PORT_EFFLUENT, 1, 0},
			{-3, -1, 1, PORT_CONCENTRATE, 0, 1},
			{0, 1, 0, PORT_ENERGY, 0, 0},
			{0, 2, 0, PORT_ENERGY, 0, 0},
			{0, 0, 1, PORT_ENERGY, 0, 0},
			{0, 1, 1, PORT_ENERGY, 0, 0},
			{0, 2, 1, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	private PrecipitationUnitStructure()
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
