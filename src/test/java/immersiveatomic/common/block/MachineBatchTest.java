package immersiveatomic.common.block;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.item.ItemElectrode;
import immersiveatomic.common.item.ItemFilter;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.oredict.OreDictionary;

import java.util.function.IntSupplier;

/**
 * Whole batches of the machines with the most steps, driven by the same process() as in the game, with power cuts and
 * full outputs on the way: what goes in comes out, once, and a machine that has to wait loses nothing.
 */
public class MachineBatchTest
{
	static final int LIMIT = 200000;

	static class Processor extends TileChemicalProcessor
	{
		@Override boolean signalled() { return false; }
	}

	static class Press extends TileFilterPress
	{
		@Override boolean signalled() { return false; }
	}

	static class Extractor extends TileMetalExtractor
	{
		@Override boolean signalled() { return false; }
	}

	static class Kiln extends TileHFKiln
	{
		@Override boolean signalled() { return false; }
	}

	static class Still extends TileDistiller
	{
		@Override boolean signalled() { return false; }
	}

	static class Dryer extends TileIndustrialDryer
	{
		@Override boolean signalled() { return false; }
	}

	static class Fluorinator extends TileHydrofluorinator
	{
		@Override boolean signalled() { return false; }
	}

	static class Cell extends TileDownsCell
	{
		@Override boolean signalled() { return false; }
	}

	static Fluid fluid(String name)
	{
		Fluid f = new Fluid(name, new ResourceLocation("test"), new ResourceLocation("test"));
		FluidRegistry.registerFluid(f);
		return f;
	}

	static void expect(int got, int want, String what)
	{
		if(got != want)
			throw new AssertionError(what + ": " + got + ", expected " + want);
	}

	/** The power comes and goes: 7 ticks on, 2 off. */
	static void power(MachineEnergy energy, int capacity, int tick)
	{
		energy.set(tick % 9 < 7 ? capacity : 0);
	}

	static float arrow;

	/** The interface's arrow: from nothing to full in a batch, never back but to start another. */
	static void arrow(TileMachinePart t)
	{
		float now = t.arrowDone();
		if(!(now >= 0 && now <= 1) || now < arrow - .001F && (now > .05F || arrow < .95F))
			throw new AssertionError(t.getClass().getSimpleName() + "'s arrow went from " + arrow + " to " + now);
		arrow = now;
	}

	static void fill(FluidTank tank, Fluid f, int amount)
	{
		expect(tank.fillInternal(new FluidStack(f, amount), true), amount, "filling the tank with " + f.getName());
	}

	static void processor()
	{
		arrow = 0;
		TileChemicalProcessor t = new Processor();
		t.inventory.setStackInSlot(TileChemicalProcessor.SLOT_URANIUM, new ItemStack(Items.REDSTONE, 17));
		t.inventory.setStackInSlot(TileChemicalProcessor.SLOT_REAGENT, new ItemStack(IAContent.itemReagent, 20));
		fill(t.water, FluidRegistry.WATER, 16000);
		for(int tick = 0; tick < 20000; tick++)
		{
			power(t.energy, TileChemicalProcessor.ENERGY_CAPACITY, tick);
			t.process();
			arrow(t);
		}
		expect(t.phase, TileChemicalProcessor.PHASE_IDLE, "processor: both batches done");
		expect(t.slurry.getFluidAmount(), 16000, "processor: slurry");
		expect(t.water.getFluidAmount(), 0, "processor: water used");
		expect(t.inventory.getStackInSlot(TileChemicalProcessor.SLOT_URANIUM).getCount(), 1, "processor: dust left over");
		expect(t.inventory.getStackInSlot(TileChemicalProcessor.SLOT_REAGENT).getCount(), 12, "processor: reagent left over");

		// half of the water replaced by effluent: less reagent, the same slurry
		t = new Processor();
		t.inventory.setStackInSlot(TileChemicalProcessor.SLOT_URANIUM, new ItemStack(Items.REDSTONE, 8));
		t.inventory.setStackInSlot(TileChemicalProcessor.SLOT_REAGENT, new ItemStack(IAContent.itemReagent, 4));
		fill(t.water, FluidRegistry.WATER, 5000);
		fill(t.recycled, IAContent.fluidEffluent, 5000);
		for(int tick = 0; tick < 10000; tick++)
		{
			power(t.energy, TileChemicalProcessor.ENERGY_CAPACITY, tick);
			t.process();
			arrow(t);
		}
		expect(t.slurry.getFluidAmount(), 8000, "processor, recycled: slurry");
		expect(t.water.getFluidAmount() + t.recycled.getFluidAmount(), 2000, "processor, recycled: liquids used");
		expect(t.recycled.getFluidAmount(), 1000, "processor, recycled: effluent used");
		expect(t.inventory.getStackInSlot(TileChemicalProcessor.SLOT_REAGENT).getCount(), 1, "processor, recycled: one reagent saved");
	}

