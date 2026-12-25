package immersiveatomic.common.multiblock;

/**
 * Industrial Dryer, block by block: 6 deep x 9 long x 6 high, 189 blocks. The drying chamber lies along the front over its three
 * heaters; the bucket elevator behind it lifts the wet concentrate to the feed screw; the fan draws the vapour through the scrubber
 * and the condenser at the back, right. Between them the drums' conveyor runs from the left end (north), under the filling hood, to
 * the right end (south).
 *
 * Offsets are relative to the trigger (redstone engineering block, the foot of the electrical cabinet, hit with the hammer
 * on its back face), in the reference orientation (facing NORTH): the front is WEST, so the player stands west of the
 * structure looking east; back = east, left = north. dx grows east, dz grows south.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class IndustrialDryerStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, I iron sheetmetal, L light engineering, H heavy engineering, R redstone engineering
	 * (trigger), G generator, F furnace heater, p fluid pipe, P fluid pump, X radioactive handling, c conveyor, . air (not checked).
	 * layer 0 is the bottom, row 0 the north end.
	 * Read from the build in the world "Saa S", x401..406, y4..9, z1289..1297 (24/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sSSLSL",
					"sSSSSs",
					"sSSSSX",
					"sSSSSs",
					"sSSSPs",
					"sSSSSs",
					"sSSSLL",
					"sSSSSs",
					"sSSLSL"},
			{ // y 5
					"Hssc.p",
					"sssc.G",
					"FFFc.S",
					"sssc.R",
					"FFFcPH",
					"ssscII",
					"FFFcII",
					"ssscII",
					"ssscII"},
			{ // y 6
					".Gpppp",
					"III...",
					"IXI..S",
					"IXI..H",
					"IXI..H",
					"IXI.II",
					"IXI.II",
					"III.II",
					"GXX.II"},
			{ // y 7
					"......",
					"III...",
					"III..S",
					"III..H",
					"III..H",
					"III.II",
					"III.II",
					"III.II",
					"....II"},
			{ // y 8
					"......",
					"......",
					".X...S",
					"......",
					"......",
					".G....",
					".Lpppp",
					"......",
					"......"},
			{ // y 9
					"......",
					"......",
					".SSSSS",
					"......",
					"......",
					"......",
					"......",
					"......",
					"......"},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. PORT_BELT is the conveyor's far end: only the full drums leave there. */
	public static final int PORT_NONE = 0, PORT_WET = 1, PORT_YELLOWCAKE = 2, PORT_WATER = 3, PORT_ENERGY = 4, PORT_REDSTONE = 5, PORT_DRUM = 6, PORT_STEAM = 7, PORT_SOLUTION = 8, PORT_BELT = 9;

	/** Port parts and the face they work on, where the model draws them, as a reference-orientation {dx, dz} step out of the part ({0, 0} = every side). */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{-2, -1, -3, PORT_DRUM, 0, -1},
			{-2, 0, -3, PORT_DRUM, 0, -1},          // a conveyor that ends at the machine's own
			{0, -1, -3, PORT_STEAM, 1, 0},
			{0, -1, -1, PORT_WET, 1, 0},
			{0, -1, 3, PORT_SOLUTION, 1, 0},
			{-2, -1, 5, PORT_YELLOWCAKE, 0, 1},
			{-2, 0, 5, PORT_BELT, 0, 1},            // a conveyor that goes on from it
			{0, -1, 5, PORT_WATER, 0, 1},
			{0, 2, 1, PORT_ENERGY, 0, 0},           // the socket on the roof: upwards only (TileIndustrialDryer)
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (in the middle of the drying chamber); holds the machine and draws the whole model. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-5, -1, -3}, new int[]{-4, 1, 1}, LAYERS, PORTS);

	private IndustrialDryerStructure()
	{
	}
}
