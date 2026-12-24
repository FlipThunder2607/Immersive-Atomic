package immersiveatomic.common.multiblock;

/**
 * Hydrofluorinator, block by block: 9 deep x 11 long x 12 high, 581 blocks. Uranium dioxide powder becomes green salt in two
 * heated screw reactors, one over the other, against a stream of hot hydrofluoric acid. The powder comes in at the left end
 * (north), where the Reduction Unit's comes out, and goes up the bucket elevator; the salt leaves the silo at the right end
 * (south); the acid's vaporiser, the condenser and the dilute acid's tank stand at the back.
 *
 * Offsets are relative to the trigger (redstone engineering block, the foot of the electrical cabinet, hit with the hammer
 * on its back face), in the reference orientation (facing NORTH): the front is WEST, so the player stands west of the
 * structure looking east; back = east, left = north. dx grows east, dz grows south.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class HydrofluorinatorStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, N nickel sheetmetal (what is hot or holds fluorine), A aluminium sheetmetal, C copper
	 * sheetmetal (the heaters), T steel block, f steel fence, p fluid pipe, G generator, H heavy engineering, R redstone
	 * engineering (trigger), X radioactive handling, Q chemical engineering, b steel scaffolding slab (upper half), a air (the
	 * model's ladders: empty cells the player climbs in), . air (not checked). layer 0 is the bottom, row 0 the north end.
	 * Read from the build in the world "Saa S", x416..424, y4..15, z1286..1296 (23/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sSSXSSSSs",
					"sSSSSSSSQ",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSs",
					"sSSSSSSSQ",
					"sSSSSSSSs",
					"sSSXSSSSs"},
			{ // y 5
					"...X..TTf",
					".f...fTTp",
					"........f",
					".......HR",
					".......HH",
					".H...f.HH",
					"......TTf",
					"......TT.",
					".a...a...",
					".ssssfTT.",
					"..sXs.TTf"},
			{ // y 6
					"...X..NNf",
					".f...fNNp",
					"........f",
					".......HH",
					".......HH",
					".f...f.HH",
					"......NNf",
					"......NN.",
					".a...a...",
					".ssssfAA.",
					"..sXs.AAf"},
			{ // y 7
					"...S..CCf",
					".f...fCCp",
					".fNNNf..f",
					".fCCCf.HH",
					".fNNNf.HH",
					".fCCCf.HH",
					".fNNNfNNf",
					".fCCCfNN.",
					".fNNNf...",
					".sAAAfAA.",
					"..AAA.AAf"},
			{ // y 8
					"...S..NNf",
					".f.G.fNNp",
					"..NQN...f",
					"..CQC....",
					"..NQN....",
					".fCQCf...",
					"..NQN.NNf",
					"..CQC.NN.",
					".aNQNa...",
					".sAAAfAA.",
					"..AAA.AAf"},
			{ // y 9
					"...S..CCf",
					".f...fCCp",
					"..NNN...f",
					"..CCC....",
					"..NNN....",
					".fCCCf...",
					"..NNN.NNf",
					"..CCC.NN.",
					".aNNNa...",
					".sAAAfAA.",
					"..AAA.AAf"},
			{ // y 10
					"...S..NNf",
					"bfffffNNp",
					"bb...f..f",
					"bb.S.f...",
					"bb...f...",
					"bbffff...",
					"bb...fNNf",
					"bb...fNN.",
					"bb...f...",
					"bsffff...",
					"........f"},
			{ // y 11
					"...S....f",
					"ff...f..p",
					"f.NNN...f",
					"f.CCC....",
					"f.NNN....",
					"ffCCCf...",
					"f.NNN.NNf",
					"f.CCC.NN.",
					"f.NNNa...",
					"ff...f...",
					"........f"},
			{ // y 12
					"...S..spf",
					".f.G.fspp",
					"..NQN.spf",
					"..CQC.sp.",
					"..NQN.sp.",
					".fCQCfsp.",
					"..NQN.spf",
					"..CQCpsp.",
					"..NNNasp.",
					".f...fsp.",
					"......spf"},
			{ // y 13
					"...S.....",
					".f...f...",
					"..NNN....",
					"..CCC....",
					"..NNN....",
					".fCCCf...",
					"..NNN....",
					"..CCCppp.",
					"..NNNa...",
					".f...f...",
					"........."},
			{ // y 14
					"...S.....",
					".fffff...",
					".f.s.b...",
					".f.s.b...",
					".f.s.b...",
					".f.s.b...",
					".f.s.b...",
					".f.S.b...",
					".f.s.b...",
					".fffff...",
					"........."},
			{ // y 15
					"...S.....",
					"...Sff...",
					"...S.f...",
					"...S.f...",
					"...S.f...",
					"...S.f...",
					"...S.f...",
					"...S.f...",
					"...S.f...",
					"...Gff...",
					"........."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_POWDER = 1, PORT_SALT = 2, PORT_ACID = 3, PORT_DILUTE = 4, PORT_ENERGY = 5, PORT_REDSTONE = 6;

	/** Port parts and the face they work on, where the model draws them, as a reference-orientation {dx, dz} step out of the part ({0, 0} = every side). */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-5, -1, -3, PORT_POWDER, 0, -1},
			{-5, -1, 7, PORT_SALT, 0, 1},
			{0, -1, -2, PORT_ACID, 1, 0},
			{0, -1, 5, PORT_DILUTE, 1, 0},
			{0, 2, 1, PORT_ENERGY, 0, 0},       // the socket on the roof: upwards only (TileHydrofluorinator)
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (the lower reactor's middle); holds the machine. The front ladder and the back one, each across two cells. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-8, -1, -3}, new int[]{-5, 3, 2}, LAYERS, PORTS,
			new int[][]{{-7, 5, 0, 5}, {-7, 6, 0, 5}, {-3, 5, 0, 9}, {-3, 6, 0, 9}});

	private HydrofluorinatorStructure()
	{
	}
}
