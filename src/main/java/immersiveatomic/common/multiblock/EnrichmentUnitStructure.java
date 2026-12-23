package immersiveatomic.common.multiblock;

/**
 * Enrichment Unit, block by block (the dev world build in save Saa S, x416..422 y4..10 z1246..1256, read 22/12/2026):
 * 7 wide x 7 high, a head 6 blocks long and one to four centrifuge modules of 5 blocks each beside it, all alike. The head:
 * the electrical cabinet (heavy engineering, the redstone engineering trigger), the two depleted / enriched cylinders and the
 * hexafluoride autoclave (nickel sheetmetal), the two pumps. A module: converters (heavy engineering) on the back, the
 * centrifuges (aluminum sheetmetal between chemical engineering and generators) in front, the pipe headers over them.
 *
 * Offsets are relative to the trigger (x416 y5 z1250), in the reference orientation (facing NORTH): rows north to south
 * (dz), columns west to east (dx). The back is WEST (dx 0), the front EAST (dx 6); the modules go on to the south, so a part
 * has the same offset whatever the machine's size. The hammer may hit any face: every turn is tried.
 * Ports: depleted out (1,-1,-4), enriched out (3,-1,-4) and natural hexafluoride in (5,-1,-4) on the north end; energy on
 * the cabinet's three roof sockets (0,2,-3..-1); redstone on the trigger. The model also shows the cooling water's in
 * (0,-1,1) and out (0,-1,2) on the back: they do nothing yet.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class EnrichmentUnitStructure
{
	/** Rows of the head and of one module; a machine has one to MAX_MODULES of these. */
	public static final int HEAD_LENGTH = 6, MODULE_LENGTH = 5, MAX_MODULES = 4;

	/**
	 * The head and one module. s steel scaffolding, l light engineering, H heavy engineering, R redstone engineering (trigger),
	 * G generator, S steel sheetmetal, N nickel sheetmetal, A aluminum sheetmetal, f steel fence, p fluid pipe,
	 * P fluid pump (either half), Q chemical engineering, u steel slab (upper half), . air (not checked).
	 * Layer 0 is the bottom, row 0 the north end, character 0 the west side.
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sQSQSQs", "sSSSSSs", "sSSSSSs", "sSSSSSs", "sSSSSSs", "lSSSSSs", "lSSSSSs", "sSSSSSs", "sSSSSSs", "sSSSSSs", "sSSSSSs"},
			{ // y 5
					".ppppp.", "HHNN.NN", "HHNN.NN", "HHQQ.NN", "RHQQ.NN", "p.PpP..", "pHHlQQl", "pHHlQQl", "p..lQQl", "pHHlQQl", "pHHlQQl"},
			{ // y 6
					".......", "HHNN.NN", "HHNN.NN", "HHNN.NN", "HHNN.NN", "..PpP..", ".HHfAAf", ".HH.AA.", "...fAAf", ".HH.AA.", ".HH.AA."},
			{ // y 7
					".......", "HH.....", "HH.....", "HHNN...", "HHNN.p.", "uu.p...", ".u.fAAf", ".u..AA.", ".u.fAAf", ".u..AA.", ".u..AA."},
			{ // y 8
					".......", ".......", ".......", "..NN...", "..NN.p.", "...p...", "...fAAf", "....AA.", "...fAAf", "....AA.", "....AA."},
			{ // y 9
					".......", ".......", ".......", ".......", ".....p.", "...p...", "...fGGf", "....GG.", "...fGGf", "....GG.", "....GG."},
			{ // y 10
					".......", ".......", ".......", ".......", ".....p.", "...ppp.", "...fppf", "....pp.", "...fppf", "....pp.", "....pp."},
	};

	public static final char TRIGGER = 'R', CONVERTER = 'H';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_FEED = 1, PORT_PRODUCT = 2, PORT_TAILS = 3, PORT_ENERGY = 4, PORT_REDSTONE = 5;

	/** Port parts and the face they work on; the energy's sockets face up (TileEnrichmentUnit). */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{5, -1, -4, PORT_FEED, 0, -1},
			{3, -1, -4, PORT_PRODUCT, 0, -1},
			{1, -1, -4, PORT_TAILS, 0, -1},
			{0, 2, -3, PORT_ENERGY, 0, 0},
			{0, 2, -2, PORT_ENERGY, 0, 0},
			{0, 2, -1, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** By module count - 1. The master is a block of the enriched cylinder, in the head: it stays as the machine grows. */
	private static final MachineStructure[] SHAPES = new MachineStructure[MAX_MODULES];

	static
	{
		for(int n = 1; n <= MAX_MODULES; n++)
		{
			String[][] layers = new String[LAYERS.length][HEAD_LENGTH + n * MODULE_LENGTH];
			for(int y = 0; y < layers.length; y++)
				for(int z = 0; z < layers[y].length; z++)
					layers[y][z] = LAYERS[y][z < HEAD_LENGTH ? z : HEAD_LENGTH + (z - HEAD_LENGTH) % MODULE_LENGTH];
			SHAPES[n - 1] = new MachineStructure(new int[]{0, -1, -4}, new int[]{3, 2, 0}, layers, PORTS);
		}
	}

	/** One more module by itself, for the manual. */
	static MachineStructure module()
	{
		String[][] layers = new String[LAYERS.length][];
		for(int y = 0; y < layers.length; y++)
			layers[y] = java.util.Arrays.copyOfRange(LAYERS[y], HEAD_LENGTH, HEAD_LENGTH + MODULE_LENGTH);
		return new MachineStructure(new int[]{0, 0, 0}, new int[]{0, 0, 0}, layers, new int[0][]);
	}

	public static MachineStructure shape(int modules)
	{
		return SHAPES[modules - 1];
	}

	private EnrichmentUnitStructure()
	{
	}
}
