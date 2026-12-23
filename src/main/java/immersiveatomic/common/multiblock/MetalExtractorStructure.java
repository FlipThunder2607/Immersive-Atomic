package immersiveatomic.common.multiblock;

/** Saved 5 x 7 footprint, 129 blocks (the dev world build of 23/12/2026, x401..405 y4..9 z1277..1283), with the trigger on the back-right corner in the north-facing template. */
public final class MetalExtractorStructure
{
	// Rows run north to south, columns west to east. I = iron sheetmetal, Q = chemical engineering (the ports of the effluent and the bottom of the vat).
	static final String[][] LAYERS = {
		{"sQSSs", "sSSSs", "sSSSl", "sSSSs", "sSSSl", "sSSSs", "sQSSs"},
		{"STSSS", "SQQSS", "HQQSS", "SQQSS", "STSGG", "IIpGG", "IIPHR"},
		{"STSHH", "S..HH", "S..HH", "S..HH", "STSGG", "II.GG", "IIPHH"},
		{"sls..", ".....", ".....", ".....", "slsGG", "II.GG", "II.HH"},
		{"sls..", ".....", ".....", ".....", "sls..", ".....", "....."},
		{"GlG..", ".l...", ".l...", ".l...", "GlG..", ".....", "....."}
	};

	public static final char TRIGGER = 'R';
	public static final int PORT_NONE = 0, PORT_EFFLUENT = 1, PORT_DEPLETED = 2, PORT_DEPOSIT = 3,
		PORT_ENERGY = 4, PORT_REDSTONE = 5, PORT_PLATES = 6, PORT_OIL = 7;

	// Offsets from the trigger, then capability and outward horizontal face.
	static final int[][] PORTS = {
		{-3, -1, -6, PORT_EFFLUENT, 0, -1},
		{-3, -1, 0, PORT_DEPLETED, 0, 1},
		{0, -1, -4, PORT_DEPOSIT, 1, 0},
		{-1, -1, -6, PORT_PLATES, 0, -1},
		{0, -1, -2, PORT_OIL, 1, 0},
		{-1, 2, 0, PORT_ENERGY, 0, 0},
		{0, 0, 0, PORT_REDSTONE, 0, 1}
	};

	public static final MachineStructure SHAPE = new MachineStructure(new int[]{-4, -1, -6}, new int[]{-2, 0, -2}, LAYERS, PORTS);

	private MetalExtractorStructure()
	{
	}
}
