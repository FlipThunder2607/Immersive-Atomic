package immersiveatomic.common.multiblock;

/**
 * Precipitation Unit, block by block: 5 wide x 9 long x 7 high, 145 blocks (the dev world build in save Saa S,
 * x401..405 y4..10 z1287..1295, read 23/12/2026). On a scaffolding and steel floor: the drum filter (radiators over an iron sheetmetal trough) at the
 * south end, the thickener (iron sheetmetal on steel fences) in the middle, the crystalliser (iron sheetmetal, chemical
 * engineering core, slabs on top) at the north end with the control panel in front of it, the electrical cabinet (heavy engineering,
 * redstone engineering trigger) at the south-east corner, the filtrate pump beside it.
 *
 * Offsets are relative to the trigger (redstone engineering block at x405 y5 z1294), in the reference orientation
 * (facing NORTH): the template is the world build as saved, rows north to south (dz), columns west to east (dx).
 * The front is WEST (dx -4); the back is EAST (dx 0). The hammer may hit any face: every turn is tried.
 * Ports, where the model draws them: purified solution (-2,-1,-7) in on the north face; precipitating agent (0,-1,-6)
 * in on the back (east); liquid (liquor or effluent) (0,-1,-3) out on the back; concentrate (-3,-1,1) out on the south
 * face, by the drum filter; energy on the cabinet's heavy engineering; redstone on the trigger.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class PrecipitationUnitStructure
{
	/**
	 * s steel scaffolding, l light engineering, H heavy engineering, R redstone engineering (trigger), G generator,
	 * S steel sheetmetal, I iron sheetmetal, a iron sheetmetal slab (lower half), f steel fence, r radiator, P fluid pump (either half), p fluid pipe,
	 * Q chemical engineering, . air (not checked).
	 * Layer 0 is the bottom, row 0 the north end, character 0 the west side.
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sSQSs", "sSSSl", "sSSSs", "sSSSs", "sSSSQ", "sSSSs", "sSSSP", "sSSSs", "slSSs"},
			{ // y 5
					".SSS.", "HSSSS", ".SSS.", ".f.f.", "..S.p", "..S..", ".f.fP", "lIIIR", "lIIIH"},
			{ // y 6
					".III.", ".IQIS", ".III.", ".III.", ".IlIp", ".IlI.", ".III.", "GrrrH", "GrrrH"},
			{ // y 7
					".III.", ".IQIS", ".III.", ".p...", ".pG..", "..G..", ".....", "....H", "....H"},
			{ // y 8
					".III.", ".IQIS", ".III.", ".....", ".....", ".....", ".....", ".....", "....."},
			{ // y 9
					".aaa.", ".alaS", ".aaa.", ".....", ".....", ".....", ".....", ".....", "....."},
			{ // y 10
					".....", "..G..", "..p..", ".....", ".....", ".....", ".....", ".....", "....."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_SOLUTION = 1, PORT_AGENT = 2, PORT_EFFLUENT = 3, PORT_CONCENTRATE = 4, PORT_ENERGY = 5,
			PORT_REDSTONE = 6;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side). Faces follow the model's port marks (blue in, orange out).
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-2, -1, -7, PORT_SOLUTION, 0, -1},
			{0, -1, -6, PORT_AGENT, 1, 0},
			{0, -1, -3, PORT_EFFLUENT, 1, 0},
			{-3, -1, 1, PORT_CONCENTRATE, 0, 1},
			{0, 1, 0, PORT_ENERGY, 0, 0},
			{0, 2, 0, PORT_ENERGY, 0, 0},
			{0, 0, 1, PORT_ENERGY, 0, 0},
			{0, 1, 1, PORT_ENERGY, 0, 0},
			{0, 2, 1, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** The master is the crystalliser's chemical engineering core; it draws the whole model. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-4, -1, -7}, new int[]{-2, 2, -6}, LAYERS, PORTS);

	private PrecipitationUnitStructure()
	{
	}
}
