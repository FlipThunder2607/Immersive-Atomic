package immersiveatomic.common.multiblock;

/** Saved 5 x 7 footprint, 123 blocks (the dev world build of 20/12/2026, x401..405 y4..9 z1277..1283), with the trigger on the back-right corner in the north-facing template. */
public final class MetalExtractorStructure
{
	public static final int MIN_DX = -4, MAX_DX = 0;
	public static final int MIN_DY = -1, MAX_DY = 4;
	public static final int MIN_DZ = -6, MAX_DZ = 0;
	public static final int MASTER_DX = -2, MASTER_DY = 0, MASTER_DZ = -2;

	// Rows run north to south, columns west to east. I = iron sheetmetal.
	static final String[][] LAYERS = {
		{"sQSSs", "sSSSl", "sSSSs", "sSSSs", "sSSSl", "sSSSl", "sQSSs"},
		{"STSSS", "S..SS", "H..SS", "S..SS", "STSGG", "IIpGG", "IIPHR"},
		{"STSHH", "S..HH", "S..HH", "S..HH", "STSGG", "II.GG", "IIPHH"},
		{"sls..", ".....", ".....", ".....", "slsGG", "II.GG", "II.HH"},
		{"sls..", ".....", ".....", ".....", "sls..", ".....", "....."},
		{"GlG..", ".l...", ".l...", ".l...", "GlG..", ".....", "....."}
	};

	public static final char TRIGGER = 'R';
	public static final int PORT_NONE = 0, PORT_EFFLUENT = 1, PORT_DEPLETED = 2, PORT_DEPOSIT = 3,
		PORT_ENERGY = 4, PORT_REDSTONE = 5, PORT_PLATES = 6, PORT_OIL = 7;

	// Offsets from the trigger, then capability and outward horizontal face.
	static final int[][] PORTS = {
		{-3, -1, -6, PORT_EFFLUENT, 0, -1},
		{-3, -1, 0, PORT_DEPLETED, 0, 1},
		{0, -1, -4, PORT_DEPOSIT, 1, 0},
		{-1, -1, -6, PORT_PLATES, 0, -1},
		{0, -1, -2, PORT_OIL, 1, 0},
		{-1, 2, 0, PORT_ENERGY, 0, 0},
		{0, 0, 0, PORT_REDSTONE, 0, 1}
	};

	private MetalExtractorStructure()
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
