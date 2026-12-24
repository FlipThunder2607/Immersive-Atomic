package immersiveatomic.common.multiblock;

/**
 * Deconversion Unit, block by block: 9 deep x 11 long x 11 high, 491 blocks. Depleted hexafluoride meets superheated steam in the
 * hydrolysis reactor on its tower; the powder falls into the rotary kiln, which runs along the machine through the electric furnace,
 * and leaves by the discharge hood. The gas goes through two candle filters to the condenser and comes out as hydrofluoric acid.
 *
 * Read from the build in the world (24/12/2026, x416..424 y4..14 z1311..1321).
 *
 * Offsets are relative to the trigger (redstone engineering block, the foot of the electrical cabinet, hit with the hammer
 * on its back face), in the reference orientation (facing NORTH): the front is WEST, so the player stands west of the
 * structure looking east; back = east, left = north. dx grows east, dz grows south.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class DeconversionUnitStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, N nickel sheetmetal (what is hot or holds fluorine), A aluminium sheetmetal, C copper
	 * sheetmetal (what heats), T steel block, f steel fence, p fluid pipe, G generator, H heavy engineering, L light engineering,
	 * B reinforced chromite bricks (round the furnace),
	 * R redstone engineering (trigger), X radioactive handling, Q chemical engineering, b steel scaffolding slab (upper half), a air
	 * (the empty column beside the model's ladder, which the player climbs in), . air (not checked). layer 0 is the bottom, row 0 the north end.
	 */
	static final String[][] LAYERS = {
			{ // layer 0
					"sQSSSSSSs",
					"sSSSSSSSQ",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sQSXSSSSs"},
			{ // layer 1
					"AfTTTf...",
					"A.TTT.TTp",
					"AaLLL.TT.",
					".s...fT..",
					"..TTTssHR",
					".HTTTssHH",
					"..TTTssHH",
					".....ss..",
					"..LLLLs..",
					"TTTTTGTTT",
					"TT.X...TT"},
			{ // layer 2
					"AfHHHf...",
					"A.HHH.NN.",
					"AaNNN.NN.",
					".sNNNfG..",
					"..BCBsAHH",
					"..BCBsAHH",
					"..BCBsAHH",
					"..NNNsA..",
					"..NNN.A..",
					"AAHHH.TAA",
					"AApppppAA"},
			{ // layer 3
					".fHHHf...",
					"pfHHHfNN.",
					".aNQNfNN.",
					".sNQNf...",
					"..CQCssHH",
					"..CQCssHH",
					"..CQCssHH",
					"..NQNss..",
					"..NQN....",
					"AAHHH..AA",
					"AA.....AA"},
			{ // layer 4
					".fHHHf...",
					"p.HHH.NN.",
					".aNNN.NN.",
					".sNNNf...",
					"..BCBAA..",
					"..BCBAA..",
					"..BCBAA..",
					"..NNNAA..",
					"..NNN....",
					"AAHHH..AA",
					"AA.....AA"},
			{ // layer 5
					".f...f...",
					"pppS...p.",
					".a.......",
					".s...f...",
					".....AA..",
					".....AA..",
					".....AA..",
					".....AA..",
					".........",
					".......AA",
					".......AA"},
			{ // layer 6
					".bNNNb...",
					".bNNNb.p.",
					".bbbbb...",
					".sbbbb...",
					".....AA..",
					".....AA..",
					".....AA..",
					".....AA..",
					".........",
					".......AA",
					".......AA"},
			{ // layer 7
					".fCCCf...",
					".fCCCf.p.",
					".f...f...",
					".fffff...",
					".....AA..",
					".....AA..",
					".....AA..",
					".....AA..",
					".........",
					".......AA",
					".......AA"},
			{ // layer 8
					"..NNN....",
					"..NNNppp.",
					"......p..",
					"......p..",
					".....AA..",
					".....AA..",
					".....AA..",
					".....AA..",
					".....p...",
					".....p.AA",
					".....ppAA"},
			{ // layer 9
					"..NNN....",
					"..NNN..p.",
					".........",
					".........",
					".....AA..",
					".....AA..",
					".....AA..",
					".....AA..",
					".........",
					".......AA",
					".......AA"},
			{ // layer 10
					".........",
					"......pp.",
					"......p..",
					"......p..",
					"......p..",
					"......p..",
					"......p..",
					".........",
					".........",
					".........",
					"........."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_UF6 = 1, PORT_STEAM = 2, PORT_HF = 3, PORT_OXIDE = 4, PORT_ENERGY = 5, PORT_REDSTONE = 6;

	/** Port parts and the face they work on, where the model draws them, as a reference-orientation {dx, dz} step out of the part ({0, 0} = every side). */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-7, -1, -4, PORT_UF6, 0, -1},
			{0, -1, -3, PORT_STEAM, 1, 0},
			{-7, -1, 6, PORT_HF, 0, 1},
			{-5, -1, 6, PORT_OXIDE, 0, 1},
			{0, 2, 1, PORT_ENERGY, 0, 0},       // the socket on the cabinet's roof: upwards only (TileDeconversionUnit)
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (the kiln's middle, in the furnace); holds the machine. The ladder up to the reactor's platform, across two cells. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-8, -1, -4}, new int[]{-5, 2, 1}, LAYERS, PORTS,
			new int[][]{{-7, -2, 0, 5}, {-7, -1, 0, 5}});

	private DeconversionUnitStructure()
	{
	}
}
