package immersiveatomic.common.gui;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.block.TileElectrolyzer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Interface of the Electrolyzer (GuiElectrolyzer): the tanks, the insulating oil, energy, the cycle's progress, state,
 * redstone mode and the oxygen valve's venting go to the client as window properties. The hammer on the redstone port inverts the mode (no button).
 */
public class ContainerElectrolyzer extends MachineContainer
{
	/** Client copies of the master's values (on the server they are read straight from the tile). */
	public final FluidTank water = new FluidTank(TileElectrolyzer.WATER_CAPACITY);
	public final FluidTank h2 = new FluidTank(TileElectrolyzer.H2_CAPACITY);
	public final FluidTank o2 = new FluidTank(TileElectrolyzer.O2_CAPACITY);
	public final FluidTank heavyWater = new FluidTank(TileElectrolyzer.HEAVY_WATER_CAPACITY);
	public final FluidTank oil = new FluidTank(TileElectrolyzer.OIL_CAPACITY);
	public int energy, progress, state, venting, waterAmount;
	public boolean redstoneInverted, steam;

	public ContainerElectrolyzer(InventoryPlayer playerInv, TileElectrolyzer tile)
	{
		super(playerInv, tile, tile.getInventory(), tile::guiValues, new int[0], new int[0][], INV_X, INV_Y);
		read();
	}

	@Override
	protected void update(int id, int data)
	{
		switch(id)
		{
			case 0: waterAmount = data; break;
			case 1: steam = data != 0; break;
			case 2: h2.setFluid(data > 0 ? new FluidStack(IAContent.fluidHydrogen, data) : null); break;
			case 3: o2.setFluid(data > 0 ? new FluidStack(IAContent.fluidOxygen, data) : null); break;
			case 4: energy = data; break;
			case 5: progress = data; break;
			case 6: state = data; break;
			case 7: redstoneInverted = data != 0; break;
			case 8: venting = data; break;
			case 9: oil.setFluid(data > 0 ? new FluidStack(IAPlantFluids.insulatingOil, data) : null); break;
			case 10: heavyWater.setFluid(data > 0 ? new FluidStack(IAPlantFluids.heavyWater, data) : null); break;
		}
		net.minecraftforge.fluids.Fluid f = steam ? IAContent.fluidSteam : net.minecraftforge.fluids.FluidRegistry.WATER;
		water.setFluid(waterAmount > 0 ? new FluidStack(f, waterAmount) : null);
	}
}
