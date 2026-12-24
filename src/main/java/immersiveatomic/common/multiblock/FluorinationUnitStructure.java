package immersiveatomic.common.multiblock;

/**
 * Fluorination Unit, block by block: 9 deep x 11 long x 13 high, 528 blocks. Green salt burns in fluorine and becomes uranium
 * hexafluoride. The salt comes in at the left end (north), where the Hydrofluorinator's comes out, and goes up the bucket
 * elevator to the flame reactor; the fluorine is made on the spot in three electrolysis cells at the front left, fed by the
 * transformer and the rectifier behind them; the hexafluoride freezes in two cold traps and leaves at the right end (south).
 *
 * Offsets are relative to the trigger (redstone engineering block, the foot of the electrical cabinet, hit with the hammer
 * on its back face), in the reference orientation (facing NORTH): the front is WEST, so the player stands west of the
 * structure looking east; back = east, left = north. dx grows east, dz grows south.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class FluorinationUnitStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, N nickel sheetmetal (what is hot or holds fluorine), A aluminium sheetmetal, C copper
	 * sheetmetal (the heaters), I iron sheetmetal, T steel block, f steel fence, p fluid pipe, r radiator, G generator, H heavy
	 * engineering, L light engineering, R redstone engineering (trigger), X radioactive handling, Q chemical engineering, b steel
	 * scaffolding slab (upper half), a air (the model's ladder: empty cells the player climbs in), . air (not checked).
	 * layer 0 is the bottom, row 0 the north end. Read from the build in the world "Saa S", x416..424, y4..16, z1297..1307 (23/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sSSXSSSSs",
					"sSSSSSSSQ",
					"sSSSSSSSs",
					"sSSSSSSSL",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSQ",
					"sSSSSSSSs",
					"sXSXSSSSs"},
			{ // y 5
					"NN.XHGGGf",
					"NN.SHGGGp",
					"NN.G.rrr.",
					".f...f..f",
					"..sss..HR",
					".Hsss..HH",
					"aasss..HH",
					".s.A.f..f",
					"AA.A.TT..",
					"AA.A.TTTT",
					"AA.X.TT.f"},
			{ // y 6
					"NN.XHGGGf",
					"NN.SHGGGp",
					"NN...rrr.",
					".f...f..f",
					"..TTT..HH",
					"..TTT..HH",
					"aaTTT..HH",
					".s.A.f..f",
					"AA.A.AA..",
					"AA.A.AAAA",
					"AA.X.AA.f"},
			{ // y 7
					"NN..HGGGf",
					"NN.SHGGGp",
					"NN...rrr.",
					".f...f..f",
					"..NNN..HH",
					"..NQN..HH",
					"aaNNN..HH",
					".s...f..f",
					".ppppAA..",
					".....AAAA",
					"...G.AA.f"},
			{ // y 8
					".p..HGGGf",
					".p.SHGGGp",
					".p...rrr.",
					".fffff..f",
					".fNNNf...",
					".fNQNf...",
					"afNNNf...",
					".sffff..f",
					".....AA..",
					".....AAAA",
					".....AA.f"},
			{ // y 9
					"........f",
					"...S.IIIp",
					".pppppppp",
					".f...f..f",
					"..NNN....",
					"..NQN....",
					"aaNNN....",
					".s...f..f",
					".....AA..",
					".....AAAA",
					".....AA.f"},
			{ // y 10
					"........f",
					"...S....p",
					"...p.....",
					".f...f..f",
					"..NNN....",
					"..NQN....",
					"aaNNN....",
					".s...f..f",
					".........",
					".....p.AA",
					"........f"},
			{ // y 11
					"........f",
					"...S....p",
					"...p.....",
					".bbbbb..f",
					".bNNNb...",
					".bNQNb...",
					"abNNNb...",
					".sbbbb..f",
					".....b...",
					".....ppAA",
					"........f"},
			{ // y 12
					"......spf",
					"...S..spp",
					"...p..sp.",
					".fffffspf",
					".fNNNfsp.",
					".fNQNfsp.",
					".fNNNfsp.",
					".fffffspf",
					"......sp.",
					"......sp.",
					"......spf"},
			{ // y 13
					".........",
					"...S.....",
					"...p.....",
					".........",
					"..CCC....",
					"..CQC....",
					"..CCC....",
					".........",
					".........",
					".........",
					"........."},
			{ // y 14
					".........",
					"...S.....",
					"...p.....",
					"...p.....",
					"..NNN....",
					"..NQN....",
					"..NNN....",
					".........",
					".........",
					".........",
					"........."},
			{ // y 15
					".........",
					"...S.....",
					".........",
					".........",
					"..SSS....",
					"..SQS....",
					"..SSS....",
					".........",
					".........",
					".........",
					"........."},
			{ // y 16
					".........",
					"...S.....",
					"...S.....",
					"...S.....",
					"..NNN....",
					"..NNN....",
					"..NNN....",
					".........",
					".........",
					".........",
					"........."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_SALT = 1, PORT_ACID = 2, PORT_OIL = 3, PORT_HEXAFLUORIDE = 4, PORT_HYDROGEN = 5, PORT_ASH = 6, PORT_ENERGY = 7, PORT_REDSTONE = 8;

	/** Port parts and the face they work on, where the model draws them, as a reference-orientation {dx, dz} step out of the part ({0, 0} = every side). */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-5, -1, -4, PORT_SALT, 0, -1},
			{0, -1, -3, PORT_ACID, 1, 0},
			{0, -1, -1, PORT_OIL, 1, 0},
			{0, -1, 4, PORT_HYDROGEN, 1, 0},
			{-7, -1, 6, PORT_HEXAFLUORIDE, 0, 1},
			{-5, -1, 6, PORT_ASH, 0, 1},
			{0, 2, 1, PORT_ENERGY, 0, 0},       // the socket on the cabinet's roof: upwards only
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (the flame reactor's middle); holds the machine. The ladder at the front of the reactor: the cells before it, where the climber stands, and its own. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-8, -1, -4}, new int[]{-5, 3, 1}, LAYERS, PORTS,
			new int[][]{{-8, 2, 0, 6}, {-7, 2, 0, 6}});

	private FluorinationUnitStructure()
	{
	}
}
