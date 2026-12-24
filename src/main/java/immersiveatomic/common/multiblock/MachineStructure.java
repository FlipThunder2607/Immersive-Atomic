package immersiveatomic.common.multiblock;

/**
 * A machine's build, block by block: the layers of block codes, the master part and the ports. Offsets are relative to the
 * trigger (the block the hammer hits), in the reference orientation (facing NORTH). Each machine's Structure class holds its
 * layers and ports and one of these. No Minecraft classes here, so it can be tested on its own.
 */
public final class MachineStructure
{
	/** Not a part, and not a port. */
	public static final char AIR = '.';
	public static final int PORT_NONE = 0;

	public final int minDx, minDy, minDz, maxDx, maxDy, maxDz;
	public final int masterDx, masterDy, masterDz;
	final String[][] layers;
	final int[][] ports;
	/** Where the model has a ladder: {dx, dz, lowest dy, highest dy}, the cells the player stands in as he climbs. */
	final int[][] ladders;

	/**
	 * @param min    the offset of the first character of the first row of the first layer: {dx, dy, dz}
	 * @param master the master part's offset
	 * @param layers layers[dy - minDy][dz - minDz].charAt(dx - minDx), from the bottom up
	 * @param ports  {dx, dy, dz, port, face dx, face dz}; face {0, 0} = every side
	 */
	public MachineStructure(int[] min, int[] master, String[][] layers, int[][] ports)
	{
		this(min, master, layers, ports, new int[0][]);
	}

	public MachineStructure(int[] min, int[] master, String[][] layers, int[][] ports, int[][] ladders)
	{
		minDx = min[0];
		minDy = min[1];
		minDz = min[2];
		maxDx = minDx + layers[0][0].length() - 1;
		maxDy = minDy + layers.length - 1;
		maxDz = minDz + layers[0].length - 1;
		masterDx = master[0];
		masterDy = master[1];
		masterDz = master[2];
		this.layers = layers;
		this.ports = ports;
		this.ladders = ladders;
	}

	public char get(int dx, int dy, int dz)
	{
		if(dx < minDx || dx > maxDx || dy < minDy || dy > maxDy || dz < minDz || dz > maxDz)
			return AIR;
		return layers[dy - minDy][dz - minDz].charAt(dx - minDx);
	}

	public boolean isPart(int dx, int dy, int dz)
	{
		return get(dx, dy, dz) != AIR;
	}

	public boolean isLadder(int dx, int dy, int dz)
	{
		for(int[] l : ladders)
			if(l[0] == dx && l[1] == dz && dy >= l[2] && dy <= l[3])
				return true;
		return false;
	}

	public int portAt(int dx, int dy, int dz)
	{
		int[] p = portRow(dx, dy, dz);
		return p == null ? PORT_NONE : p[3];
	}

	/** Reference-orientation {dx, dz} of the face a port works on; {0, 0} for every side, null if not a port. */
	public int[] portFace(int dx, int dy, int dz)
	{
		int[] p = portRow(dx, dy, dz);
		return p == null ? null : new int[]{p[4], p[5]};
	}

	private int[] portRow(int dx, int dy, int dz)
	{
		for(int[] p : ports)
			if(p[0] == dx && p[1] == dy && p[2] == dz)
				return p;
		return null;
	}

	public int count(char c)
	{
		int n = 0;
		for(String[] layer : layers)
			for(String row : layer)
				for(int i = 0; i < row.length(); i++)
					if(row.charAt(i) == c)
						n++;
		return n;
	}

	public int totalParts()
	{
		return (maxDx - minDx + 1) * (maxDy - minDy + 1) * (maxDz - minDz + 1) - count(AIR);
	}

	/** Whether a world offset from the master is a part, for a structure turned and mirrored so. */
	public boolean isPartFromMaster(int x, int y, int z, int turns, boolean mirror)
	{
		int[] t = unrotate(x, z, turns, mirror);
		return isPart(masterDx + t[0], masterDy + y, masterDz + t[1]);
	}

	/**
	 * Horizontal world offset {x, z} of a template offset. {@code turns} = clockwise quarter turns from
	 * the reference orientation (NORTH 0, EAST 1, SOUTH 2, WEST 3); {@code mirror} flips dz first.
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
