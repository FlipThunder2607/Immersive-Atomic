package immersiveatomic.common.gui;

import immersiveatomic.common.block.TileIndustrialDryer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Industrial Dryer, in the interface standard (01/11), 270 x 239: the wet concentrate over its feed
 * valve, the drying chamber, the scrubber and the condenser, the yellowcake's box beside the discharge; along the bottom
 * the drum conveyor (empty drums in, the drum being filled under the yellowcake's chute, the full drum out); the
 * condensate column at the right; IE's inventory panel centred under it. The condensate tank, energy, the batch (step,
 * ticks), state and redstone mode go to the client as window properties. The hammer on the redstone
 * port inverts the mode (no button).
 */
public class ContainerIndustrialDryer extends MachineContainer
{
	public static final int WIDTH = 270, HEIGHT = 239, INV_X = 55, INV_Y = 157;
	/** Slot positions (top-left of the 16x16 item), shared with the GUI; in TileIndustrialDryer's slot order. */
	public static final int[][] SLOT_XY = {
			{46, 8},    // wet concentrate, over the funnel and the feed valve
			{155, 73},  // yellowcake, in its box beside the discharge
			{222, 39},  // empty container in, over the condensate tank
			{222, 119}, // condensate container out, under it
			{32, 119},  // empty drums, at the conveyor's start
			{155, 119}, // the drum being filled, under the yellowcake's chute
			{188, 119}, // the full drum, at the conveyor's end
	};

	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank condensate = new FluidTank(TileIndustrialDryer.CONDENSATE_CAPACITY);
	public int energy, phase, phaseTicks, state, fines;
	public boolean redstoneInverted;

	public ContainerIndustrialDryer(InventoryPlayer playerInv, TileIndustrialDryer tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[]{0, 1, 2, 3, 4, 5, 6}, SLOT_XY, INV_X, INV_Y);
		read();
	}

	@Override
	protected void update(int id, int data)
	{
		switch(id)
		{
			case 0: condensate.setFluid(data > 0 ? new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, data) : null); break;
			case 1: energy = data; break;
			case 2: phase = data; break;
			case 3: phaseTicks = data; break;
			case 4: state = data; break;
			case 5: redstoneInverted = data != 0; break;
			case 6: fines = data; break;
		}
	}
}
