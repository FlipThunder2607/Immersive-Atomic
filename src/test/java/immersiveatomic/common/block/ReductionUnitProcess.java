package immersiveatomic.common.block;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.item.ItemConcentrateDrum;
import immersiveatomic.common.multiblock.MultiblockReductionUnit;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import static immersiveatomic.common.block.TileReductionUnit.*;
import static immersiveatomic.common.multiblock.ReductionUnitStructure.*;

/** The Reduction Unit's process, tick by tick (run by ReductionUnitTest): the drums, the bed, the cycle, and that no yellowcake is made or lost. */
public class ReductionUnitProcess
{
	static class Master extends TileReductionUnit
	{
		boolean signal;

		@Override public boolean isMaster() { return true; }

		@Override boolean signalled() { return signal; }

		void run(int ticks, int power)
		{
			for(int i = 0; i < ticks; i++)
			{
				energy.receiveEnergy(power, false);
				process();
			}
		}

		/** Ticks until the hoist stands still again. */
		void unload()
		{
			run(ARRIVAL_TICKS + 1, ENERGY);
			check(hoist > 0, "the hoist starts");
			while(hoist > 0)
				run(1, ENERGY);
		}

		int in(int slot) { return inventory.getStackInSlot(slot).getCount(); }

		/** Yellowcake in every form, the powder made of it included. */
		int uranium()
		{
			return in(SLOT_HOPPER) + in(SLOT_POWDER) + ItemConcentrateDrum.contents(inventory.getStackInSlot(SLOT_DRUM)) + ItemConcentrateDrum.contents(inventory.getStackInSlot(SLOT_CRANE));
		}

		int drums() { return in(SLOT_DRUM) + in(SLOT_EMPTY) + in(SLOT_CRANE); }

		void drum(int count)
		{
			check(drumPort.insertItem(0, ItemConcentrateDrum.withContents(count), false).isEmpty(), "a drum goes in");
		}

