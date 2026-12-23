package immersiveatomic.common.multiblock;

/**
 * Chemical Processing Unit, block by block: 4 wide x 4 deep x 7 high, 84 blocks (17/12/2026: the agitator's motor, two
 * generators, stands on the lid). On a scaffolding and steel
 * sheetmetal floor: the reactor (iron sheetmetal, chemical
 * engineering core) between its portal's legs (steel fences), the agitator's motor on its
 * lid, the slurry pump (IE fluid pump) and the instrument panel (heavy engineering) at the front, the bucket elevator (steel
 * sheetmetal) and the electric cabinet (redstone and heavy engineering) at the back, the vapour header (fluid pipes) above.
 *
 * Offsets are relative to the trigger (redstone engineering block, the cabinet's foot at the back right, one block above
 * the floor; hit with the hammer), in the reference orientation (facing NORTH): the front is WEST, so the player stands
 * west of the structure looking east; right = south, back = east, left = north. dx grows east, dz grows south.
 * Ports: water (-1,-1,-3) and recycled liquor (-2,-1,-3, chemical engineering) in on the left, uranium powder (0,-1,-2) and reagent (0,-1,-1) in at the back, slurry
 * (-3,-1,-2) out at the front (chemical engineering), energy on the cabinet's top (0,1,0), redstone on the trigger.
 * Machines standing side by side, its width (dz) apart and turned the same way, join (see TileChemicalProcessor).
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class ChemicalProcessorStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, b its slab (lower half), I iron sheetmetal, F steel fence, l light
	 * engineering, H heavy engineering, R redstone engineering (trigger), G generator, Q chemical engineering, P fluid
	 * pump (either half), p fluid pipe, . air (not checked).
	 * layer 0 is the bottom, row 0 the left side.
	 * Read from the build in the world "Saa S", x401..404, y4..10, z1246..1249 (23/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"PQls",
					"QSSl",
					"sSSl",
					"ssss"},
			{ // y 5
					"PFFS",
					"IQIb",
					"IQIb",
					"HFFR"},
			{ // y 6
					".FFS",
					"IQI.",
					"IQI.",
					".FFH"},
			{ // y 7
					".FFS",
					"IQI.",
					"IQI.",
					".FF."},
			{ // y 8
					".FFS",
					"IQI.",
					"IQI.",
					".FF."},
			{ // y 9
					"bbbS",
					"bllp",
					"bllp",
					"bbbp"},
			{ // y 10
					"....",
					".G..",
					".G..",
					"...."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_WATER = 1, PORT_URANIUM = 2, PORT_REAGENT = 3, PORT_SLURRY = 4, PORT_ENERGY = 5, PORT_REDSTONE = 6, PORT_EFFLUENT = 7;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side), where the model draws them.
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-1, -1, -3, PORT_WATER, 0, -1},
			{-2, -1, -3, PORT_EFFLUENT, 0, -1},
			{0, -1, -2, PORT_URANIUM, 1, 0},
			{0, -1, -1, PORT_REAGENT, 1, 0},
			{-3, -1, -2, PORT_SLURRY, -1, 0},
			{0, 1, 0, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (a block of the reactor, in the middle of the structure); holds the machine. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-3, -1, -3}, new int[]{-2, 1, -2}, LAYERS, PORTS);

	private ChemicalProcessorStructure()
	{
	}
}
