package immersiveatomic.common.multiblock;

/**
 * Hydrofluoric Acid Kiln, block by block: 5 wide x 9 long x 5 high, 151 blocks (the user's build of 25/12/2026). On a
 * scaffolding and steel sheetmetal floor, the rotary kiln runs from the north end (feed) to the south end (discharge): a
 * drum of nickel sheetmetal (it stands hydrofluoric acid) round a chemical engineering core, with the heating coils (LV
 * coils) round its middle, the feed head (heavy engineering over steel blocks) at the north end with the fluorite elevator
 * (steel sheetmetal) behind it and the motor (generator) and gearbox (light engineering) beside them, the discharge head at
 * the south end; along the back the electrical cabinet (heavy engineering, the redstone engineering at its foot), the
 * condenser (nickel sheetmetal) and the hydrofluoric acid tank (nickel sheetmetal, slabs on top), and the gas line (fluid pipes).
 *
 * Offsets are relative to the trigger (redstone engineering block, at the cabinet's foot on the back, one block above the
 * floor; hit with the hammer), in the reference orientation (facing NORTH): the front is WEST, so the player stands west of
 * the structure looking east; right = south, back = east, left = north. dx grows east, dz grows south.
 * Ports, where the model draws them: fluorite (0,-1,-2) in at the elevator's foot and sulfuric acid (-3,-1,-2) in, both on
 * the feed end's north face; the Hydrofluorinator's dilute acid (0,-1,2) in on the back face; gypsum (-3,-1,6) and
 * hydrofluoric acid (-1,-1,6) out on the discharge end's south face; energy on top of the electrical cabinet (0,2,1);
 * redstone on the trigger.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class HFKilnStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, N nickel sheetmetal (the drum, the condenser, the acid tank),
	 * n nickel sheetmetal slab (lower), H heavy engineering, l light engineering,
	 * R redstone engineering (trigger), G generator (the motor), T steel block, L LV coil (the heating coils), p fluid pipe, Q chemical engineering (the acid-proof casing), . air (not checked).
	 * layer 0 is the bottom, row 0 the north end.
	 * Read from the dev world build, "Saa S", x380..384, y4..8, z1258..1266 (25/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sQSSl",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSQ",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"slSQs"},
			{ // y 5
					"TTTGS",
					"...l.",
					"lll.R",
					"LLL.H",
					"LLL.s",
					"LLL.s",
					"lll.s",
					"....N",
					"TTT.N"},
			{ // y 6
					"HHH.S",
					"NNNl.",
					"NNN.H",
					"LQL.H",
					"LQL.N",
					"LQL.N",
					"NQN.N",
					"NNN.n",
					"HHH.n"},
			{ // y 7
					"HHH.S",
					"NNN..",
					"NNN.H",
					"LLL.H",
					"LLL..",
					"LLL.p",
					"NNN.p",
					"NNN.p",
					"HHHpp"},
			{ // y 8
					".SSSS",
					".....",
					".....",
					".....",
					".....",
					".....",
					".....",
					".....",
					"....."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_FLUORITE = 1, PORT_ACID = 2, PORT_GYPSUM = 3, PORT_HF = 4, PORT_ENERGY = 5, PORT_REDSTONE = 6, PORT_DILUTE = 7;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side). Faces follow the model's port marks (blue in, orange out).
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{0, -1, -2, PORT_FLUORITE, 0, -1},
			{-3, -1, -2, PORT_ACID, 0, -1},
			{0, -1, 2, PORT_DILUTE, 1, 0},
			{-3, -1, 6, PORT_GYPSUM, 0, 1},
			{-1, -1, 6, PORT_HF, 0, 1},
			{0, 2, 1, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (the drum's core, in the middle of the machine); holds the machine. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-4, -1, -2}, new int[]{-3, 1, 2}, LAYERS, PORTS);

	private HFKilnStructure()
	{
	}
}
