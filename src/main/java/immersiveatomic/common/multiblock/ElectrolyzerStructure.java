package immersiveatomic.common.multiblock;

/**
 * Electrolyzer, block by block: 5 wide x 9 long x 5 high (the user's build of 21/12/2026, for the definitive model). On a
 * steel scaffolding and steel sheetmetal floor, two cell batteries (HV capacitors outside, copper sheetmetal inside: the
 * cells' plates) run side by side along the middle, the electrolyte tank (steel sheetmetal round
 * a chemical engineering core) over them. At the north end the
 * water tank (aluminium sheetmetal, slabs on top), the transformer-rectifier (generators) and, on the back corner, the electrical
 * panel (heavy engineering, the energy) with the trigger; the coolers (radiators) and gas separators (aluminium sheetmetal)
 * and the piping (fluid pipes) along the back and across the south end. Chemical engineering in the tank's core and on the three outlets.
 *
 * Offsets are relative to the trigger (redstone engineering block, second layer, on the back corner of the north end), in
 * the reference orientation (facing NORTH): the front is WEST, so the player stands west of the structure looking east;
 * right = south, back = east, left = north. dx grows east, dz grows south.
 * Ports (as the model draws them): water (or steam) and insulating oil in on the two light engineering blocks of the north
 * end, their north faces (water at the front, oil at the back); oxygen and hydrogen out on the chemical engineering blocks of
 * the south end, their south faces (oxygen at the front, hydrogen at the back); heavy water out on the one in the middle of
 * the back, its east face; energy ONLY into the top of the panel's upper heavy engineering block, where the model shows the
 * power plate (the block over it is left free for IE's connector); redstone on the trigger.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class ElectrolyzerStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, A aluminium sheetmetal, a aluminium sheetmetal slab, C copper sheetmetal, r radiator,
	 * H heavy engineering, l light engineering, R redstone engineering (trigger), G generator, c HV capacitor,
	 * p fluid pipe, Q chemical engineering, . air (not checked).
	 * layer 0 is the bottom, row 0 the north end, the first
	 * column the front (west).
	 * Read from the dev world "Saa S", x388..392, y4..8, z1246..1254 (24/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"slSls",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSQ",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sQSQs"},
			{ // y 5
					"AAGGR",
					"AAGGH",
					"cCCcr",
					"cCCcA",
					"cCCcA",
					"cCCcA",
					"cCCcr",
					"cCCcp",
					".pppp"},
			{ // y 6
					"AAGGH",
					"AAGGH",
					"cCCcr",
					"cCCcA",
					"cCCcA",
					"cCCcA",
					"cCCcr",
					"cCCc.",
					"....."},
			{ // y 7
					"aaGGH",
					"aaGGH",
					"SQQSp",
					"SQQSA",
					"SQQSA",
					"SQQSA",
					"SQQSp",
					"SQQS.",
					"....."},
			{ // y 8
					".....",
					".....",
					"ppppp",
					"....p",
					"....p",
					"....p",
					"....p",
					".....",
					"....."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_WATER = 1, PORT_OXYGEN = 2, PORT_HYDROGEN = 3, PORT_ENERGY = 4, PORT_REDSTONE = 5, PORT_OIL = 6, PORT_HEAVY_WATER = 7;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side). Faces follow the model's port marks (blue in, orange out).
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-3, -1, 0, PORT_WATER, 0, -1},
			{-1, -1, 0, PORT_OIL, 0, -1},
			{0, -1, 4, PORT_HEAVY_WATER, 1, 0},
			{-3, -1, 8, PORT_OXYGEN, 0, 1},
			{-1, -1, 8, PORT_HYDROGEN, 0, 1},
			{0, 2, 1, PORT_ENERGY, 0, 0},                      // only through its TOP (TileElectrolyzer), the model's power plate
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (copper sheetmetal in the middle of the batteries); holds the machine. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-4, -1, 0}, new int[]{-2, 0, 4}, LAYERS, PORTS);

	private ElectrolyzerStructure()
	{
	}
}
