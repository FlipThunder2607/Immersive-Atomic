package immersiveatomic.common.multiblock;

/**
 * Downs Cell, block by block: 5 deep x 9 long x 7 high, 217 blocks. It melts salt in a brick vat and splits it with the current into
 * liquid sodium and chlorine. The salt comes in at the left end (north); the sodium (in front) and the chlorine (behind it) leave at
 * the right end (south).
 *
 * Offsets are relative to the trigger (redstone engineering block, the foot of the electrical cabinet, hit with the hammer
 * on its back face), in the reference orientation (facing NORTH): the front is WEST, so the player stands west of the
 * structure looking east; back = east, left = north. dx grows east, dz grows south.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class DownsCellStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, b / t steel sheetmetal slab, the lower / the upper half, A aluminium sheetmetal (the tanks), N nickel sheetmetal (the
	 * chlorine's cooler), C reinforced chromite bricks, c their slab (the vat), K coke block (the anode), f steel fence (the cathode and the hood's posts), P fluid pump, p fluid pipe,
	 * L light engineering, H heavy engineering, G generator, R redstone engineering (trigger), Q chemical engineering, . air (not checked).
	 * layer 0 is the bottom, row 0 the north end. Read from the build in the world "Saa S", x388..392, y4..10, z1270..1278 (24/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sSLSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sQPQs"},
			{ // y 5
					"HHSGR",
					"HH..H",
					"CCCCC",
					"CcccC",
					"CcccC",
					"CcccC",
					"CCCCC",
					"AApAA",
					"AAPAA"},
			{ // y 6
					"HHS.H",
					"HH..H",
					"CCCCC",
					"C...C",
					"C.K.C",
					"C...C",
					"CCCCC",
					"AApAA",
					"AA.AA"},
			{ // y 7
					"HHS.H",
					"HH..H",
					"CCCCC",
					"CfffC",
					"CfKfC",
					"CfffC",
					"CCCCC",
					"AApAA",
					"AA.AA"},
			{ // y 8
					"..S..",
					".....",
					"f.f.f",
					".....",
					"f.K.f",
					".....",
					"f.f.f",
					".ppNN",
					"...NN"},
			{ // y 9
					"..S..",
					".....",
					"bbAbb",
					"btttb",
					"btStb",
					"btttb",
					"bbbbb",
					"...NN",
					"...NN"},
			{ // y 10
					"..S..",
					"..S..",
					"..S..",
					".....",
					"..p..",
					"..p..",
					"..p..",
					"..p..",
					"..pp."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_SALT = 1, PORT_SODIUM = 2, PORT_CHLORINE = 3, PORT_ENERGY = 4, PORT_REDSTONE = 5;

	/** Port parts and the face they work on, where the model draws them, as a reference-orientation {dx, dz} step out of the part ({0, 0} = every side). */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-2, -1, 0, PORT_SALT, 0, -1},
			{-3, -1, 8, PORT_SODIUM, 0, 1},
			{-1, -1, 8, PORT_CHLORINE, 0, 1},
			{0, 2, 1, PORT_ENERGY, 0, 0},       // the socket on the roof: upwards only (TileDownsCell)
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (the bottom of the vat); holds the machine. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-4, -1, 0}, new int[]{-2, 0, 4}, LAYERS, PORTS);

	private DownsCellStructure()
	{
	}
}
