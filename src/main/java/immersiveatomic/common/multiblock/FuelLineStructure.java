package immersiveatomic.common.multiblock;

/**
 * The fuel line machines (line 3), block by block: the Reconversion Unit, the Pellet Press and the Sintering Furnace. They
 * share one base (the user's BASE multiblock, 22/11/2026), 4 deep x 7 wide (the Reconversion Unit grew to 9, 06/12/2026, the Pellet Press, 09/12/2026):
 * <ul>
 * <li>front row: steel scaffolding, with the display (control engineering) on top of its middle;</li>
 * <li>two rows of precision engineering in the middle; the BACK one's end blocks are the product ports: in at the left end,
 * out at the right end (the user, 22/11: "as portas ficam em 369");</li>
 * <li>back row from the left: redstone engineering (the trigger, the redstone port) with the PC link (control engineering)
 * and the energy block (heavy engineering, energy only through its top) over it, steel scaffolding, three heavy
 * engineering blocks (supply in or by-product out), steel scaffolding twice.</li>
 * </ul>
 * Offsets are relative to the trigger, in the reference orientation (facing NORTH): the front is WEST, the player stands
 * west of the structure looking east; left = north, right = south, back = east. dx grows east (front -1..-3 .. back 0),
 * dz grows south (left 0 .. right 6). Read from the dev world "Saa S" (22/11/2026): x367..370, y4.., the Reconversion
 * Unit at z1246..1252, the Pellet Press at z1258..1266, the Sintering Furnace at z1266..1272.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class FuelLineStructure
{
	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_ITEM_IN = 1, PORT_ITEM_OUT = 2, PORT_FLUID = 3, PORT_ENERGY = 4, PORT_REDSTONE = 5,
			PORT_DATA = 6, PORT_DISPLAY = 7,
			/** The Modular Assembly Station's own: modules and jigs in, worn modules out, by-products out, fluid out. */
			PORT_MODULE_IN = 8, PORT_WORN_OUT = 9, PORT_BYPRODUCT_OUT = 10, PORT_FLUID_OUT = 11,
			/** Modules both ways (the grey port): new ones in, worn ones out. */
			PORT_MODULES = 12,
			/** The Acheson Furnace's supplies (coke), apart from its materials. */
			PORT_SUPPLY_IN = 13,
			/** The transformer's insulating oil, apart from the process fluids. */
			PORT_OIL = 14;

	/** Ports shared by the three (the base): dx, dy, dz, port, face dx, face dz ({0, 0} = every side). */
	static final int[][] PORTS = {
			{-1, 0, 0, PORT_ITEM_IN, 0, -1},
			{-1, 0, 6, PORT_ITEM_OUT, 0, 1},
			{0, 0, 2, PORT_FLUID, 1, 0},
			{0, 0, 3, PORT_FLUID, 1, 0},
			{0, 0, 4, PORT_FLUID, 1, 0},
			{0, 2, 0, PORT_ENERGY, 0, 0},              // only through its TOP (the model's power plate)
			{0, 0, 0, PORT_REDSTONE, 0, 0},
			{0, 1, 0, PORT_DATA, 1, 0},
			{-3, 1, 3, PORT_DISPLAY, -1, 0},
	};

	/**
	 * The station's ports (the user, 22/11/2026, from the model's hatches): materials in at the left end, products out at the right
	 * end (the back middle row); at the back, the three middle heavy engineering blocks, as one stands BEHIND it: left (dz 4)
	 * by-products and worn modules out, middle (dz 3) fluid in, right (dz 2) modules in. The jig goes in only by hand.
	 */
	static final int[][] STATION_PORTS = {
			{-1, 0, 0, PORT_ITEM_IN, 0, -1},
			{-1, 0, 6, PORT_ITEM_OUT, 0, 1},
			{0, 0, 2, PORT_MODULE_IN, 1, 0},
			{0, 0, 3, PORT_FLUID, 1, 0},
			{0, 0, 4, PORT_BYPRODUCT_OUT, 1, 0},
			{0, 2, 0, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
			{0, 1, 0, PORT_DATA, 1, 0},
	};

	/**
	 * The Reconversion Unit's ports (the user, 06/12/2026, from the model's hatches): at the left end the enriched hexafluoride
	 * (under its autoclave) and, behind it, the empty powder drums; the powder or the full drums out at the right end; at the
	 * back steam (dz 2), hydrogen (dz 3), lubricating oil (dz 5) and the modules, both ways (dz 7).
	 * The hydrofluoric acid outlet is next to the product outlet on the right end.
	 */
	static final int[][] RECONVERSION_PORTS = {
			{-2, 0, 0, PORT_FLUID, 0, -1},
			{-1, 0, 0, PORT_ITEM_IN, 0, -1},
			{-2, 0, 8, PORT_FLUID_OUT, 0, 1},
			{-1, 0, 8, PORT_ITEM_OUT, 0, 1},
			{0, 0, 2, PORT_FLUID, 1, 0},
			{0, 0, 3, PORT_FLUID, 1, 0},
			{0, 0, 5, PORT_FLUID, 1, 0},
			{0, 0, 7, PORT_MODULES, 1, 0},
			{0, 2, 0, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
			{0, 1, 0, PORT_DATA, 1, 0},
			{-3, 1, 3, PORT_DISPLAY, -1, 0},
	};

	/**
	 * s steel scaffolding, P precision engineering, R redstone engineering (trigger), H heavy engineering, l light engineering,
	 * G generator, K control engineering, b steel sheetmetal slab, A aluminium sheetmetal, C copper sheetmetal, L lead sheetmetal, N nickel sheetmetal,
	 * T steel sheetmetal, I iron sheetmetal, c LV coil,
	 * m lead sheetmetal slab, S steel block, g steel block slab, Y leaded glass, F furnace heater, f steel fence, p fluid pipe,
	 * v conveyor (any direction), r radiator, u fluid pump (IE's, two high: one pump takes both), . air (not checked).
	 * layers[dy][dz].charAt(dx + 3): layer 0 the bottom, row 0 the left (north) end, the first column the front (west).
	 */
	/** 4 x 9 (the user's longer build, 06/12/2026: the powder silo and the oil tank came in), "Saa S" x367..370 y4..7 z1246..1254. */
	public static final FuelLineStructure RECONVERSION = new FuelLineStructure("reconversion_unit", new String[][]{
			{"sPPR", "sPPs", "sPPH", "sPPH", "sPPH", "sPPH", "sPPs", "sPPH", "sPPs"},
			{"TNNK", "TNNG", ".SST", "KSS.", ".SST", ".TTT", ".TTu", ".YPN", ".YPT"},
			{"TNNH", "TNN.", ".ccb", ".TT.", ".ccb", ".AAT", ".AAu", ".YPN", ".YPT"},
			{"....", "....", ".NNp", ".TTp", ".NNp", ".AAp", ".AAp", ".bbN", ".bbT"}}, RECONVERSION_PORTS);

	/**
	 * The Pellet Press' ports (the user, 09/12/2026): one way in at the left end (powder or drums) and one out at the right
	 * end (pellets and empty drums); at the back the oil (under its tank) and the modules, both ways.
	 */
	static final int[][] PELLET_PRESS_PORTS = {
			{-2, 0, 0, PORT_ITEM_IN, 0, -1},
			{-2, 0, 8, PORT_ITEM_OUT, 0, 1},
			{0, 0, 5, PORT_FLUID, 1, 0},
			{0, 0, 7, PORT_MODULES, 1, 0},
			{0, 2, 0, PORT_ENERGY, 0, 0},
			{0, 0, 0, PORT_REDSTONE, 0, 0},
			{0, 1, 0, PORT_DATA, 1, 0},
			{-3, 1, 4, PORT_DISPLAY, -1, 0},
	};

	/** 4 x 9, the user's build for the definitive model (09/12/2026), "Saa S" x367..370 y4..7 z1258..1266. */
	public static final FuelLineStructure PELLET_PRESS = new FuelLineStructure("pellet_press", new String[][]{
			{"sPPR", "sPPs", "sPPs", "sPPs", "sPPs", "sPPH", "sPPs", "sPPH", "sPPs"},
			{".TTK", ".TTG", ".TTT", ".TTT", "KSS.", ".SST", ".SSu", ".YPI", ".YPT"},
			{".ssH", ".ss.", ".CCb", ".CCb", ".PP.", ".PPb", ".PPu", ".YPI", ".YPp"},
			{".ss.", ".ss.", ".CCp", ".llp", ".HHp", ".HHp", ".PPp", ".bbI", ".bbp"}}, PELLET_PRESS_PORTS);

	public static final FuelLineStructure SINTERING = new FuelLineStructure("sintering_furnace", new String[][]{
			{"sPPR", "sPPs", "sPPH", "sPPH", "sPPH", "sPPs", "sPPs"},
			{"bYlK", "bLFA", "bLFG", "KLFG", "bLFG", "bLFA", "bllf"},
			{".YlH", ".LLA", ".LLG", ".LLG", ".LLG", ".LLA", ".ggf"},
			{"....", "....", ".mm.", ".mm.", ".mm.", "....", "...f"},
			{"....", "....", "....", "....", "....", "....", "...f"}});

	/**
	 * The Modular Assembly Station, bare (the user's build, 22/11/2026, "Saa S" x367..370 y4..7 z1276..1282): on a base of heavy
	 * engineering (the middle rows and the back), a leaded glass front, precision engineering inside (where the modules work), light
	 * engineering at the back (the utility slots) and at the ends (the deposits), a steel slab roof with radiators (the filters).
	 * Same trigger, cabinet column and port places as the fuel line machines.
	 */
	public static final FuelLineStructure ASSEMBLY_STATION = new FuelLineStructure("modular_assembly_station", new String[][]{
			{"sHHR", "sHHH", "KHHH", "KHHH", "KHHH", "sHHH", "sHHs"},
			{"lllK", "YPPl", "YPPl", "YPPl", "YPPl", "YPPl", "lllH"},
			{"...H", "YPP.", "YPP.", "YPP.", "YPP.", "YPP.", "...H"},
			{"....", "brb.", "brb.", "brb.", "brb.", "brb.", "...."}}, STATION_PORTS);

	/**
	 * The Acheson Furnace (22/12/2026, "Saa S" x380..384 y4..9 z1270..1278): the furnace's walls of our reinforced chromite bricks (L), with
	 * slabs of them (m) as its floor and rim, hollow under the coke bed. The insulating oil goes in at the back's light engineering block.
	 */
	public static final FuelLineStructure ACHESON = new FuelLineStructure("acheson_furnace", new String[][]{
			{"slSls", "sSSSs", "sSSSs", "sSSSl", "sSSSs", "sSSSu", "sSSSs", "sSSSQ", "slSls"},
			{".TT.R", "LLLLU", "LmmLG", "LmmLG", "LmmLG", "LmmLu", "LmmLp", "LLLLS", ".TT.."},
			{".UU.U", "LLLLU", "L..LG", "L..LG", "L..LG", "L..Lp", "L..L.", "LLLLS", ".UU.."},
			{"....U", "mmmmU", "mKKm.", "mKKm.", "mKKm.", "mKKm.", "mKKm.", "mmmmS", "....."},
			{".....", "bbbb.", "bSSb.", "bSSb.", "bSSb.", "bSSb.", "bSSb.", "bbbbS", "....."},
			{".....", ".....", ".p...", ".p...", ".p...", ".p...", ".p...", ".pppp", "....."}},
			new int[][]{{-3, -1, 0, PORT_ITEM_IN, 0, -1}, {-1, -1, 0, PORT_SUPPLY_IN, 0, -1}, {-3, -1, 8, PORT_ITEM_OUT, 0, 1}, {-1, -1, 8, PORT_BYPRODUCT_OUT, 0, 1},
					{0,-1,7,PORT_FLUID,1,0}, {0,-1,3,PORT_OIL,1,0}, {0,2,1,PORT_ENERGY,0,0}, {0,0,0,PORT_REDSTONE,0,0}},
			-4, -1, 0);

	/** In registration order: the index is the kind a part keeps in its NBT. */
	public static final FuelLineStructure[] ALL = {RECONVERSION, PELLET_PRESS, SINTERING, ASSEMBLY_STATION, ACHESON};

	public static final int MIN_DX = -3, MAX_DX = 0, MIN_DY = 0, MIN_DZ = 0;
	/** Master part: the back middle row's block over the base, in the middle; the height is each machine's ({@link #masterDy}). */
	public static final int MASTER_DX = -2, MASTER_DZ = 3;
	public static final char TRIGGER = 'R';

	/** The machine's registry name (block, model, hit boxes). */
	public final String name;
	final String[][] layers;
	final int[][] ports;
	public final int minDx, minDy, maxDy, maxDz, masterDy;

	FuelLineStructure(String name, String[][] layers)
	{
		this(name, layers, PORTS);
	}

	FuelLineStructure(String name, String[][] layers, int[][] ports)
	{
		this(name, layers, ports, MIN_DX, MIN_DY, 1);
	}

	FuelLineStructure(String name, String[][] layers, int[][] ports, int minDx, int minDy, int masterDy)
	{
		this.name = name;
		this.layers = layers;
		this.ports = ports;
		this.minDx = minDx;
		this.minDy = minDy;
		this.masterDy = masterDy;
		this.maxDy = minDy + layers.length - 1;
		this.maxDz = MIN_DZ + layers[0].length - 1;
	}

	public int kind()
	{
		for(int i = 0; i < ALL.length; i++)
			if(ALL[i] == this)
				return i;
		return -1;
	}

	public char get(int dx, int dy, int dz)
	{
		if(dx < minDx || dx > MAX_DX || dy < minDy || dy > maxDy || dz < MIN_DZ || dz > maxDz)
			return '.';
		return layers[dy - minDy][dz - MIN_DZ].charAt(dx - minDx);
	}

	public boolean isPart(int dx, int dy, int dz)
	{
		return get(dx, dy, dz) != '.';
	}

	public int portAt(int dx, int dy, int dz)
	{
		int[] p = portRow(dx, dy, dz);
		return p == null ? PORT_NONE : p[3];
	}

	public int[] portFace(int dx, int dy, int dz)
	{
		int[] p = portRow(dx, dy, dz);
		return p == null ? null : new int[]{p[4], p[5]};
	}

	private int[] portRow(int dx, int dy, int dz)
	{
		for(int[] p : ports)
			if(p[0] == dx && p[1] == dy && p[2] == dz)
				return p;
		return null;
	}

	public int count(char c)
	{
		int n = 0;
		for(String[] layer : layers)
			for(String row : layer)
				for(int i = 0; i < row.length(); i++)
					if(row.charAt(i) == c)
						n++;
		return n;
	}

	public int totalParts()
	{
		int n = 0;
		for(String[] layer : layers)
			for(String row : layer)
				for(int i = 0; i < row.length(); i++)
					if(row.charAt(i) != '.')
						n++;
		return n;
	}

	public static int[] rotate(int dx, int dz, int turns, boolean mirror)
	{
		return ChemicalProcessorStructure.rotate(dx, dz, turns, mirror);
	}

	public static int[] unrotate(int x, int z, int turns, boolean mirror)
	{
		return ChemicalProcessorStructure.unrotate(x, z, turns, mirror);
	}
}
