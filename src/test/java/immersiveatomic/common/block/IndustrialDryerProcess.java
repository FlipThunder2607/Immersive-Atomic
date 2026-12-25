package immersiveatomic.common.block;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.item.ItemConcentrateDrum;
import immersiveatomic.common.multiblock.MultiblockIndustrialDryer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import static immersiveatomic.common.block.EnrichmentUnitProcess.check;
import static immersiveatomic.common.block.TileIndustrialDryer.*;
import static immersiveatomic.common.multiblock.IndustrialDryerStructure.*;

/** The Industrial Dryer's ports, drums and process, tick by tick (run by IndustrialDryerTest). */
public class IndustrialDryerProcess
{
	static final int FULL = MOTOR_ENERGY + HEAT_ENERGY;

	static class Master extends TileIndustrialDryer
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

		Master with(int wet, int steamIn, int solutionIn)
		{
			inventory.setStackInSlot(SLOT_WET, wet == 0 ? ItemStack.EMPTY : new ItemStack(IAContent.itemWetConcentrate, wet));
			steam.fill(new FluidStack(IAContent.fluidSteam, steamIn), true);
			solution.fill(new FluidStack(IAContent.fluidStrippingSolution, solutionIn), true);
			return this;
		}

		/** Until the batch is out; how many ticks that took. */
		int batch(int power)
		{
			int n = 0, before = in(SLOT_YELLOWCAKE);
			float arrow = 0;
			while(in(SLOT_YELLOWCAKE) == before)
			{
				check(++n < 20000, "the batch ends");
				run(1, power);
				check(arrowDone() >= arrow || in(SLOT_YELLOWCAKE) != before, "the arrow never goes back");
				arrow = arrowDone();
			}
			return n;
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
		HydrofluorinatorProcess.capabilities();
		IAContent.itemWetConcentrate = item("test_wet");
		IAContent.itemYellowcake = item("test_yellowcake");
		BlockConcentrateDrum drum = new BlockConcentrateDrum();
		ForgeRegistries.BLOCKS.register(drum);
		ForgeRegistries.ITEMS.register(IAContent.itemConcentrateDrum = new ItemConcentrateDrum(drum));
		IAContent.fluidSteam = EnrichmentUnitProcess.fluid("test_steam");
		IAContent.fluidStrippingSolution = EnrichmentUnitProcess.fluid("test_stripping");
		net.minecraft.tileentity.TileEntity.register("test_dryer_master", Master.class);
	}

	private static TileIndustrialDryer part(World world, BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz)
	{
		return (TileIndustrialDryer)world.getTileEntity(MultiblockIndustrialDryer.instance.toWorld(trigger, facing, mirror, dx, dy, dz));
	}

