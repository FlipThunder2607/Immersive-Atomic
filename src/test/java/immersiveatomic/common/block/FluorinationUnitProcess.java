package immersiveatomic.common.block;

import blusunrize.immersiveengineering.common.IEContent;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.multiblock.MultiblockFluorinationUnit;
import immersiveatomic.common.multiblock.MultiblockHydrofluorinator;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.CapabilityItemHandler;

import static immersiveatomic.common.block.ReductionUnitProcess.check;
import static immersiveatomic.common.block.TileFluorinationUnit.*;
import static immersiveatomic.common.multiblock.FluorinationUnitStructure.*;

/** The Fluorination Unit's process, tick by tick, and the row it closes (run by FluorinationUnitTest). */
public class FluorinationUnitProcess
{
	static class Master extends TileFluorinationUnit
	{
		boolean signal;

		@Override public boolean isMaster() { return true; }

		@Override boolean signalled() { return signal; }

		Master run(int ticks, int power)
		{
			for(int i = 0; i < ticks; i++)
			{
				energy.receiveEnergy(power, false);
				process();
			}
			return this;
		}

		int in(int slot) { return inventory.getStackInSlot(slot).getCount(); }

		Master with(int salt, int hf, int electrodes)
		{
			inventory.setStackInSlot(SLOT_SALT, salt == 0 ? ItemStack.EMPTY : new ItemStack(IAContent.itemGreenSalt, salt));
			acid.fill(new FluidStack(IAContent.fluidHydrofluoricAcid, hf), true);
			oil.fill(new FluidStack(IAPlantFluids.insulatingOil, 4000), true);
			for(int e = 0; e < electrodes; e++)
				inventory.setStackInSlot(SLOT_ELECTRODE + e, new ItemStack(IEContent.itemGraphiteElectrode));
			return this;
		}
	}

	private static Item item(String name)
	{
		Item i = new Item().setRegistryName("minecraft", name);
		ForgeRegistries.ITEMS.register(i);
		return i;
	}

	public static void content()
	{
		IAContent.itemFluorinationAsh = item("test_fluorination_ash");
		IAContent.fluidUF6 = EnrichmentUnitProcess.fluid("test_natural_hexafluoride");
		IAPlantFluids.insulatingOil = EnrichmentUnitProcess.fluid("test_insulating_oil");
		if(IEContent.itemGraphiteElectrode == null)
		{
			IEContent.itemGraphiteElectrode = new blusunrize.immersiveengineering.common.items.ItemGraphiteElectrode();
		}
		if(IEContent.itemGraphiteElectrode.getRegistryName() == null)
			IEContent.itemGraphiteElectrode.setRegistryName("minecraft", "test_electrode");
		if(!ForgeRegistries.ITEMS.containsValue(IEContent.itemGraphiteElectrode))
			ForgeRegistries.ITEMS.register(IEContent.itemGraphiteElectrode);
		net.minecraft.tileentity.TileEntity.register("test_fluorination_master", Master.class);
	}

