package immersiveatomic.common.multiblock;

/**
 * Neutralizer, block by block: 5 deep x 9 long x 7 high, 149 blocks. It neutralizes the plant's effluents and spent acids with
 * quicklime, one at a time, in an open vat with two paddle shafts; a spiral takes the solids out of it, up an inclined trough.
 * The residue comes in at the left end (north), the lime at the back, the liquid and the solids leave at the right end (south).
 *
 * Offsets are relative to the trigger (redstone engineering block, the foot of the electrical cabinet, hit with the hammer
 * on its back face), in the reference orientation (facing NORTH): the front is WEST, so the player stands west of the
 * structure looking east; back = east, left = north. dx grows east, dz grows south.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class NeutralizerStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, N nickel sheetmetal (the vat and the screw, wet with fluorinated effluent), I iron sheetmetal (the lime silo), A aluminium sheetmetal (the tanks), P fluid pump, p fluid pipe, f steel fence, L light engineering,
	 * H heavy engineering, G generator, R redstone engineering (trigger), Q chemical engineering, b / t nickel sheetmetal slab,
	 * the lower / the upper half, . air (not checked). layer 0 is the bottom, row 0 the north end.
	 * Read from the build in the world "Saa S", x380..384, y4..10, z1289..1297 (24/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"PSSQs",
					"sSSSs",
					"sSSSQ",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"PSSSs",
					"sSSSs",
					"QSQSs"},
			{ // y 5
					"PAA..",
					"sNNN.",
					"sNQNp",
					"HNQN.",
					"pNNN.",
					"p....",
					"Pf.f.",
					"A.S.R",
					"A.S.H"},
			{ // y 6
					".p...",
					"LNNN.",
					"GN.Np",
					".N.N.",
					"pNbN.",
					".ttt.",
					".f.f.",
					"A...H",
					"A...H"},
			{ // y 7
					".p...",
					".fGf.",
					"..L.p",
					".f.f.",
					".b.b.",
					".N.N.",
					".NNN.",
					".tttH",
					"....H"},
			{ // y 8
					".....",
					".III.",
					".ILIp",
					".III.",
					".....",
					".....",
					".b.b.",
					".NNN.",
					"....."},
			{ // y 9
					".....",
					".III.",
					".IIIp",
					".III.",
					".....",
					".....",
					"..G..",
					"..L..",
					"....."},
			{ // y 10
					".....",
					".....",
					"..ppp",
					".....",
					".....",
					".....",
					".....",
					".....",
					"....."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_RESIDUE = 1, PORT_LIME = 2, PORT_LIQUID = 3, PORT_SOLID = 4, PORT_ENERGY = 5, PORT_REDSTONE = 6;

	/** Port parts and the face they work on, where the model draws them, as a reference-orientation {dx, dz} step out of the part ({0, 0} = every side). */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-1, -1, -7, PORT_RESIDUE, 0, -1},
			{0, -1, -5, PORT_LIME, 1, 0},
			{-4, -1, 1, PORT_LIQUID, 0, 1},
			{-2, -1, 1, PORT_SOLID, 0, 1},
			{0, 2, 1, PORT_ENERGY, 0, 0},       // the socket on the roof: upwards only (TileNeutralizer)
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (the core under the vat); holds the machine. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-4, -1, -7}, new int[]{-2, 0, -4}, LAYERS, PORTS);

	private NeutralizerStructure()
	{
	}
}
