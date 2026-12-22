package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileMetalExtractor;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Metal Extractor in THE standard (17/12/2026, gui_padrao.py metal_extractor, GuiMetalExtractor): the
 * insulating oil's well | effluent (the vat) | arrow | depleted effluent, the deposit slot | energy, over our own
 * inventory. Pipes only, no buckets; the six plates go in and out through their own port and show on the model.
 * Vat, depleted tank, oil, energy, step, state and redstone mode go to the client as window properties.
 */
public class ContainerMetalExtractor extends MachineContainer
{
	/** The deposit slot's item (top-left of the 16x16), inside its frame at x 116, y 33. */
	public static final int DEPOSIT_X = 118, DEPOSIT_Y = 35;

	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank vat = new FluidTank(TileMetalExtractor.BATCH);
	public final FluidTank depleted = new FluidTank(TileMetalExtractor.DEPLETED_CAPACITY);
	public final FluidTank oil = new FluidTank(TileMetalExtractor.OIL_CAPACITY);
	public int energy, phase, phaseTicks, state;
	/** The cleaning's tick count, -1 with the platform down; whether it moved this tick. */
	public int collect = -1;
	public boolean vatDepleted, redstoneInverted, collecting;

	public ContainerMetalExtractor(InventoryPlayer playerInv, TileMetalExtractor tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[]{TileMetalExtractor.SLOT_DEPOSIT}, new int[][]{{DEPOSIT_X, DEPOSIT_Y}}, INV_X, INV_Y);
		read();
	}

	@Override
	protected void update(int id, int data)
	{
		switch(id)
		{
			case 0: vat.setFluid(data > 0 ? new FluidStack(vatDepleted ? IAContent.fluidDepletedEffluent : IAContent.fluidEffluent, data) : null); break;
			case 1:
				vatDepleted = data != 0;
				if(vat.getFluidAmount() > 0)
					vat.setFluid(new FluidStack(vatDepleted ? IAContent.fluidDepletedEffluent : IAContent.fluidEffluent, vat.getFluidAmount()));
				break;
			case 2: depleted.setFluid(data > 0 ? new FluidStack(IAContent.fluidDepletedEffluent, data) : null); break;
			case 3: energy = data; break;
			case 4: phase = data; break;
			case 5: phaseTicks = data; break;
			case 6: state = data; break;
			case 7: redstoneInverted = data != 0; break;
			case 8: collect = data - 1; break;
			case 9: collecting = data != 0; break;
			case 10: oil.setFluid(data > 0 ? new FluidStack(immersiveatomic.common.IAPlantFluids.insulatingOil, data) : null); break;
		}
	}
}
