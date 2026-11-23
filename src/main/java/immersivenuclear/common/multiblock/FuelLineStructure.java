package immersivenuclear.common.multiblock;

/**
 * The fuel line machines (line 3), block by block: the Reconversion Unit, the Pellet Press and the Sintering Furnace. They
 * share one base (the user's BASE multiblock, 22/11/2026), 4 deep x 7 wide:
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
 * Unit at z1246..1252, the Pellet Press at z1256..1262, the Sintering Furnace at z1266..1272.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class FuelLineStructure
{
	/** What a part does besides being structure. */
	public static final int PORT_NONE = 0, PORT_ITEM_IN = 1, PORT_ITEM_OUT = 2, PORT_FLUID = 3, PORT_ENERGY = 4, PORT_REDSTONE = 5,
			PORT_DATA = 6, PORT_DISPLAY = 7,
			/** The Modular Assembly Station's own: modules and jigs in, worn modules out, by-products out, fluid out. */
			PORT_MODULE_IN = 8, PORT_WORN_OUT = 9, PORT_BYPRODUCT_OUT = 10, PORT_FLUID_OUT = 11;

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
	 * s steel scaffolding, P precision engineering, R redstone engineering (trigger), H heavy engineering, l light engineering,
	 * G generator, K control engineering, b steel sheetmetal slab, A aluminium sheetmetal, C copper sheetmetal, L lead sheetmetal,
	 * m lead sheetmetal slab, S steel block, g steel block slab, Y leaded glass, F furnace heater, f steel fence, p fluid pipe,
	 * v conveyor (any direction), r radiator, . air (not checked).
	 * layers[dy][dz].charAt(dx + 3): layer 0 the bottom, row 0 the left (north) end, the first column the front (west).
	 */
	public static final FuelLineStructure RECONVERSION = new FuelLineStructure("reconversion_unit", new String[][]{
			{"sPPR", "sPPs", "sPPH", "sPPH", "sPPH", "sPPs", "sPPs"},
			{"bAAK", "bAAb", "bSSL", "KSSb", "bSSL", "bYlA", "bYlA"},
			{".AAH", ".AA.", ".CHm", ".LL.", ".CHm", ".YlA", ".YlA"},
			{"....", "....", ".LHp", ".LLp", ".LHp", "...A", "...A"},
			{"....", "....", "....", "....", "....", "....", "...p"}});

	public static final FuelLineStructure PELLET_PRESS = new FuelLineStructure("pellet_press", new String[][]{
			{"sPPR", "sPPs", "sPPH", "sPPH", "sPPH", "sPPs", "sPPs"},
			{"bllK", "bllb", "bLLl", "KLLl", "bLLA", "vLLA", "vllb"},
			{".AAH", ".AA.", ".YHl", ".YHl", ".YHA", ".YHA", "...."},
			{"....", "....", ".mm.", ".mm.", ".HHA", ".HHA", "...."}});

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

	/** In registration order: the index is the kind a part keeps in its NBT. */
	public static final FuelLineStructure[] ALL = {RECONVERSION, PELLET_PRESS, SINTERING, ASSEMBLY_STATION};

	public static final int MIN_DX = -3, MAX_DX = 0, MIN_DY = 0, MIN_DZ = 0, MAX_DZ = 6;
	/** Master part: the back middle row's block over the base, in the middle (the same in the three). */
	public static final int MASTER_DX = -2, MASTER_DY = 1, MASTER_DZ = 3;
	public static final char TRIGGER = 'R';

	/** The machine's registry name (block, model, hit boxes). */
	public final String name;
	final String[][] layers;
	final int[][] ports;
	public final int maxDy;

	FuelLineStructure(String name, String[][] layers)
	{
		this(name, layers, PORTS);
	}

	FuelLineStructure(String name, String[][] layers, int[][] ports)
	{
		this.name = name;
		this.layers = layers;
		this.ports = ports;
		this.maxDy = MIN_DY + layers.length - 1;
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
		if(dx < MIN_DX || dx > MAX_DX || dy < MIN_DY || dy > maxDy || dz < MIN_DZ || dz > MAX_DZ)
			return '.';
		return layers[dy - MIN_DY][dz - MIN_DZ].charAt(dx - MIN_DX);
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
