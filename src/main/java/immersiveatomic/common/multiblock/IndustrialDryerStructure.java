package immersiveatomic.common.multiblock;

/**
 * Industrial Dryer, block by block: 5 wide x 7 long x 4 high, 89 blocks. On a scaffolding floor with three furnace
 * heaters under it, the drying chamber (iron sheetmetal, two blocks wide, under a roof of iron slabs; the feed hopper
 * stands up from the roof as a full block) runs from the drive at the north end (generator beside the redstone
 * engineering, two radiators, power on the heavy engineering pair of the north-east corner) to the discharge at the
 * south end. Beside the chamber, the drum loading station: a conveyor runs the empty Concentrate Drums from the north
 * end, under steel slabs, to the discharge, where they are filled, and on under the steel slab at the south end. A
 * steel fence runs along the front. Along the back, the condensate tank (metal barrels); over the conveyor, a
 * radioactive handling block, and above the roof the vapour pipes and the condenser (radiator).
 *
 * Offsets are relative to the trigger (redstone engineering block, middle layer, hit with the hammer on its front face),
 * in the reference orientation (facing NORTH): the front is WEST, so the player stands west of the structure
 * looking east; right = south, back = east, left = north. dx grows east, dz grows south.
 * Ports, where the model draws them: wet concentrate (1,1,2) in through the feed hopper on the chamber's roof (the
 * slab beside it, (2,1,2), takes it too); empty drums (4,-1,1) in on the
 * back at the north end, onto the conveyor; yellowcake and full drums (2,-1,6) out on the south end, under the
 * discharge; process condensate (4,-1,5) out on the back, by the condensate tank; energy on the heavy engineering pair
 * of the north-east corner (4,-1..0,0).
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class IndustrialDryerStructure
{
	/**
	 * s steel scaffolding, l light engineering, H heavy engineering, R redstone engineering (trigger), G generator,
	 * r radiator, F furnace heater, B metal barrel, p fluid pipe, I iron sheetmetal, S steel sheetmetal, c conveyor, f steel fence,
	 * X radioactive handling (this mod's engineering block), a iron sheetmetal slab (lower), b steel sheetmetal slab (lower),
	 * T steel block, . air (not checked).
	 * layer 0 is the bottom, row 0 the north end.
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sTrrH",
					"sSSSl",
					"sFSSs",
					"sFSSs",
					"sFSSs",
					"sSSSl",
					"sXSls"},
			{ // y 5
					"RG..H",
					"fIIcb",
					"fIIcH",
					"fIIcB",
					"fIIcB",
					"fIIcB",
					"fIIbB"},
			{ // y 6
					".....",
					".aa..",
					".la..",
					".aa..",
					".aa.p",
					".aaX.",
					".aa.."},
			{ // y 7
					".....",
					".....",
					".....",
					".....",
					"..ppp",
					"...r.",
					"....."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_WET = 1, PORT_YELLOWCAKE = 2, PORT_CONDENSATE = 3, PORT_ENERGY = 4, PORT_REDSTONE = 5, PORT_DRUM = 6;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side). Faces follow the model's port marks (blue in, orange out).
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{2, 1, 2, PORT_WET, 0, 0},
			{1, 1, 2, PORT_WET, 0, 0},
			{4, -1, 1, PORT_DRUM, 1, 0},
			{2, -1, 6, PORT_YELLOWCAKE, 0, 1},
			{4, -1, 5, PORT_CONDENSATE, 1, 0},
			{4, -1, 0, PORT_ENERGY, 0, 0},
			{4, 0, 0, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (a roof slab in the middle of the drying chamber); draws the whole model. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{0, -1, 0}, new int[]{1, 1, 3}, LAYERS, PORTS);

	private IndustrialDryerStructure()
	{
	}
}