	public static void ports(World world, int[][] ports, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		for(int[] p : ports)
		{
			if(p[3] == PORT_REDSTONE)
				continue;
			TileFluorinationUnit t = (TileFluorinationUnit)world.getTileEntity(MultiblockFluorinationUnit.instance.toWorld(trigger, facing, mirror, p[0], p[1], p[2]));
			check(t.getPort() == p[3] && t.getMaster() != null, "port " + p[3] + " is " + t.getPort());
			check(p[3] == PORT_ENERGY || world.getTileEntity(t.getPos().offset(t.portWorldFace())) == null, "port " + p[3] + " looks out");
			EnumFacing face = p[3] == PORT_ENERGY ? EnumFacing.UP : t.portWorldFace();
			boolean items = p[3] == PORT_SALT || p[3] == PORT_ASH;
			check(t.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face) == items
					&& t.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face) == (!items && p[3] != PORT_ENERGY)
					&& t.hasCapability(CapabilityEnergy.ENERGY, face) == (p[3] == PORT_ENERGY), "port " + p[3] + " serves its own thing only");
		}
	}

	/** The three machines in a row, formed: the salt handed over, the acid shared, the hydrogen back; then the middle one taken away. */
	public static void row(World world, java.util.Collection<net.minecraft.tileentity.TileEntity> tiles, BlockPos[] triggers, EnumFacing facing, boolean mirror)
	{
		String who = facing + (mirror ? " mirrored" : "");
		TileReductionUnit first = ((TileReductionUnit)world.getTileEntity(triggers[0])).getMaster();
		TileHydrofluorinator middle = ((TileHydrofluorinator)world.getTileEntity(triggers[1])).getMaster();
		TileFluorinationUnit last = ((TileFluorinationUnit)world.getTileEntity(triggers[2])).getMaster();
		check(first.beside(-1) == null && first.beside(1) == middle && middle.beside(-1) == first && middle.beside(1) == last && last.beside(-1) == middle && last.beside(1) == null, who + ": the row");
		check(last.reduction() == first && first.hydrogenBack() == last.hydrogen, who + ": the hydrogen's way");
		// only the rack's ends that meet are joined
		int[] left = {0, 0, 0}, right = {0, 0, 0};
		for(net.minecraft.tileentity.TileEntity te : tiles)
			if(te instanceof TileRowMachine)
			{
				TileRowMachine m = (TileRowMachine)te;
				int j = m.joined(world);
				left[m.place()] += j == TileRowMachine.JOINED_LEFT ? 1 : 0;
				right[m.place()] += j == TileRowMachine.JOINED_RIGHT ? 1 : 0;
			}
		check(left[0] == 0 && right[0] >= 2 && left[1] >= 2 && right[1] >= 2 && left[2] >= 2 && right[2] == 0, who + ": the rack's ends");

		// the salt goes over
		TileHydrofluorinator out = (TileHydrofluorinator)world.getTileEntity(MultiblockHydrofluorinator.instance.toWorld(triggers[1], facing, mirror, -5, -1, 7));
		middle.inventory.setStackInSlot(TileHydrofluorinator.SLOT_SALT, new ItemStack(IAContent.itemGreenSalt, 2));
		out.push();
		check(last.inventory.getStackInSlot(SLOT_SALT).getCount() == 1 && middle.inventory.getStackInSlot(TileHydrofluorinator.SLOT_SALT).getCount() == 1, who + ": salt handed over");

		// 600 + 600 mB of acid: neither has a cycle's 1,000 alone; together they do
		middle.acid.fill(new FluidStack(IAContent.fluidHydrofluoricAcid, 600), true);
		last.acid.fill(new FluidStack(IAContent.fluidHydrofluoricAcid, 600), true);
		middle.inventory.setStackInSlot(TileHydrofluorinator.SLOT_POWDER, new ItemStack(IAContent.itemUraniumDioxide));
		check(middle.canWork(), who + ": the shared acid counts");
		middle.progress = TileHydrofluorinator.CYCLE_TICKS - 1;
		middle.cycle();
		check(middle.acid.getFluidAmount() == 0 && last.acid.getFluidAmount() == 200, who + ": taken from both: " + middle.acid.getFluidAmount() + ", " + last.acid.getFluidAmount());
		TileRowMachine.level(middle.acid, last.acid);
		check(middle.acid.getFluidAmount() == 100 && last.acid.getFluidAmount() == 100, who + ": levelled");

		// the hydrogen that comes back is used first
		first.hydrogen.fill(new FluidStack(IAContent.fluidHydrogen, 1000), true);
		last.hydrogen.fillInternal(new FluidStack(IAContent.fluidHydrogen, 100), true);
		TileRowMachine.take(TileReductionUnit.HYDROGEN_PER_CYCLE, first.hydrogenBack(), first.hydrogen);
		check(last.hydrogen.getFluidAmount() == 0 && first.hydrogen.getFluidAmount() == 1000 - TileReductionUnit.HYDROGEN_PER_CYCLE + 100, who + ": hydrogen back first");
		last.hydrogen.fillInternal(new FluidStack(IAContent.fluidHydrogen, 9000), true);
		check(last.spareHydrogen() == 1000, who + ": its port keeps half a tank for the row");

		for(int i = 0; i < middle.inventory.getSlots(); i++)        // the test's world cannot drop items
			middle.inventory.setStackInSlot(i, ItemStack.EMPTY);
		world.setBlockState(middle.getPos(), net.minecraft.init.Blocks.AIR.getDefaultState());
		check(first.beside(1) == null && last.beside(-1) == null && last.reduction() == null && last.acidBeside() == null && first.hydrogenBack() == null, who + ": the middle one gone");
		check(last.spareHydrogen() == 9000, who + ": alone, all of it");
	}

	/** Without the Reduction Unit the acid is still shared, and the hydrogen leaves by its port. */
	public static void pair(World world, BlockPos hydro, BlockPos trigger)
	{
		TileHydrofluorinator middle = ((TileHydrofluorinator)world.getTileEntity(hydro)).getMaster();
		TileFluorinationUnit last = ((TileFluorinationUnit)world.getTileEntity(trigger)).getMaster();
		check(last.acidBeside() == middle.acid && middle.acidBeside() == last.acid && last.reduction() == null, "two in a row");
	}

	public static void run()
	{
		// what goes in: salt to its slot, electrodes to the empty cells, one each
		Master t = new Master();
		check(!t.saltPort.insertItem(0, new ItemStack(IAContent.itemUraniumDioxide), false).isEmpty(), "salt and electrodes only");
		check(t.saltPort.insertItem(0, new ItemStack(IAContent.itemGreenSalt, 2), false).isEmpty() && t.saltPort.extractItem(0, 1, false).isEmpty(), "in, and not back");
		for(int e = 0; e < ELECTRODES; e++)
			check(t.saltPort.insertItem(0, new ItemStack(IEContent.itemGraphiteElectrode), false).isEmpty() && t.in(SLOT_ELECTRODE + e) == 1, "electrode " + e);
		check(!t.saltPort.insertItem(0, new ItemStack(IEContent.itemGraphiteElectrode), false).isEmpty() && t.electrodes() == 7, "no fourth electrode");
		check(t.acid.fill(new FluidStack(IAContent.fluidHydrogen, 100), true) == 0 && t.oil.fill(new FluidStack(IAContent.fluidHydrogen, 100), true) == 0, "their own fluids only");

		// ten seconds of filling with three electrodes; then a cycle, which takes its things only at the end
		t.with(6, 3000, 0).run(CHARGE_FULL / 3 - 1, ENERGY);
		check(t.charge == CHARGE_FULL - 3 && t.progress == 0 && t.state == STATE_CHARGING && t.chargeSignal() == 14, "fills first: " + t.charge);
		t.run(CYCLE_TICKS - 1, ENERGY);
		check(t.state == STATE_RUNNING && t.in(SLOT_SALT) == 6 && t.acid.getFluidAmount() == 3000 && t.hexafluoride.getFluidAmount() == 0, "all stays until the end");
		t.run(1, ENERGY);
		check(t.in(SLOT_SALT) == 5 && t.acid.getFluidAmount() == 2500 && t.hexafluoride.getFluidAmount() == 1000 && t.hydrogen.getFluidAmount() == 125
				&& t.hexafluoride.getFluid().getFluid() == IAContent.fluidUF6 && t.in(SLOT_ASH) == 0, "one cycle");
		t.run(CYCLE_TICKS * 3, ENERGY);
		check(t.in(SLOT_ASH) == 1 && t.in(SLOT_SALT) == 2 && t.hexafluoride.getFluidAmount() == 4000 && t.oil.getFluidAmount() < 4000, "ash after four; oil " + t.oil.getFluidAmount());
		check(t.inventory.getStackInSlot(SLOT_ELECTRODE).getItemDamage() > 0, "the electrodes wear");

		// power cut half way: the charge falls slowly, the cycle waits; saved and loaded there
		t.run(CYCLE_TICKS / 2, ENERGY);
		t.energy.set(0);
		t.run(120, 0);
		check(t.state == STATE_NO_POWER && t.charge == CHARGE_FULL - 120 && t.progress == CYCLE_TICKS / 2 && t.in(SLOT_SALT) == 2, "pauses: " + t.charge);
		Master b = new Master();
		b.readFromNBT(t.writeToNBT(new NBTTagCompound()));
		check(b.charge == t.charge && b.progress == t.progress && b.cycles == t.cycles && b.hexafluoride.getFluidAmount() == 4000 && b.oil.getFluidAmount() == t.oil.getFluidAmount()
				&& b.electrodes() == 7, "saved: " + b.charge + ", " + b.progress + ", " + b.cycles + ", " + b.hexafluoride.getFluidAmount() + ", " + b.oil.getFluidAmount() + ", " + b.electrodes());
		b.run(39, ENERGY);
		check(b.charge == CHARGE_FULL - 3 && b.progress == CYCLE_TICKS / 2, "makes up the lost charge");
		b.run(CYCLE_TICKS / 2, ENERGY);
		check(b.in(SLOT_SALT) == 1 && b.hexafluoride.getFluidAmount() == 5000, "goes on from where it was");

		// fewer electrodes fill slower; none, no work; one that wears out leaves its cell
		Master one = new Master().with(3, 3000, 1).run(CHARGE_FULL / 3, ENERGY);
		check(one.charge == CHARGE_FULL / 3, "one electrode: a third of the pace");
		check(new Master().with(3, 3000, 0).run(50, ENERGY).state == STATE_NO_INPUT, "no electrode");
		ItemStack worn = new ItemStack(IEContent.itemGraphiteElectrode);
		worn.setItemDamage(worn.getMaxDamage() - 1);
		if(worn.getItemDamage() > 0)
			one.inventory.setStackInSlot(SLOT_ELECTRODE, worn);
		one.run(WEAR_STEP * 2, ENERGY);
		check(one.electrodes() == 0 && one.state == STATE_NO_INPUT, "worn out: " + one.electrodes());

		// no salt: fills all the same, and holds it on little power, the oil and the electrodes spared; switched off, or out of acid, it falls
		Master e = new Master().with(0, 1000, 3).run(CHARGE_FULL / 3 - 1, ENERGY);
		check(e.state == STATE_CHARGING && e.charge == CHARGE_FULL - 3, "fills without salt");
		e.run(1, ENERGY);
		int oil = e.oil.getFluidAmount(), wear = e.inventory.getStackInSlot(SLOT_ELECTRODE).getItemDamage();
		e.run(1000, HOLD_ENERGY);
		check(e.state == STATE_NO_INPUT && e.charge == CHARGE_FULL && e.oil.getFluidAmount() == oil && e.inventory.getStackInSlot(SLOT_ELECTRODE).getItemDamage() == wear, "held full: " + e.charge);
		e.with(1, 0, 0).run(CYCLE_TICKS, ENERGY);
		check(e.in(SLOT_SALT) == 0 && e.hexafluoride.getFluidAmount() == 1000, "works at once when the salt comes");
		e.signal = true;
		check(e.run(100, ENERGY).charge == CHARGE_FULL - 100, "switched off, it falls");
		e.signal = false;
		e.acid.drainInternal(16000, true);
		check(e.run(100, ENERGY).charge == CHARGE_FULL - 200 && e.state == STATE_NO_INPUT, "without acid too");
		// half the power: slower, but it gets there
		check(new Master().with(1, 500, 3).run(3 * (CHARGE_FULL / 3 + CYCLE_TICKS), ENERGY / 2).hexafluoride.getFluidAmount() == 1000, "half the power");

		// without oil; with the outputs full
		Master f = new Master().with(5, 5000, 3);
		f.oil.drainInternal(4000, true);
		check(f.run(50, ENERGY).state == STATE_NO_INPUT, "no oil");
		f.oil.fill(new FluidStack(IAPlantFluids.insulatingOil, 4000), true);
		for(FluidTank full : new FluidTank[]{f.hexafluoride, f.hydrogen})
		{
			full.fillInternal(new FluidStack(full == f.hydrogen ? IAContent.fluidHydrogen : IAContent.fluidUF6, 15950), true);
			f.run(CYCLE_TICKS * 2, ENERGY);
			check(f.state == STATE_OUTPUT_FULL && f.charge == CHARGE_FULL && f.in(SLOT_SALT) == 5, "full");
			full.drainInternal(16000, true);
		}
		f.cycles = CYCLES_PER_ASH - 1;
		f.inventory.setStackInSlot(SLOT_ASH, new ItemStack(IAContent.itemFluorinationAsh, 64));
		check(f.run(20, ENERGY).state == STATE_OUTPUT_FULL, "ash full, when the next cycle makes some");
		f.cycles = 0;
		check(f.run(20, ENERGY).state == STATE_RUNNING, "and only then");

		// redstone, and the hammer's inversion
		f.signal = true;
		check(f.run(5, ENERGY).state == STATE_DISABLED, "stopped by a signal");
		f.redstoneInverted = true;
		check(f.run(5, ENERGY).state == STATE_RUNNING, "inverted: works with it");
	}
}