	static void press(boolean oil)
	{
		arrow = 0;
		TileFilterPress t = new Press();
		for(int i = 0; i < TileFilterPress.FILTERS; i++)
			t.inventory.setStackInSlot(i, new ItemStack(IAContent.itemFilter));
		fill(t.hydraulic, oil ? IAPlantFluids.hydraulicOil : FluidRegistry.WATER, 1000);
		fill(t.wash, IAContent.fluidStrippingSolution, 1500);
		int batches = 6, sent = 0, solution = 0;
		for(int tick = 0; tick < LIMIT && !(sent == batches && t.phase == TileFilterPress.PHASE_OPEN && t.state == TileFilterPress.STATE_NO_INPUT); tick++)
		{
			if(sent < batches && t.storage.getFluidAmount() == 0)
			{
				fill(t.storage, IAContent.fluidSlurry, 8000);
				sent++;
			}
			// the pipe takes the solution now and then: the press has to wait for room
			if(tick % 5000 == 4999 && t.solution.getFluidAmount() > 0)
				solution += t.solution.drainInternal(16000, true).amount;
			power(t.energy, TileFilterPress.ENERGY_CAPACITY, tick);
			t.process();
			arrow(t);
		}
		String who = oil ? "press with oil: " : "press with water: ";
		expect(t.storage.getFluidAmount() + t.pressureTank.getFluidAmount() + t.inPlates, 0, who + "slurry left inside");
		expect(solution + t.solution.getFluidAmount(), batches * TileFilterPress.SOLUTION_PER_BATCH, who + "crude solution");
		expect(t.inventory.getStackInSlot(TileFilterPress.SLOT_RESIDUE).getCount(), batches * TileFilterPress.RESIDUE_PER_BATCH + 1, who + "residue, one from the wash");
		expect(t.wash.getFluidAmount(), 500, who + "one wash");
		expect(t.effluent.getFluidAmount(), 1000, who + "effluent of the wash");
		expect(t.hydraulic.getFluidAmount(), 1000 - batches * (oil ? TileFilterPress.OIL_PER_CLOSE : TileFilterPress.WATER_PER_CLOSE), who + "hydraulic fluid");
		for(int i = 0; i < TileFilterPress.FILTERS; i++)
			expect(t.inventory.getStackInSlot(i).getItemDamage(), batches, who + "wear of cloth " + i);
	}

	static void extractor()
	{
		arrow = 0;
		TileMetalExtractor t = new Extractor();
		for(int i = 0; i < TileMetalExtractor.PLATES; i++)
			t.inventory.setStackInSlot(TileMetalExtractor.SLOT_PLATE0 + i, new ItemStack(IAContent.itemElectrodeSteel));
		fill(t.oil, IAPlantFluids.insulatingOil, 1000);
		int batches = 3, sent = 0, out = 0;
		for(int tick = 0; tick < LIMIT; tick++)
		{
			if(sent < batches && t.phase == TileMetalExtractor.PHASE_FILL && t.vat.getFluidAmount() == 0)
			{
				t.vat.setFluid(new FluidStack(IAContent.fluidEffluent, TileMetalExtractor.BATCH));
				sent++;
			}
			if(tick % 7000 == 6999 && t.depleted.getFluidAmount() > 0)
				out += t.depleted.drainInternal(16000, true).amount;
			power(t.energy, TileMetalExtractor.ENERGY_CAPACITY, tick);
			t.process();
			arrow(t);
			if(sent == batches && t.phase == TileMetalExtractor.PHASE_FILL && t.vat.getFluidAmount() == 0 && (t.collect < 0 || t.collect >= TileMetalExtractor.TRAY_OUT))
				break;
		}
		expect(t.vat.getFluidAmount(), 0, "extractor: vat empty");
		expect(out + t.depleted.getFluidAmount(), batches * TileMetalExtractor.BATCH, "extractor: depleted effluent");
		expect(t.inventory.getStackInSlot(TileMetalExtractor.SLOT_DEPOSIT).getCount(), batches * TileMetalExtractor.DEPOSITS_PER_BATCH, "extractor: deposits");
		for(int i = 0; i < TileMetalExtractor.PLATES; i++)
			expect(t.inventory.getStackInSlot(TileMetalExtractor.SLOT_PLATE0 + i).getItemDamage(), batches, "extractor: wear of plate " + i);

		// five plates: it waits, the effluent stays
		t.inventory.setStackInSlot(TileMetalExtractor.SLOT_PLATE0, ItemStack.EMPTY);
		t.vat.setFluid(new FluidStack(IAContent.fluidEffluent, TileMetalExtractor.BATCH));
		for(int i = 0; i < 200; i++)
		{
			t.energy.set(TileMetalExtractor.ENERGY_CAPACITY);
			t.process();
			arrow(t);
		}
		expect(t.state, TileMetalExtractor.STATE_NO_PLATES, "extractor: missing plate");
		expect(t.phase, TileMetalExtractor.PHASE_FILL, "extractor: no batch without the plates");
	}