	private static IItemHandler items(TileIndustrialDryer t)
	{
		return t.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, t.portWorldFace());
	}

	public static void ports(World world, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		int[][] at = {{-2, -1, -3, PORT_DRUM}, {-2, 0, -3, PORT_DRUM}, {0, -1, -3, PORT_STEAM}, {0, -1, -1, PORT_WET}, {0, -1, 3, PORT_SOLUTION}, {-2, -1, 5, PORT_YELLOWCAKE}, {-2, 0, 5, PORT_BELT}, {0, -1, 5, PORT_WATER},
				{0, 2, 1, PORT_ENERGY}};
		for(int[] p : at)
		{
			TileIndustrialDryer t = part(world, trigger, facing, mirror, p[0], p[1], p[2]);
			check(t.getPort() == p[3] && t.getMaster() != null, "port " + p[3] + " is " + t.getPort());
			check(p[3] == PORT_ENERGY || world.getTileEntity(t.getPos().offset(t.portWorldFace())) == null, "port " + p[3] + " looks out");
			boolean fluid = p[3] == PORT_STEAM || p[3] == PORT_SOLUTION || p[3] == PORT_WATER;
			for(EnumFacing face : EnumFacing.VALUES)
			{
				boolean own = face == (p[3] == PORT_ENERGY ? EnumFacing.UP : t.portWorldFace());
				check(t.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face) == (own && !fluid && p[3] != PORT_ENERGY)
						&& t.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face) == (own && fluid)
						&& t.hasCapability(CapabilityEnergy.ENERGY, face) == (own && p[3] == PORT_ENERGY), "port " + p[3] + " serves its own thing only, on its own face: " + face);
			}
		}

		// the drums: in at the conveyor's start (or the base), full at its end, the loose yellowcake at the base only
		TileIndustrialDryer m = part(world, trigger, facing, mirror, 0, 0, 0).getMaster(), end = part(world, trigger, facing, mirror, -2, 0, 5);
		IItemHandler belt = items(end), base = items(part(world, trigger, facing, mirror, -2, -1, 5));
		m.inventory.setStackInSlot(SLOT_YELLOWCAKE, new ItemStack(IAContent.itemYellowcake, 60));
		check(belt.getStackInSlot(0).isEmpty() && belt.extractItem(0, 1, true).isEmpty() && base.extractItem(1, 1, true).getItem() == IAContent.itemYellowcake, "no drums: loose, at the base");
		for(int dy = -1; dy <= 0; dy++)
			check(items(part(world, trigger, facing, mirror, -2, dy, -3)).insertItem(0, ItemConcentrateDrum.withContents(0), false).isEmpty(), "a drum in at " + dy);
		check(!items(part(world, trigger, facing, mirror, -2, 0, -3)).insertItem(0, new ItemStack(IAContent.itemYellowcake), false).isEmpty(), "drums only");
		check(base.extractItem(1, 1, true).isEmpty(), "with drums the yellowcake goes into them");
		for(int i = 0; i < DRUM_ARRIVE_TICKS + 60 * DRUM_POUR_EVERY + 10; i++)
			m.loadDrums();
		check(m.inventory.getStackInSlot(SLOT_YELLOWCAKE).isEmpty() && ItemConcentrateDrum.contents(m.inventory.getStackInSlot(SLOT_DRUM_FILLING)) == 60 && m.drumState == DRUM_FILLING, "60 in the drum, waiting");
		m.inventory.setStackInSlot(SLOT_YELLOWCAKE, new ItemStack(IAContent.itemYellowcake, 5));
		for(int i = 0; i < 5 * DRUM_POUR_EVERY + 10; i++)
			m.loadDrums();
		check(ItemConcentrateDrum.contents(belt.getStackInSlot(0)) == 64 && m.inventory.getStackInSlot(SLOT_YELLOWCAKE).getCount() == 1, "a full drum, one left over");
		BlockPos out = end.getPos().offset(end.portWorldFace());
		world.setBlockState(out, Blocks.CHEST.getDefaultState());
		TileEntityChest chest = (TileEntityChest)world.getTileEntity(out);
		end.push();
		end.push();
		check(ItemConcentrateDrum.contents(chest.getStackInSlot(0)) == 64 && chest.getStackInSlot(1).isEmpty() && belt.getStackInSlot(0).isEmpty(), "the conveyor's end gives the full drum, once");
		chest.clear();
		world.setBlockState(out, Blocks.AIR.getDefaultState());
		for(int i = 0; i < SLOTS; i++)
			m.inventory.setStackInSlot(i, ItemStack.EMPTY);
	}

	public static void run()
	{
		// what goes in
		Master t = new Master();
		check(!t.wetPort.insertItem(0, new ItemStack(IAContent.itemYellowcake), false).isEmpty() && t.wetPort.insertItem(0, new ItemStack(IAContent.itemWetConcentrate, 8), false).isEmpty(), "wet concentrate only");
		check(t.steam.fill(new FluidStack(FluidRegistry.WATER, 100), true) == 0 && t.solution.fill(new FluidStack(IAContent.fluidSteam, 100), true) == 0 && t.steam.drain(1, false) == null, "each supply its own fluid, and none back");

		// on energy: cold, then hot, with what the manual says
		int power = 0;
		check(t.batch(FULL) == batchTicks() + HEAT_TICKS - 1, "a cold batch heats up first");
		check(t.in(SLOT_YELLOWCAKE) == 8 && t.water.getFluidAmount() == WATER_PER_BATCH && t.in(SLOT_WET) == 0 && t.fines == 0, "a batch");
		t.with(8, 0, 0);
		t.energy.set(ENERGY_CAPACITY);
		int stored = t.energy.getEnergyStored(), ticks = 0;
		for(; t.in(SLOT_YELLOWCAKE) == 8; ticks++)
		{
			if(t.energy.getEnergyStored() < FULL)
			{
				power += stored - t.energy.getEnergyStored();
				t.energy.set(stored);
			}
			t.run(1, 0);
		}
		power += stored - t.energy.getEnergyStored();
		check(ticks == batchTicks() && power == 46400, "a hot batch: " + ticks + " ticks, " + power + " IF");

		// steam in place of the heaters; it runs out half way and they take over
		t.with(8, 1000, 0);
		t.run(LOAD_TICKS + 500, MOTOR_ENERGY);
		check(t.steam.getFluidAmount() == 500 && !t.electric && t.state == STATE_RUNNING, "on steam, 1 mB a tick: " + t.steam.getFluidAmount());
		t.energy.set(0);
		t.run(1, 0);
		check(t.state == STATE_NO_POWER && t.steam.getFluidAmount() == 500 && t.heat < 1, "without power no steam goes");
		t.batch(FULL);
		check(t.steam.getFluidAmount() == 0 && t.electric == false && t.in(SLOT_YELLOWCAKE) == 24, "goes on without it");

		// washed: one more every four, and only the washed ones count
		t = new Master().with(64, 0, 4000);
		for(int i = 1; i <= 8; i++)
		{
			if(i == 4)
				t.inventory.setStackInSlot(SLOT_YELLOWCAKE, ItemStack.EMPTY);
			int before = t.in(SLOT_YELLOWCAKE);
			t.batch(FULL);
			check(t.in(SLOT_YELLOWCAKE) - before == (i % FINES_EVERY == 0 ? 9 : 8) && t.solution.getFluidAmount() == 4000 - SOLUTION_PER_BATCH * i, "washed batch " + i);
		}
		check(t.water.getFluidAmount() == 8 * WATER_PER_BATCH && t.in(SLOT_WET) == 0, "eight batches' water");

		// a power cut in the middle, saved and loaded there: waits, cools, heats up again and loses nothing
		t = new Master().with(8, 0, 500).run(LOAD_TICKS + HEAT_TICKS - 1 + 900, FULL);
		check(t.phaseTicks == 900 && t.heat == 1, "half dry");
		t.energy.set(0);
		t.run(COOL_TICKS / 2, 0);
		check(t.state == STATE_NO_POWER && t.phaseTicks == 900 && Math.abs(t.heat - .5F) < .01F, "waits and cools: " + t.heat);
		Master b = new Master();
		b.readFromNBT(t.writeToNBT(new NBTTagCompound()));
		int left = b.batch(FULL);
		check(Math.abs(left - (HEAT_TICKS / 2 + DRY_TICKS - 900 + DISCHARGE_TICKS)) <= 2 && b.in(SLOT_YELLOWCAKE) == 8 && b.water.getFluidAmount() == WATER_PER_BATCH && b.fines == 1, "goes on from where it was: " + left);

		// waiting: held hot; switched off: cools down to nothing, on the idle energy
		b.run(COOL_TICKS, HOLD_ENERGY);
		check(b.state == STATE_NO_INPUT && b.heat == 1, "held hot");
		b.signal = true;
		b.energy.set(5000);
		b.run(COOL_TICKS + 5, 0);
		check(b.state == STATE_DISABLED && b.heat == 0 && b.energy.getEnergyStored() == 5000 - (COOL_TICKS + 5) * IDLE_ENERGY, "idle");

		// no room: does not start, and keeps what it has; the bonus counts too
		t = new Master().with(8, 0, 500);
		t.fines = 3;
		t.inventory.setStackInSlot(SLOT_YELLOWCAKE, new ItemStack(IAContent.itemYellowcake, 56));
		t.heat = 1;
		t.run(100, FULL);
		check(t.state == STATE_OUTPUT_FULL && t.in(SLOT_WET) == 8 && t.solution.getFluidAmount() == 500, "no room for the ninth");
		t.inventory.setStackInSlot(SLOT_YELLOWCAKE, ItemStack.EMPTY);
		t.water.fillInternal(new FluidStack(FluidRegistry.WATER, WATER_CAPACITY - WATER_PER_BATCH + 1), true);
		t.run(100, FULL);
		check(t.state == STATE_OUTPUT_FULL && t.in(SLOT_WET) == 8, "no room for the water");

		// redstone, and the hammer's inversion; a batch under way waits
		t.water.drainInternal(1000, true);
		t.run(10, FULL);
		t.signal = true;
		t.run(50, FULL);
		check(t.state == STATE_DISABLED && t.phaseTicks == 10, "stopped by a signal");
		t.redstoneInverted = true;
		t.batch(FULL);
		check(t.in(SLOT_YELLOWCAKE) == 9, "inverted: works with it");
	}
}
