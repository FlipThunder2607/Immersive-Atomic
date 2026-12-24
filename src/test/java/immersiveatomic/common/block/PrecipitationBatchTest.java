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

		@Override boolean signalled() { return false; }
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

	/** One whole batch from full supplies: its length in ticks, the agents it took in agents[0]. */
	static int batch(TilePrecipitationUnit t, Fluid solution, int[] agents)
	{
		t.storage.setFluid(new FluidStack(solution, BATCH_SOLUTION));
		t.effluent.setFluid(null);
		t.inventory.setStackInSlot(SLOT_AGENT, new ItemStack(Items.STICK, 10));
		t.inventory.setStackInSlot(SLOT_CONCENTRATE, ItemStack.EMPTY);
		int ticks = 0;
		do
		{
			t.energy.set(ENERGY_CAPACITY);
			t.process();
		}
		while(++ticks < 10000 && (t.phase != PHASE_FILL || t.mixer.getFluidAmount() > 0));
		agents[0] = 10 - t.inventory.getStackInSlot(SLOT_AGENT).getCount();
		return ticks;
	}

	/** The crystal bed: faster batch by batch up to its limit, one agent less when full, lost with another material or a long wait. */
	static void bed()
	{
		TilePrecipitationUnit t = new Master();
		int[] agents = new int[1];
		int first = batch(t, IAContent.fluidPurifiedSolution, agents);
		for(int n = 1; n <= BED_FULL + 2; n++)
		{
			check(t.bed == Math.min(n, BED_FULL), "The bed after batch " + n + " is " + t.bed);
			int now = batch(t, IAContent.fluidPurifiedSolution, agents), saved = first - now;
			check(saved == Math.min(n, BED_FULL) * PRECIPITATE_TICKS / 20, "Batch " + (n + 1) + " is " + saved + " ticks shorter");
			check(agents[0] == (n < BED_FULL ? AGENT_PER_BATCH : AGENT_PER_BATCH - BED_AGENT), "Batch " + (n + 1) + " took " + agents[0] + " agents");
			check(t.inventory.getStackInSlot(SLOT_CONCENTRATE).getCount() == CONCENTRATE_PER_BATCH, "The bed gives no material");
		}
		for(int i = 0; i < BED_KEEP_TICKS - 1; i++)
			t.process();
		check(t.bed == BED_FULL, "The bed keeps while the machine waits a little");
		t.process();
		check(t.bed == BED_FULL - 1, "Then it loses a level");
		for(int i = 0; i < BED_DECAY_TICKS * BED_FULL; i++)
			t.process();
		check(t.bed == 0, "And all of it in the end");
		check(batch(t, IAContent.fluidPurifiedSolution, agents) == first, "Without a bed a batch takes its first time again");
		check(batch(t, immersiveatomic.common.IARawMaterials.fluidHafniumSolution, agents) == first && t.bed == 1, "Another material starts its own bed");
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		IAContent.fluidPurifiedSolution = fluid("test_solution");
		IAContent.fluidPrecipitationLiquor = fluid("test_liquor");
		immersiveatomic.common.IARawMaterials.fluidHafniumSolution = fluid("test_hafnium");
		immersiveatomic.common.IARawMaterials.itemHafniumPrecipitate = Items.GUNPOWDER;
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
		bed();
		System.out.println("PrecipitationBatchTest OK");
	}
}
