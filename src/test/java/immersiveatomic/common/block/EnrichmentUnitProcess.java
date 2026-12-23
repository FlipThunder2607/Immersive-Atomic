package immersiveatomic.common.block;

import immersiveatomic.common.IAContent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import static immersiveatomic.common.block.TileEnrichmentUnit.*;

/** The Enrichment Unit's process, tick by tick (run by EnrichmentUnitTest): speed, grades, amounts, and what it keeps when it waits. */
public class EnrichmentUnitProcess
{
	static class Master extends TileEnrichmentUnit
	{
		boolean signal;

		@Override public boolean isMaster() { return true; }

		@Override boolean signalled() { return signal; }

		Master(int modules)
		{
			net.minecraft.nbt.NBTTagCompound nbt = new net.minecraft.nbt.NBTTagCompound();
			super.writePart(nbt);
			nbt.setInteger("modules", modules);
			readPart(nbt);
		}

		void run(int ticks, int power)
		{
			for(int i = 0; i < ticks; i++)
			{
				energy.receiveEnergy(power, false);
				process();
			}
		}
	}

	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}

	static Fluid fluid(String name)
	{
		Fluid f = new Fluid(name, new ResourceLocation("test"), new ResourceLocation("test"));
		FluidRegistry.registerFluid(f);
		return f;
	}

	public static void fluids()
	{
		IAContent.fluidUF6 = fluid("test_uf6");
		IAContent.fluidUF6Low = fluid("test_uf6_low");
		IAContent.fluidUF6Medium = fluid("test_uf6_medium");
		IAContent.fluidUF6High = fluid("test_uf6_high");
		IAContent.fluidUF6VeryHigh = fluid("test_uf6_very_high");
		IAContent.fluidUF6Depleted = fluid("test_uf6_depleted");
	}

	public static void fill(TileEnrichmentUnit t, int amount)
	{
		t.feed.fill(new FluidStack(IAContent.fluidUF6, amount), true);
	}

	public static int feed(TileEnrichmentUnit t)
	{
		return t.feed.getFluidAmount();
	}

	public static void run()
	{
		// the approved table (21/12/2026): product per cycle, by grade and modules
		int[][] table = {{100, 200, 300, 400}, {0, 100, 150, 200}, {0, 0, 100, 133}, {0, 0, 0, 100}};
		for(int g = 0; g < GRADES; g++)
			for(int n = g + 1; n <= 4; n++)
			{
				Master t = new Master(n);
				t.grade = g;
				t.spin = 1;
				int in = feedFor(g, n);
				fill(t, in);
				check(feed(t) == in, "one cycle's gas fits the tank");
				t.run(CYCLE_TICKS - 1, ENERGY * n);
				check(feed(t) == in && t.product.getFluidAmount() == 0 && t.tails.getFluidAmount() == 0, "the gas stays in its tank until the cycle ends");
				check(t.arrowDone() > .99 && t.arrowDone() < 1, "the arrow is almost full");
				t.run(1, ENERGY * n);
				check(t.product.getFluidAmount() == table[g][n - 1] && t.product.getFluid().getFluid() == fluidOf(g), "grade " + g + ", " + n + " modules: " + t.product.getFluidAmount());
				check(t.tails.getFluidAmount() == in - table[g][n - 1] && feed(t) == 0, "nothing is lost: " + t.tails.getFluidAmount());
			}

		// spin-up: a minute at full power, a little longer at 90 %; produces only then
		Master t = new Master(1);
		fill(t, 16000);
		t.run(SPIN_UP_TICKS / 2, SPIN_UP_ENERGY);
		check(t.state == STATE_SPINNING_UP && Math.abs(t.spin - .5) < 1e-6 && t.progress == 0, "half way: " + t.spin);
		t.run(SPIN_UP_TICKS / 2, SPIN_UP_ENERGY * 9 / 10 + 1);
		check(Math.abs(t.spin - .95) < .001, "90 % of the power, 90 % of the gain: " + t.spin);
		t.run(SPIN_UP_TICKS / 10, SPIN_UP_ENERGY);
		check(t.spin == 1 && t.state == STATE_RUNNING, "full speed: " + t.spin);
		int kept = t.progress;

		// a flickering wire does not slow it; no power does, and the cycle waits
		t.energy.set(0);
		t.run(COAST_TICKS, 0);
		check(t.spin == 1 && t.state == STATE_NO_POWER, "coasts");
		t.run(SPIN_DOWN_TICKS / 2, 0);
		check(Math.abs(t.spin - .5) < 1e-6 && t.progress == kept, "slows down in half a minute: " + t.spin);
		t.run(SPIN_DOWN_TICKS, 0);
		check(t.spin == 0 && t.progress == kept, "stands still");

		// at speed with only the holding power it keeps turning, also with nothing to do; without gas it spins up all the same
		t.spin = 1;
		t.run(500, HOLD_ENERGY);
		check(t.spin == 1, "held by little power");
		t.energy.set(ENERGY_CAPACITY);
		t.feed.setFluid(null);
		t.progress = 0;
		int before = t.energy.getEnergyStored();
		t.run(10, 0);
		check(t.state == STATE_NO_INPUT && before - t.energy.getEnergyStored() == 10 * HOLD_ENERGY && t.spin == 1, "waits spinning");
		t.spin = 0;
		t.run(SPIN_UP_TICKS + 1, SPIN_UP_ENERGY);
		check(t.spin == 1 && t.state == STATE_NO_INPUT, "spins up without gas: " + t.spin);

		// one HV wire (4096) on four modules: from a full buffer or not it gets nowhere, with the red lamp; two wires do it
		Master four = new Master(4);
		four.energy.set(ENERGY_CAPACITY);
		four.run(SPIN_UP_TICKS * 3, 4096);
		check(four.spin == 0 && four.state == STATE_NO_POWER && four.fed, "one wire: " + four.spin);
		four.run(SPIN_UP_TICKS + 10, 2 * 4086);
		check(four.spin == 1, "two wires: " + four.spin);
		four.run(500, 4096);
		check(four.spin == 1, "one wire holds the speed");

		// redstone: stops, slows down
		t.signal = true;
		int stored = t.energy.getEnergyStored();
		t.run(COAST_TICKS + SPIN_DOWN_TICKS / 10, 0);
		check(t.energy.getEnergyStored() == stored - (COAST_TICKS + SPIN_DOWN_TICKS / 10) * IDLE_ENERGY, "stopped: the idle energy");
		check(t.state == STATE_DISABLED && Math.abs(t.spin - .9) < 1e-6, "redstone: " + t.spin);
		t.signal = false;

		// another grade: the cycle starts over and no gas is lost; the first of the new grade waits for the tank to run empty
		t = new Master(2);
		t.spin = 1;
		fill(t, 16000);
		t.run(CYCLE_TICKS * 3 / 2, ENERGY * 2);
		int left = feed(t);
		t.nextGrade();
		check(t.grade == 1 && t.progress == 0 && feed(t) == left && left == 16000 - feedFor(0, 2), "the key: " + left);
		t.run(CYCLE_TICKS, ENERGY * 2);
		check(feed(t) == left && t.product.getFluid().getFluid() == IAContent.fluidUF6Low && t.product.getFluidAmount() == 200 && t.state == STATE_OUTPUT_FULL && t.spin == 1, "waits for the tank");
		t.product.drainInternal(200, true);
		t.run(CYCLE_TICKS, ENERGY * 2);
		check(t.product.getFluid().getFluid() == IAContent.fluidUF6Medium && t.product.getFluidAmount() == 100, "the new grade");
		t.nextGrade();
		check(t.grade == 0, "two modules, two grades");

		// everything survives a save
		net.minecraft.tileentity.TileEntity.register("test_enrichment_master", Master.class);
		t.grade = 1;
		t.run(50, ENERGY * 2);
		TileEnrichmentUnit copy = new Master(1);
		copy.readFromNBT(t.writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
		check(copy.modules() == 2 && copy.grade == 1 && copy.progress == t.progress && copy.spin == t.spin && feed(copy) == feed(t) && copy.energy.getEnergyStored() == t.energy.getEnergyStored()
				&& copy.tails.getFluidAmount() == t.tails.getFluidAmount(), "saved and loaded");
	}
}
