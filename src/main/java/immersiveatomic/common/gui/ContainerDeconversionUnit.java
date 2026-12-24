package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileDeconversionUnit;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Deconversion Unit, v8 (05/12/2026), 176 x 173: the UF6 and steam tanks, the arrow, the HF tank, the waste
 * (oxide) slot and the energy bar, as IP's high-pressure refinery; IE's inventory panel straight under it. No container
 * slots: a line-2 machine with dangerous fluids takes them by pipe only (the tile keeps its 7 slots in the save, so old
 * worlds load; anything left in the hidden ones drops when the machine is broken). The tanks, energy, the cycle's
 * progress, state and redstone mode go to the client as window properties. The hammer on the redstone
 * port inverts the mode (no button).
 */
public class ContainerDeconversionUnit extends MachineContainer
{
	/** The machine's slots in the interface (top-left of the 16x16 item): only the waste, TileDeconversionUnit.SLOT_OXIDE. */
	public static final int[][] SLOT_XY = {
			{123, 35},  // oxide: the waste
	};

	/** Blocks from the master, in the middle, to the farthest corner. */
	public static final int REACH = 13;
	private final TileDeconversionUnit tile;
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank uf6 = new FluidTank(TileDeconversionUnit.UF6_CAPACITY);
	public final FluidTank steam = new FluidTank(TileDeconversionUnit.STEAM_CAPACITY);
	public final FluidTank hf = new FluidTank(TileDeconversionUnit.HF_CAPACITY);
	public int energy, progress, state;
	public boolean redstoneInverted;

	public ContainerDeconversionUnit(InventoryPlayer playerInv, TileDeconversionUnit tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[]{TileDeconversionUnit.SLOT_OXIDE}, SLOT_XY, INV_X, INV_Y);
		this.tile = tile;
		read();
	}

	static FluidStack stack(Fluid fluid, int amount)
	{
		return amount > 0 && fluid != null ? new FluidStack(fluid, amount) : null;
	}

	@Override
	protected void update(int id, int data)
	{
		switch(id)
		{
			case 0: uf6.setFluid(stack(IAContent.fluidUF6Depleted, data)); break;
			case 1: steam.setFluid(stack(IAContent.fluidSteam, data)); break;
			case 2: hf.setFluid(stack(IAContent.fluidHydrofluoricAcid, data)); break;
			case 3: energy = data; break;
			case 4: progress = data; break;
			case 5: state = data; break;
			case 6: redstoneInverted = data != 0; break;
		}
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, REACH);
	}
}