		Master hydrogen(int amount)
		{
			hydrogen.fill(new FluidStack(IAContent.fluidHydrogen, amount), true);
			return this;
		}
	}

	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}

	private static Item item(Item i, String name)
	{
		ForgeRegistries.ITEMS.register(i.setRegistryName("minecraft", name));
		return i;
	}

	public static void content()
	{
		IAContent.itemYellowcake = item(new Item(), "test_yellowcake");
		IAContent.itemUraniumDioxide = item(new Item(), "test_dioxide");
		BlockConcentrateDrum drum = new BlockConcentrateDrum();
		ForgeRegistries.BLOCKS.register(drum);
		ForgeRegistries.ITEMS.register(IAContent.itemConcentrateDrum = new ItemConcentrateDrum(drum));
		net.minecraft.tileentity.TileEntity.register("test_reduction_master", Master.class);
		IAContent.fluidHydrogen = EnrichmentUnitProcess.fluid("test_hydrogen");
	}

	/** Every port of the formed machine answers on its own face only. */
	public static void ports(World world, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		int[][] at = {{-5, -1, -4, PORT_DRUMS}, {-6, -1, -4, PORT_EMPTIES}, {-5, -1, 6, PORT_POWDER}, {0, -1, -3, PORT_HYDROGEN}, {0, -1, 3, PORT_WATER}, {0, 2, 1, PORT_ENERGY}};
		for(int[] p : at)
		{
			TileReductionUnit t = (TileReductionUnit)world.getTileEntity(MultiblockReductionUnit.instance.toWorld(trigger, facing, mirror, p[0], p[1], p[2]));
			check(t.getPort() == p[3], "port " + p[3] + " is " + t.getPort());
			check(p[3] == PORT_ENERGY || !world.getTileEntity(t.getPos()).isInvalid() && world.getTileEntity(t.getPos().offset(t.portWorldFace())) == null, "port " + p[3] + " looks out");
		}
	}

	public static void run()
	{
		// what goes in: filled drums only, one at a time
		Master t = new Master();
		check(!t.drumPort.insertItem(0, new ItemStack(IAContent.itemYellowcake), false).isEmpty(), "no loose yellowcake");
		check(!t.drumPort.insertItem(0, ItemConcentrateDrum.withContents(0), false).isEmpty(), "no empty drum");
		t.drum(64);
		check(!t.drumPort.insertItem(0, ItemConcentrateDrum.withContents(64), false).isEmpty(), "one drum waits");
		check(t.drumPort.extractItem(0, 1, false).isEmpty(), "the inlet gives nothing back");

		// a full drum: tipped whole, nothing made or lost on any tick
		t.run(ARRIVAL_TICKS, ENERGY);
		check(t.hoist == 0 && t.in(SLOT_DRUM) == 1, "slides in first");
		boolean poured = false;
		do
		{
			t.run(1, ENERGY);
			check(t.uranium() == 64 && t.drums() == 1, "tick " + t.hoist + ": " + t.uranium() + " yellowcake, " + t.drums() + " drums");
			check(t.hoist == 0 || t.hoist >= HOIST_GRAB || t.inventory.extractItem(SLOT_DRUM, 1, true).isEmpty(), "the drum stays for the hoist");
			check(t.in(SLOT_HOPPER) == (t.hoist == 0 || t.hoist >= HOIST_POUR ? 64 : 0), "poured at once");
			poured |= t.hoist > HOIST_POUR;
		} while(t.hoist > 0);
		check(poured && t.in(SLOT_EMPTY) == 1 && t.in(SLOT_CRANE) == 0, "the empty one is put down");

		// the next one waits until all of it fits
		t.drum(20);
		t.run(ARRIVAL_TICKS * 2, ENERGY);
		check(t.hoist == 0 && t.in(SLOT_DRUM) == 1, "waits");
		t.inventory.setStackInSlot(SLOT_HOPPER, new ItemStack(IAContent.itemYellowcake, 44));
		t.run(1, ENERGY);
		check(t.hoist > 0, "20 fit over 44");
		while(t.hoist > 0)
			t.run(1, ENERGY);
		check(t.in(SLOT_HOPPER) == 64 && t.in(SLOT_EMPTY) == 2, "a part-filled drum");

		// no power, or a signal: the hoist stops where it is; saved and loaded there too, before and after the pour
		for(int at : new int[]{HOIST_GRAB - 1, HOIST_POUR - 1, HOIST_POUR, HOIST_PUT - 1})
		{
			Master a = new Master();
			a.drum(30);
			a.run(ARRIVAL_TICKS + 1, ENERGY);
			while(a.hoist < at)
				a.run(1, ENERGY);
			a.energy.set(0);
			a.run(50, 0);
			check(a.hoist == at && a.uranium() == 30 && a.drums() == 1, "stops at " + at);
			a.signal = true;
			a.run(50, ENERGY);
			check(a.hoist == at, "a signal stops it");
			Master b = new Master();
			b.readFromNBT(a.writeToNBT(new NBTTagCompound()));
			check(b.hoist == at && b.uranium() == 30 && b.drums() == 1, "saved at " + at + ": " + b.uranium() + ", " + b.drums());
			while(b.hoist > 0)
				b.run(1, ENERGY);
			check(b.in(SLOT_HOPPER) == 30 && b.in(SLOT_EMPTY) == 1, "goes on after loading");
		}

		// sixteen empties: the next drum waits, the machine works on
		int most = ItemConcentrateDrum.withContents(0).getMaxStackSize();
		check(most == 16, "empties stack to " + most);
		Master full = new Master().hydrogen(16000);
		full.inventory.setStackInSlot(SLOT_EMPTY, copies(ItemConcentrateDrum.withContents(0), most));
		full.inventory.setStackInSlot(SLOT_HOPPER, new ItemStack(IAContent.itemYellowcake, 5));
		full.drum(10);
		full.run(BED_TICKS + CYCLE_TICKS, ENERGY);
		check(full.hoist == 0 && full.in(SLOT_POWDER) == 1 && full.in(SLOT_DRUM) == 1, "works on with no room for empties");
		check(!full.emptyPort.extractItem(0, 1, false).isEmpty(), "an empty one leaves");
		full.unload();
		check(full.in(SLOT_EMPTY) == most, "then the drum is unloaded");

		// the bed takes its time; a cycle takes its things only at the end
		Master m = new Master().hydrogen(500);
		m.inventory.setStackInSlot(SLOT_HOPPER, new ItemStack(IAContent.itemYellowcake, 3));
		m.run(BED_TICKS, ENERGY);
		check(m.bed == BED_TICKS && m.progress == 0 && m.state == STATE_LIFTING, "lifts first");
		m.run(CYCLE_TICKS - 1, ENERGY);
		check(m.state == STATE_RUNNING && m.in(SLOT_HOPPER) == 3 && m.hydrogen.getFluidAmount() == 500 && m.in(SLOT_POWDER) == 0, "all stays until the end");
		m.run(1, ENERGY);
		check(m.in(SLOT_HOPPER) == 2 && m.hydrogen.getFluidAmount() == 250 && m.in(SLOT_POWDER) == 1 && m.water.getFluidAmount() == 250, "one cycle");
		check(m.water.getFluid().getFluid() == FluidRegistry.WATER, "water");

		// power cut half way: a short one is not felt, a long one settles the bed; the cycle keeps its place
		m.run(CYCLE_TICKS / 2, ENERGY);
		int at = m.progress;
		m.energy.set(0);
		m.run(COAST_TICKS, 0);
		check(m.bed == BED_TICKS && m.state == STATE_NO_POWER, "coasts");
		m.run(BED_TICKS, 0);
		check(m.bed == 0 && m.progress == at && m.in(SLOT_HOPPER) == 2, "settles, the cycle waits");
		m.run(BED_TICKS + CYCLE_TICKS - at, ENERGY);
		check(m.in(SLOT_HOPPER) == 1 && m.in(SLOT_POWDER) == 2 && m.hydrogen.getFluidAmount() == 0, "ends the cycle after lifting again");

		// no hydrogen: settles too; back, it goes on
		m.run(COAST_TICKS + BED_TICKS, ENERGY);
		check(m.bed == 0 && m.state == STATE_NO_INPUT, "no hydrogen, no bed");
		m.hydrogen(250).run(BED_TICKS + CYCLE_TICKS, ENERGY);
		check(m.in(SLOT_HOPPER) == 0 && m.in(SLOT_POWDER) == 3, "goes on");

		// nothing to do: the bed is held with little power
		m.hydrogen(1000).run(BED_TICKS, ENERGY);
		m.energy.set(1000);
		m.run(10, 0);
		check(m.bed == BED_TICKS && m.state == STATE_NO_INPUT && m.energy.getEnergyStored() == 1000 - 10 * HOLD_ENERGY, "held");

		// outputs full: nothing is used
		m.inventory.setStackInSlot(SLOT_HOPPER, new ItemStack(IAContent.itemYellowcake, 9));
		m.inventory.setStackInSlot(SLOT_POWDER, new ItemStack(IAContent.itemUraniumDioxide, 64));
		m.run(CYCLE_TICKS * 2, ENERGY);
		check(m.state == STATE_OUTPUT_FULL && m.in(SLOT_HOPPER) == 9 && m.progress == 0, "powder full");
		m.inventory.setStackInSlot(SLOT_POWDER, ItemStack.EMPTY);
		m.water.fillInternal(new FluidStack(FluidRegistry.WATER, 16000), true);
		m.run(CYCLE_TICKS * 2, ENERGY);
		check(m.state == STATE_OUTPUT_FULL && m.in(SLOT_HOPPER) == 9, "water full");
		check(m.hopperSignal() == 1 + 9 * 14 / 64, "comparator: " + m.hopperSignal());

		// redstone, and the hammer's inversion
		m.water.drainInternal(16000, true);
		m.signal = true;
		m.run(50, ENERGY);
		check(m.state == STATE_DISABLED && m.progress == 0, "stopped by a signal");
		m.redstoneInverted = true;
		m.run(BED_TICKS + CYCLE_TICKS, ENERGY);
		check(m.in(SLOT_POWDER) == 1, "inverted: works with it");
	}

	private static ItemStack copies(ItemStack stack, int n)
	{
		stack.setCount(n);
		return stack;
	}
}
