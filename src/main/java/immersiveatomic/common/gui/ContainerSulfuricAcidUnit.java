package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileSulfuricAcidUnit;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Sulfuric Acid Unit, in the interface standard (01/11), 290 x 239: the water column at the left, the
 * sulfur over the burner's hopper, the process drawn left to right (burner, boiler and steam drum, converter, absorption
 * tower), the acid and steam columns at the right; IE's inventory panel centred under it. The tanks, energy, the
 * cycle's progress, state and redstone mode go to the client as window properties. The hammer on the
 * redstone port inverts the mode (no button).
 */
public class ContainerSulfuricAcidUnit extends MachineContainer
{
	public static final int[][] SLOT_XY = {
			{17, 35},   // sulfur
	};
	/** The tile's slot behind each SLOT_XY. */
	public static final int[] SLOT_IDS = {TileSulfuricAcidUnit.SLOT_SULFUR};

	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank water = new FluidTank(TileSulfuricAcidUnit.WATER_CAPACITY);
	public final FluidTank acid = new FluidTank(TileSulfuricAcidUnit.ACID_CAPACITY);
	public final FluidTank steam = new FluidTank(TileSulfuricAcidUnit.STEAM_CAPACITY);
	public int energy, progress, state;
	public boolean redstoneInverted, venting;
	public int cycleSize = 1;

	public ContainerSulfuricAcidUnit(InventoryPlayer playerInv, TileSulfuricAcidUnit tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, SLOT_IDS, SLOT_XY, INV_X, INV_Y);
		read();
	}

	@Override
	protected void update(int id, int data)
	{
		switch(id)
		{
			case 0: water.setFluid(data > 0 ? new FluidStack(FluidRegistry.WATER, data) : null); break;
			case 1: acid.setFluid(data > 0 ? new FluidStack(IAContent.fluidSulfuricAcid, data) : null); break;
			case 2: steam.setFluid(data > 0 ? new FluidStack(IAContent.fluidSteam, data) : null); break;
			case 3: energy = data; break;
			case 4: progress = data; break;
			case 5: state = data; break;
			case 6: redstoneInverted = data != 0; break;
			case 7: venting = data != 0; break;
			case 8: cycleSize = Math.max(1, data); break;
		}
	}
}
