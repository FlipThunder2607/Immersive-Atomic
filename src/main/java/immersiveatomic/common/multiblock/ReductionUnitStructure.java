package immersiveatomic.common.multiblock;

/**
 * Reduction Unit, block by block: 9 deep x 11 long x 13 high, 531 blocks. Yellowcake becomes uranium dioxide powder in a
 * bed of hot hydrogen. The Concentrate Drums come in at the left end (north) on a conveyor, a hoist tips them into the
 * hopper, a bucket elevator feeds the fluidised bed reactor in the middle, the powder leaves through the screw cooler at
 * the right end (south), and the gas goes through the cyclone and the filter to the water condenser at the back.
 *
 * Offsets are relative to the trigger (redstone engineering block, the foot of the electrical cabinet, hit with the hammer
 * on its back face), in the reference orientation (facing NORTH): the front is WEST, so the player stands west of the
 * structure looking east; back = east, left = north. dx grows east, dz grows south.
 * Ports, where the model draws them: full drums (-5,-1,-4) in and empty drums (-6,-1,-4) out on the north face; the powder
 * (-5,-1,6) out on the south face; hydrogen (0,-1,-3) in and water (0,-1,3) out on the east (back) face; energy on the
 * cabinet's roof (0,2,1).
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class ReductionUnitStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, N nickel sheetmetal (the hot vessels), A aluminium sheetmetal, C copper
	 * sheetmetal (the heating coil), T steel block, f steel fence, c conveyor, h furnace heater, p fluid pipe, l light
	 * engineering, G generator, H heavy engineering, R redstone engineering (trigger), X radioactive handling, Q chemical
	 * engineering, L metal ladder (up to the reactor's walkway), . air (not checked). layer 0 is the bottom, row 0 the north end.
	 * Read from the build in the world "Saa S", x416..424, y4..16, z1275..1285 (23/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sSXXSSSSs",
					"sSSSSSSSQ",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSQ",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSXSSSSs"},
			{ // y 5
					".sssTs..f",
					"..ssT.ssp",
					"..TTT.ss.",
					".s...s..f",
					"..TTT..HR",
					".HTTT..HH",
					"..TTT..HH",
					"LsAA.s..f",
					"..AATT.TT",
					"..AATT.TT",
					".s.X.s..f"},
			{ // y 6
					".sccHs..f",
					"..ccH.hhp",
					"..SSH.hh.",
					".s...s..f",
					"..TTT..HH",
					"..TQT..HH",
					"..TTT..HH",
					"LsAA.s..f",
					"..AASS.AA",
					"..AASS.AA",
					".s.X.s..f"},
			{ // y 7
					".s...s..f",
					"..AA..QQp",
					"..SS..QQ.",
					".s...s..f",
					"..NNN..HH",
					"..NQN..HH",
					"..NNN..HH",
					"Ls...s..f",
					"....AA.AA",
					"...SAA.AA",
					".s.G.s..f"},
			{ // y 8
					".s...s..f",
					"..AA..QQp",
					"..SS..QQ.",
					".s...s..f",
					"..CCC....",
					"..CQC....",
					"..CCC....",
					"Ls...s..f",
					"....AA.AA",
					"...SAA.AA",
					".s...s..f"},
			{ // y 9
					".s...s..f",
					"........p",
					"..SS.....",
					".s...s..f",
					"..NNN....",
					"..NQN....",
					"..NNN....",
					"Ls...s..f",
					"....AA.AA",
					"...SAApAA",
					".s...s..f"},
			{ // y 10
					".s...s..f",
					"........p",
					"..SS.....",
					".s...s..f",
					"..CCC....",
					"..CQC....",
					"..CCC....",
					"Ls...s..f",
					"....AA.AA",
					"...SAA.AA",
					".s...s..f"},
			{ // y 11
					".sssss..f",
					".s...s..p",
					".sSS.s...",
					".sssss..f",
					"ssNNNs...",
					"ssNQNs...",
					"ssNNNs...",
					".sssss..f",
					".s...s.AA",
					".s.S.s.AA",
					".sssss..f"},
			{ // y 12
					"..ll..spf",
					"..GG..spp",
					"..SS..sp.",
					"..SS..spf",
					"..NNN.sp.",
					"..NQN.sp.",
					"..NNN.sp.",
					"......spf",
					"..NNNppp.",
					"..NNN.sp.",
					"......spf"},
			{ // y 13
					".........",
					".........",
					"..ll.....",
					"..GG.....",
					"..NNN....",
					"..NQN....",
					"..NNN....",
					".........",
					"..NNNp...",
					"..NNN....",
					"........."},
			{ // y 14
					".........",
					".........",
					".........",
					".........",
					"..NNN....",
					"..NQN....",
					"..NNN....",
					".........",
					"..NNNp...",
					"..NNNp...",
					"........."},
			{ // y 15
					".........",
					".........",
					".........",
					".........",
					"..NNN....",
					"..NNN....",
					"..NNN....",
					".........",
					".........",
					"...S.....",
					"........."},
			{ // y 16
					".........",
					".........",
					".........",
					".........",
					".........",
					"...S.....",
					"...S.....",
					"...S.....",
					"...S.....",
					"...S.....",
					"........."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_DRUMS = 1, PORT_EMPTIES = 2, PORT_POWDER = 3, PORT_HYDROGEN = 4, PORT_WATER = 5, PORT_ENERGY = 6, PORT_REDSTONE = 7;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side). Faces follow the model's port marks (blue in, orange out).
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-5, -1, -4, PORT_DRUMS, 0, -1},
			{-6, -1, -4, PORT_EMPTIES, 0, -1},
			{-5, -1, 6, PORT_POWDER, 0, 1},
			{0, -1, -3, PORT_HYDROGEN, 1, 0},
			{0, -1, 3, PORT_WATER, 1, 0},
			{0, 2, 1, PORT_ENERGY, 0, 0},       // the socket on the roof: upwards only (TileReductionUnit)
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (the reactor's core, over its foot); holds the machine. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-8, -1, -4}, new int[]{-5, 1, 1}, LAYERS, PORTS);

	private ReductionUnitStructure()
	{
	}
}
