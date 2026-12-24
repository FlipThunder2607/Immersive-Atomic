package immersiveatomic.common.multiblock;

/**
 * Reduction Unit, block by block: 9 deep x 11 long x 13 high, 547 blocks. Yellowcake becomes uranium dioxide powder in a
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
	 * engineering, b steel scaffolding slab (upper half), a air (the model's ladder: an empty cell the player climbs in), . air (not checked). layer 0 is the bottom, row 0 the north end.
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
					".fssTf..f",
					"..ssT.ssp",
					"..TTT.ss.",
					".f...f..f",
					"..TTT..HR",
					".HTTT..HH",
					"..TTT..HH",
					"as.A.f..f",
					"...ATT.TT",
					"...ATT.TT",
					".f.Xf...f"},
			{ // y 6
					".fccHf..f",
					"..ccH.hhp",
					"..SSH.hh.",
					".f...f..f",
					"..TTT..HH",
					"..TQT..HH",
					"..TTT..HH",
					"as.A.f..f",
					"...ASS.AA",
					"...ASS.AA",
					".f.Xf...f"},
			{ // y 7
					".f...f..f",
					"..AA..QQp",
					"..SS..QQ.",
					".f...f..f",
					"..NNN..HH",
					"..NQN..HH",
					"..NNN..HH",
					"as...f..f",
					"....AA.AA",
					"...SAA.AA",
					".f.Gf...f"},
			{ // y 8
					".fffff..f",
					".fAA.fQQp",
					".fSS.fQQ.",
					".fffff..f",
					"..CCCf...",
					"..CQCf...",
					"..CCCf...",
					"asffff..f",
					".f..AA.AA",
					".f.SAA.AA",
					".ffff...f"},
			{ // y 9
					".f...f..f",
					"........p",
					"..SS.....",
					".f...f..f",
					"..NNN....",
					"..NQN....",
					"..NNN....",
					"as...f..f",
					"....AA.AA",
					"...SAA.AA",
					".f..fpppf"},
			{ // y 10
					".f...f..f",
					"........p",
					"..SS.....",
					".f...f..f",
					"..CCC....",
					"..CQC....",
					"..CCC....",
					"as...f..f",
					"....AA.AA",
					"...SAA.AA",
					".f..f...f"},
			{ // y 11
					".fffff..f",
					".f...f..p",
					".fSS.f...",
					".fffff..f",
					"bbNNNf...",
					"bbNQNf...",
					"bbNNNf...",
					"bsffff..f",
					".f..f..AA",
					".f.Sf..AA",
					".ffff...f"},
			{ // y 12
					"..ll.fspf",
					"..GG..spp",
					"..SS..sp.",
					"..SS.fspf",
					"f.NNN.sp.",
					"f.NQN.sp.",
					"f.NNN.sp.",
					"f.....spf",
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
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-8, -1, -4}, new int[]{-5, 1, 1}, LAYERS, PORTS,
			new int[][]{{-8, 3, 0, 5}});

	private ReductionUnitStructure()
	{
	}
}
