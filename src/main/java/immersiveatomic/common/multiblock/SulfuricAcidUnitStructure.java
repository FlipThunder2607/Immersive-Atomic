package immersiveatomic.common.multiblock;

/**
 * Sulfuric Acid Unit, block by block: 5 deep x 9 long x 8 high, 202 blocks. The contact process from the left end (north) to the right:
 * the sulfur pit and its bucket elevator, the burner and boiler in one lying body (reinforced chromite bricks, then steel) under the
 * steam drum, the converter (steel) on its stand and the absorption tower (lead), with the acid pump and the cooler (lead) behind them.
 *
 * Offsets are relative to the trigger (redstone engineering block, at the cabinet's foot on the back, one block above
 * the floor; hit with the hammer), in the reference orientation (facing NORTH): the front is WEST, so the player stands
 * west of the structure looking east; right = south, back = east, left = north. dx grows east, dz grows south.
 * Ports, where the model draws them: sulfur (0,-1,2) in on the back, beside the melter; water (-1,-1,0) in on the
 * north end; sulfuric acid (-2,-1,8) out on the south end (the chemical engineering block), steam (0,-1,8) out beside
 * it; energy on the heavy engineering of the cabinet's top (0,2,1); redstone on the trigger.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class SulfuricAcidUnitStructure
{
	/**
	 * s steel scaffolding, S steel sheetmetal, L lead sheetmetal (what the acid runs through), K reinforced chromite bricks, P fluid pump,
	 * p fluid pipe, H heavy engineering, l light engineering, R redstone engineering (trigger), G generator, Q chemical engineering,
	 * . air (not checked). layer 0 is the bottom, row 0 the north end.
	 * Read from the build in the world "Saa S", x380..384, y4..11, z1246..1254 (24/12/2026).
	 */
	static final String[][] LAYERS = {
			{ // y 4
					"sSSls",
					"sSSSs",
					"sSSSl",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSSs",
					"sSSPs",
					"sSQSQ"},
			{ // y 5
					"SSSSR",
					"KKK.H",
					"KKKSS",
					"KKKGp",
					"SSSsp",
					"ssssp",
					"ssssp",
					"sssPp",
					"ssspp"},
			{ // y 6
					".G..H",
					"KKK.H",
					"KKKS.",
					"KKK.p",
					"SSSL.",
					"SSSL.",
					"SSSL.",
					"LLL..",
					"LLLp."},
			{ // y 7
					"...SH",
					"KKKSH",
					"KKKS.",
					"KKKpp",
					"SSSL.",
					"SSSL.",
					"SSSL.",
					"LLLp.",
					"LLLp."},
			{ // y 8
					".....",
					".S...",
					".S...",
					".S...",
					".p...",
					"SSSp.",
					"SSS..",
					"LLL..",
					"LLL.."},
			{ // y 9
					".....",
					".....",
					".....",
					".....",
					".p...",
					"SSSp.",
					"SSSp.",
					"LLLp.",
					"LLLp."},
			{ // y 10
					".....",
					".....",
					".....",
					".....",
					".p...",
					".p...",
					".p...",
					"LLL..",
					"LLL.."},
			{ // y 11
					".....",
					".....",
					".....",
					".....",
					".....",
					".....",
					".....",
					".p...",
					"....."},
	};

	public static final char TRIGGER = 'R';

	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_SULFUR = 1, PORT_WATER = 2, PORT_ACID = 3, PORT_STEAM = 4, PORT_ENERGY = 5, PORT_REDSTONE = 6;

	/**
	 * Port parts and the face they work on, as a reference-orientation {dx, dz} step out of the part
	 * ({0, 0} = every side). Faces follow the model's port marks (blue in, orange out).
	 */
	static final int[][] PORTS = {
			// dx, dy, dz, port, face dx, face dz
			{0, -1, 2, PORT_SULFUR, 1, 0},
			{-1, -1, 0, PORT_WATER, 0, -1},
			{-2, -1, 8, PORT_ACID, 0, 1},
			{0, -1, 8, PORT_STEAM, 0, 1},
			{0, 2, 1, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
	};

	/** Master part (the burner's back course, in the middle of the machine); holds the machine. */
	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-4, -1, 0}, new int[]{-3, 0, 3}, LAYERS, PORTS);

	private SulfuricAcidUnitStructure()
	{
	}
}
