package immersiveatomic.common.multiblock;

/**
 * Distiller, block by block: 5 deep x 9 long x 8 high, 177 blocks. Its boiler, lying at the left, boils what the pump brings and the column
 * parts it: distilled water and a little salt out of water, insulating oil out of bleached oil. The water or the oil comes in at the left end
 * (north), the steam at the back; the distillate (behind) and the salt (in front) leave at the right end (south).
 *
 * Offsets are relative to the trigger (redstone engineering block, the foot of the electrical cabinet, hit with the hammer
 * on its back face), in the reference orientation (facing NORTH): the front is WEST, so the player stands west of the
 * structure looking east; back = east, left = north. dx grows east, dz grows south.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class DistillerStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, N nickel sheetmetal (the boiler), C copper sheetmetal (the column's top), A aluminium sheetmetal (the tanks),
	 * P fluid pump, p fluid pipe, L light engineering, H heavy engineering, G generator (the salt screw's motor), R redstone engineering (trigger), . air (not checked).
	 * layer 0 is the bottom, row 0 the north end. Read from the build in the world "Saa S", x388..392, y4..11, z1258..1266 (25/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sLSSs",
					"PSSSs",
					"sSSSs",
					"sSSSL",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sLSLs"},
			{ // y 5
					"pNNNR",
					"PNNNH",
					"HNNN.",
					"L...p",
					"sSSSA",
					".SSSA",
					"s...p",
					"SSAAA",
					"SSAAA"},
			{ // y 6
					"pNNNH",
					".NNNH",
					"HNNNp",
					"G.p.p",
					"SSSSA",
					"SSSSA",
					"S....",
					"S.AAA",
					"S.AAA"},
			{ // y 7
					"p...H",
					"p.p.H",
					"p....",
					"p....",
					"pSSSp",
					".SSS.",
					".....",
					"..AAA",
					"..AAA"},
			{ // y 8
					".....",
					"..p..",
					"..p..",
					"..p..",
					".CCCp",
					".CCC.",
					".....",
					"...SS",
					"...SS"},
			{ // y 9
					".....",
					".....",
					".....",
					".....",
					".CCCp",
					".CCC.",
					".....",
					"...SS",
					"...SS"},
			{ // y 10
					".....",
					".....",
					".....",
					".....",
					".CCCp",
					".CCC.",
					".....",
					"...p.",
					"....."},
			{ // y 11
					".....",
					".....",
					".....",
					".....",
					"..p..",
					"..p..",
					"..p..",
					"..pp.",
					"....."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_FEED = 1, PORT_STEAM = 2, PORT_DISTILLATE = 3, PORT_SALT = 4, PORT_ENERGY = 5, PORT_REDSTONE = 6;

	/** Port parts and the face they work on, where the model draws them, as a reference-orientation {dx, dz} step out of the part ({0, 0} = every side). */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-3, -1, 0, PORT_FEED, 0, -1},
			{0, -1, 3, PORT_STEAM, 1, 0},
			{-1, -1, 8, PORT_DISTILLATE, 0, 1},
			{-3, -1, 8, PORT_SALT, 0, 1},
			{0, 2, 1, PORT_ENERGY, 0, 0},       // the socket on the roof: upwards only (TileDistiller)
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (the column's foot); holds the machine. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-4, -1, 0}, new int[]{-2, 0, 4}, LAYERS, PORTS);

	private DistillerStructure()
	{
	}
}
