package immersiveatomic.common.block;

import immersiveatomic.common.IAContent;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import static immersiveatomic.common.block.TilePrecipitationUnit.*;

/** The interface's two tanks through a whole batch: nothing leaves the input tank before the batch can start. */
public class PrecipitationBatchTest
{
	public static class Master extends TilePrecipitationUnit
	{
		@Override public boolean isMaster() { return true; }
	}

	static Fluid fluid(String name)
	{
		Fluid f = new Fluid(name, new ResourceLocation("test"), new ResourceLocation("test"));
		FluidRegistry.registerFluid(f);
		return f;
	}

	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		IAContent.fluidPurifiedSolution = fluid("test_solution");
		IAContent.fluidPrecipitationLiquor = fluid("test_liquor");
		IAContent.itemWetConcentrate = Items.CLAY_BALL;
		TilePrecipitationUnit t = new Master();

		check(t.storage.fill(new FluidStack(IAContent.fluidPurifiedSolution, 20000), true) == 16000 && t.guiValues()[0] == 16000, "The interface shows a 16000 mB input tank");
		t.fill();
		check(t.noInput && t.guiValues()[0] == 16000, "Without agent the solution stays in the input tank");
		t.inventory.setStackInSlot(SLOT_AGENT, new ItemStack(Items.STICK, 6));
		int ticks = 0;
		while(t.phase == PHASE_FILL && ticks++ < 1000)
			t.fill();
		check(t.phase == PHASE_PRECIPITATE && t.guiValues()[0] == 8000 && t.inventory.getStackInSlot(SLOT_AGENT).getCount() == 2, "A batch takes 8000 mB and 4 agents");
		t.next(PHASE_DEWATER);
		for(ticks = 0; t.phase == PHASE_DEWATER && ticks < 5000; ticks++)
		{
			t.energy.set(ENERGY_CAPACITY);
			t.dewater();
		}
		check(t.phase == PHASE_FILL && t.guiValues()[1] == EFFLUENT_PER_BATCH && t.mixer.getFluidAmount() == 0, "The batch ends in the output tank");
		check(t.inventory.getStackInSlot(SLOT_CONCENTRATE).getCount() == CONCENTRATE_PER_BATCH, "The concentrate comes out");

		t.inventory.setStackInSlot(SLOT_AGENT, new ItemStack(Items.STICK, 4));
		t.storage.drainInternal(1, true);
		t.noInput = false;
		t.fill();
		check(t.noInput && t.guiValues()[0] == 7999, "Less than a batch stays in the input tank");
		System.out.println("PrecipitationBatchTest OK");
	}
}
