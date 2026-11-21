package immersivenuclear.common.multiblock;

/**
 * Electrolyzer, block by block: 5 wide x 9 long x 5 high (the user's build of 18/11/2026, for the model with the rectifier
 * at the back). On a steel scaffolding and steel sheetmetal floor, the battery runs the whole length in the middle: two cell
 * stacks (HV capacitors) with the electrolyte channel (chemical engineering) between them and the electrolyte tank (steel
 * sheetmetal) over them. At the north end the rectifier (two generators, a barrel) and, on the back corner, the control
 * cabinet (heavy engineering, the energy) with the trigger; the gas separators (barrels) and the piping (fluid pipes,
 * aluminium sheetmetal) along the back; the gas header (fluid pipes) across the south end.
 *
 * Offsets are relative to the trigger (redstone engineering block, second layer, on the back corner of the north end), in
 * the reference orientation (facing NORTH): the front is WEST, so the player stands west of the structure looking east;
 * right = south, back = east, left = north. dx grows east, dz grows south.
 * Ports (the user's marks in the base, as the model draws them): water in on the light engineering of the north end, its
 * north face; hydrogen and oxygen out on the two chemical engineering blocks of the south end, their south faces
 * (hydrogen on the back one, oxygen on the front one); energy ONLY into the top of the cabinet's upper heavy engineering block, where the model shows the power plate (the user,
 * 18/11: the block over it is left free for IE's connector); redstone on the trigger.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class ElectrolyzerStructure
{
	public static final int MIN_DX = -4, MAX_DX = 0;
	public static final int MIN_DY = -1, MAX_DY = 3;
	public static final int MIN_DZ = 0, MAX_DZ = 8;

	/** Master part (the electrolyte channel, in the middle of the battery); holds the machine. */
	public static final int MASTER_DX = -2, MASTER_DY = 0, MASTER_DZ = 4;

	/**
	 * s steel scaffolding, S steel sheetmetal, A aluminium sheetmetal, H heavy engineering, l light engineering,
	 * R redstone engineering (trigger), G generator (the rectifier), c HV capacitor (the cell stacks),
	 * B metal barrel, p fluid pipe, Q chemical engineering, . air (not checked).
	 * LAYERS[dy - MIN_DY][dz - MIN_DZ].charAt(dx - MIN_DX); layer 0 is the bottom, row 0 the north end, the first
	 * column the front (west).
	 * Read from the dev world "Saa S", x388..392, y4..8, z1246..1254 (18/11/2026; the rectifier end rebuilt 21/11: two generators
	 * instead of the radiators, more fluid pipes); the fluid pipe over the energy block
	 * (x392 y8 z1247) taken out the same day so the connector fits.
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"slSSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sQSQs"},
			{ // y 5
					".BpGR",
					".cQcH",
					".cQcA",
					".cQcB",
					".cQcB",
					".cQcB",
					".cQcA",
					".cQcp",
					".pppp"},
			{ // y 6
					".B.GH",
					".cQcH",
					".cQc.",
					".cQcB",
					".cQcB",
					".cQcB",
					".cQcp",
					".cQc.",
					"....."},
			{ // y 7
					".B..H",
					".SSSH",
					".SSS.",
					".SSS.",
					".SSSB",
					".SSSB",
					".SSSp",
					".SSS.",
					"....."},
			{ // y 8
					".ppp.",
					"...p.",
					"...pp",
					"....p",
					"....p",
					"....p",
					"....p",
					".....",
					"....."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_WATER = 1, PORT_OXYGEN = 2, PORT_HYDROGEN = 3, PORT_ENERGY = 4, PORT_REDSTONE = 5;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side). Faces follow the model's port marks (blue in, orange out).
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-3, -1, 0, PORT_WATER, 0, -1},
			{-3, -1, 8, PORT_OXYGEN, 0, 1},
			{-1, -1, 8, PORT_HYDROGEN, 0, 1},
			{0, 2, 1, PORT_ENERGY, 0, 0},                      // only through its TOP (TileElectrolyzer), the model's power plate
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	private ElectrolyzerStructure()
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