	/** The drum heats up first and takes nothing for it. The dilute acid goes first, then fluorite; the two never mix up what they make. */
	static void kiln()
	{
		arrow = 0;
		TileHFKiln t = new Kiln();
		expect(t.dilute.fill(new FluidStack(IAContent.fluidDiluteHydrofluoricAcid, 2500), true), 2500, "kiln: dilute acid in");
		expect(t.acid.fill(new FluidStack(IAContent.fluidDiluteHydrofluoricAcid, 100), true), 0, "kiln: dilute acid refused by the sulfuric acid's tank");
		expect(t.acid.fill(new FluidStack(IAContent.fluidSulfuricAcid, 2 * TileHFKiln.ACID_PER_RECOVERY + 3 * TileHFKiln.ACID_PER_CYCLE), true), 2000, "kiln: sulfuric acid in");
		expect(t.dilute.fill(new FluidStack(FluidRegistry.WATER, 100), true), 0, "kiln: water refused");
		t.inventory.setStackInSlot(TileHFKiln.SLOT_FLUORITE, new ItemStack(Items.QUARTZ, 5));
		// a full gypsum slot does not stop the recovery, only the fluorite
		t.inventory.setStackInSlot(TileHFKiln.SLOT_GYPSUM, new ItemStack(IAContent.itemGypsum, 64));
		for(int tick = 0; tick < TileHFKiln.HEAT_TICKS - 1; tick++)
		{
			t.energy.set(TileHFKiln.ENERGY_CAPACITY);
			t.process();
		}
		expect(t.state, TileHFKiln.STATE_HEATING, "kiln: heating up");
		expect(t.dilute.getFluidAmount() + t.acid.getFluidAmount() + t.progress, 4500, "kiln: nothing used up while it heats");
		for(int tick = 0; tick < 2000; tick++)
		{
			power(t.energy, TileHFKiln.ENERGY_CAPACITY, tick);
			t.process();
			arrow(t);
		}
		expect(t.hf.getFluidAmount(), 2 * TileHFKiln.HF_PER_RECOVERY, "kiln: acid recovered");
		expect(t.dilute.getFluidAmount(), 500, "kiln: dilute acid left over");
		expect(t.inventory.getStackInSlot(TileHFKiln.SLOT_FLUORITE).getCount(), 5, "kiln: fluorite kept");
		expect(t.state, TileHFKiln.STATE_OUTPUT_FULL, "kiln: gypsum full");
		t.inventory.setStackInSlot(TileHFKiln.SLOT_GYPSUM, ItemStack.EMPTY);
		for(int tick = 0; tick < 2000; tick++)
		{
			power(t.energy, TileHFKiln.ENERGY_CAPACITY, tick);
			t.process();
			arrow(t);
		}
		expect(t.hf.getFluidAmount(), 2 * TileHFKiln.HF_PER_RECOVERY + 3 * TileHFKiln.HF_PER_CYCLE, "kiln: acid from fluorite");
		expect(t.inventory.getStackInSlot(TileHFKiln.SLOT_GYPSUM).getCount(), 3, "kiln: gypsum");
		expect(t.inventory.getStackInSlot(TileHFKiln.SLOT_FLUORITE).getCount(), 2, "kiln: fluorite left over");
		expect(t.acid.getFluidAmount(), 0, "kiln: sulfuric acid used up");
		expect(t.state, TileHFKiln.STATE_NO_INPUT, "kiln: waiting for acid");
	}

	/** Another mod may own the name of the fluid in the tank (an older world keeps its owner): it is the same distilled water. */
	static void distiller()
	{
		TileDistiller t = new TileDistiller();
		Fluid theirs = fluid("test_distwater");
		fill(t.feed, FluidRegistry.WATER, 16000);
		fill(t.distillate, theirs, 900);
		IAPlantFluids.distilledWater = fluid("test_distwater");
		if(IAPlantFluids.distilledWater == theirs || !t.canWork())
			throw new AssertionError("the Distiller stops on distilled water of another mod's");
		IAPlantFluids.distilledWater = fluid("test_other_water");
		if(t.canWork())
			throw new AssertionError("the Distiller mixes two products");
	}

	/** With power and nothing in: hot after its heating time, then a tick costs only what holds the heat. */
	static void preheats(TileMachinePart t, MachineEnergy energy, Runnable process, IntSupplier state, int ticks, int hold)
	{
		String name = t.getClass().getSimpleName();
		for(int tick = 1; tick <= ticks; tick++)
		{
			energy.set(1000);
			process.run();
			expect(state.getAsInt(), tick < ticks ? TileDistiller.STATE_HEATING : TileDistiller.STATE_NO_INPUT, name + ": empty, tick " + tick);
		}
		energy.set(1000);
		process.run();
		expect(1000 - energy.getEnergyStored(), hold, name + ": holding the heat");
		energy.set(0);
		process.run();
		expect(state.getAsInt(), TileDistiller.STATE_NO_POWER, name + ": without power");
	}

	static void heating()
	{
		Still still = new Still();
		preheats(still, still.energy, still::process, () -> still.state, TileDistiller.HEAT_TICKS, TileDistiller.HOLD_ENERGY);
		Kiln kiln = new Kiln();
		preheats(kiln, kiln.energy, kiln::process, () -> kiln.state, TileHFKiln.HEAT_TICKS, TileHFKiln.HOLD_ENERGY);
		Dryer dryer = new Dryer();
		preheats(dryer, dryer.energy, dryer::process, () -> dryer.state, TileIndustrialDryer.HEAT_TICKS, TileIndustrialDryer.HOLD_ENERGY);
		Fluorinator fluorinator = new Fluorinator();
		preheats(fluorinator, fluorinator.energy, fluorinator::process, () -> fluorinator.state, TileHydrofluorinator.HEAT_TICKS, TileHydrofluorinator.HOLD_ENERGY);
		// the Downs Cell melts the salt itself: cold and empty it waits, molten it holds the heat
		Cell cell = new Cell();
		cell.energy.set(1000);
		cell.process();
		expect(1000 - cell.energy.getEnergyStored(), TileDownsCell.IDLE_ENERGY, "cell: cold and empty");
		cell.heat = 1;
		cell.energy.set(1000);
		cell.process();
		expect(1000 - cell.energy.getEnergyStored(), TileDownsCell.HOLD_ENERGY, "cell: holding the heat");
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		IAContent.fluidSlurry = fluid("test_slurry");
		IAContent.fluidCrudeSolution = fluid("test_crude");
		IAContent.fluidStrippingSolution = fluid("test_stripping");
		IAContent.fluidEffluent = fluid("test_effluent");
		IAContent.fluidDepletedEffluent = fluid("test_depleted");
		IAPlantFluids.hydraulicOil = fluid("test_hydraulic");
		IAPlantFluids.insulatingOil = fluid("test_insulating");
		IAContent.itemYellowcake = Items.GLOWSTONE_DUST;
		IAContent.itemResidue = Items.BRICK;
		IAContent.itemReagent = Items.SUGAR;
		IAContent.itemMixedDeposit = Items.GUNPOWDER;
		IAContent.itemFluorinationAsh = Items.DYE;
		IAContent.itemFilter = new ItemFilter();
		IAContent.itemElectrodeSteel = new ItemElectrode("electrode_test", 1, 32, 1F, 1F, new float[]{1F, 1F, 1F});
		IAContent.fluidSulfuricAcid = fluid("test_sulfuric");
		IAContent.fluidHydrofluoricAcid = fluid("test_hydrofluoric");
		IAContent.fluidDiluteHydrofluoricAcid = fluid("test_dilute");
		IAContent.itemGypsum = Items.FLINT;
		OreDictionary.registerOre("dustUranium", Items.REDSTONE);
		OreDictionary.registerOre(TileHFKiln.FLUORITE, Items.QUARTZ);

		processor();
		press(true);
		press(false);
		extractor();
		kiln();
		distiller();
		heating();
		System.out.println("MachineBatchTest OK");
	}
}
