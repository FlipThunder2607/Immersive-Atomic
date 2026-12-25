package immersiveatomic.common.block;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.IARawMaterials;
import immersiveatomic.common.multiblock.MultiblockDistiller;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.CapabilityItemHandler;

import static immersiveatomic.common.block.EnrichmentUnitProcess.check;
import static immersiveatomic.common.block.TileDistiller.*;
import static immersiveatomic.common.multiblock.DistillerStructure.*;

/** The Distiller's process, tick by tick (run by DistillerTest): heating, water, oil, changing from one to the other, and that nothing is made or lost. */
public class DistillerProcess
{
	public static final int[][] SOUND_PARTS = {HEATER_PART, PUMP_PART, SCREW_PART};

	static class Master extends TileDistiller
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

		Master hot()
		{
			heat = 1;
			return this;
		}

		int fill(Fluid fluid, int amount) { return (fluid == IAContent.fluidSteam ? steam : feed).fill(new FluidStack(fluid, amount), true); }

		Master with(Fluid fluid, int amount)
		{
			check(fill(fluid, amount) == amount, "takes " + fluid.getName());
			return this;
		}

		int salt() { return inventory.getStackInSlot(SLOT_SALT).getCount(); }

		void has(int fedThere, int steamThere, Fluid product, int productThere, int saltThere, String when)
		{
			check(feed.getFluidAmount() == fedThere && steam.getFluidAmount() == steamThere && distillate.getFluidAmount() == productThere && salt() == saltThere
							&& (productThere == 0 || distillate.getFluid().getFluid() == product),
					when + ": " + feed.getFluidAmount() + " fed, " + steam.getFluidAmount() + " steam, " + distillate.getFluidAmount() + " made, " + salt() + " salt");
		}
	}

	public static void content()
	{
		HydrofluorinatorProcess.capabilities();
		ForgeRegistries.ITEMS.register(IARawMaterials.itemSalt = new Item().setRegistryName("minecraft", "test_salt"));
		IAPlantFluids.bleachedOil = EnrichmentUnitProcess.fluid("test_bleached_oil");
		IAPlantFluids.insulatingOil = EnrichmentUnitProcess.fluid("test_insulating_oil");
		IAPlantFluids.distilledWater = EnrichmentUnitProcess.fluid("test_distilled_water");
		IAContent.fluidSteam = EnrichmentUnitProcess.fluid("test_steam");
		net.minecraft.tileentity.TileEntity.register("test_distiller_master", Master.class);
	}

	public static void ports(World world, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		int[][] at = {{-3, -1, 0, PORT_FEED}, {0, -1, 3, PORT_STEAM}, {-1, -1, 8, PORT_DISTILLATE}, {-3, -1, 8, PORT_SALT}, {0, 2, 1, PORT_ENERGY}};
		for(int[] p : at)
		{
			TileDistiller t = (TileDistiller)world.getTileEntity(MultiblockDistiller.instance.toWorld(trigger, facing, mirror, p[0], p[1], p[2]));
			check(t.getPort() == p[3] && t.getMaster() != null, "port " + p[3] + " is " + t.getPort());
			for(EnumFacing face : EnumFacing.VALUES)
			{
				boolean own = face == (p[3] == PORT_ENERGY ? EnumFacing.UP : t.portWorldFace());
				check(t.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face) == (own && p[3] == PORT_SALT)
						&& t.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face) == (own && p[3] <= PORT_DISTILLATE)
						&& t.hasCapability(CapabilityEnergy.ENERGY, face) == (own && p[3] == PORT_ENERGY), "port " + p[3] + " serves its own thing only, on its own face: " + face);
			}
		}
	}

	public static void run()
	{
		Fluid water = FluidRegistry.WATER, oil = IAPlantFluids.bleachedOil, steam = IAContent.fluidSteam, distilled = IAPlantFluids.distilledWater, insulating = IAPlantFluids.insulatingOil;

		// what goes in, and what does not come back
		Master t = new Master();
		check(t.fill(steam, 0) == 0 && t.feed.fill(new FluidStack(steam, 100), true) == 0 && t.feed.fill(new FluidStack(insulating, 100), true) == 0 && t.steam.fill(new FluidStack(water, 100), true) == 0
				&& t.distillate.fill(new FluidStack(distilled, 100), true) == 0, "each tank its own fluids");
		t.with(water, 300);
		check(t.feed.drain(100, true) == null && !t.saltPort.insertItem(0, new ItemStack(IARawMaterials.itemSalt), false).isEmpty(), "in, and not back");

		// cold: heats first, and only then the batch; everything stays until its end
		t = new Master().with(water, 8000).run(HEAT_TICKS - 1, ENERGY);
		check(t.state == STATE_HEATING && t.heat < 1 && t.progress == 0, "heating");
		t.run(1, ENERGY);
		check(t.heat == 1 && t.progress == 1, "hot after exactly its time: " + t.heat);
		t.run(WATER_TICKS - 2, ENERGY).has(8000, 0, distilled, 0, 0, "all stays until the end");
		t.run(1, ENERGY).has(7000, 0, distilled, 900, 0, "a batch of water");
		t.run(2 * WATER_TICKS, ENERGY).has(5000, 0, distilled, 2700, 0, "three, and no salt yet");
		Master b = new Master();
		b.readFromNBT(t.writeToNBT(new NBTTagCompound()));
		b.run(WATER_TICKS, ENERGY).has(4000, 0, distilled, 3600, 1, "the fourth, saved and loaded before it: a salt");
		b.run(4 * WATER_TICKS, ENERGY).has(0, 0, distilled, 7200, 2, "the eighth: another");
		check(b.saltPort.extractItem(0, 1, false).getCount() == 1 && b.salt() == 1 && b.energy.getEnergyStored() == 0, "the salt goes out");
		b.run(1, ENERGY);
		check(b.state == STATE_NO_INPUT, "no more water");

		// water with steam: a quarter of the energy, a mB a tick, heating too; the heaters take over where it ends
		Master s = new Master().hot().with(water, 2000).with(steam, WATER_TICKS + 10).run(WATER_TICKS, STEAM_ENERGY);
		s.has(1000, 10, distilled, 900, 0, "on steam");
		check(s.steamed && STEAM_ENERGY == ENERGY / 4 && s.energy.getEnergyStored() == 0, "with a quarter of the energy");
		s.run(10, STEAM_ENERGY).run(WATER_TICKS - 10, ENERGY).has(0, 0, distilled, 1800, 0, "on, without it");
		check(!s.steamed, "the heaters are on");

		// oil: not without its steam, which it takes at the end
		Master o = new Master().hot().with(oil, 1000).with(steam, STEAM_PER_BATCH - 1).run(10, ENERGY);
		check(o.state == STATE_NO_INPUT && o.progress == 0, "not enough steam");
		o.hot().with(steam, 1).run(OIL_TICKS - 1, ENERGY).has(1000, STEAM_PER_BATCH, insulating, 0, 0, "all stays until the end");
		o.run(1, ENERGY).has(500, 0, insulating, 450, 0, "a batch of oil");

		// from oil to water: only once a batch is no longer in, and never the two products in one tank
		check(o.fill(water, 1000) == 0, "there is still a batch of oil");
		o.hot().with(steam, STEAM_PER_BATCH).run(OIL_TICKS, ENERGY).has(0, 0, insulating, 900, 0, "the last oil");
		o.hot().with(oil, 499);
		check(o.feed.fill(new FluidStack(water, 1000), false) == 1000 && o.feed.getFluidAmount() == 499, "asked, not done");
		o.with(water, 1000).run(10, ENERGY).has(1000, 0, insulating, 900, 0, "waits for the tank");
		check(o.state == STATE_OUTPUT_FULL, "the other product is in");
		o.distillate.drain(900, true);
		o.hot().run(WATER_TICKS, ENERGY).has(0, 0, distilled, 900, 0, "and goes on");
		o.with(water, 999);
		check(o.feed.fill(new FluidStack(water, 1), true) == 1 && o.feed.getFluidAmount() == 1000, "the same one adds up");

		// empty: heats up all the same, on the heaters, and leaves the oil its steam
		t = new Master().with(steam, 1000).run(HEAT_TICKS, ENERGY);
		check(t.heat == 1 && t.state == STATE_NO_INPUT && t.steam.getFluidAmount() == 1000, "hot before the feed comes: " + t.heat);
		t.run(COOL_TICKS, HOLD_ENERGY);
		check(t.heat == 1, "held hot");

		// switched off: cools slowly
		t = new Master().hot();
		t.signal = true;
		t.run(COOL_TICKS / 2, ENERGY);
		check(Math.abs(t.heat - .5) < .01, "half cold: " + t.heat);
		t.run(COOL_TICKS, ENERGY);
		check(t.heat == 0, "cold: " + t.heat);
		t.energy.set(1000);
		t.run(100, 0);
		check(t.energy.getEnergyStored() == 1000 - 100 * IDLE_ENERGY, "idle power: " + t.energy.getEnergyStored());

		// power cut half way, saved and loaded there: goes on from where it was; half the power: slower, but it gets there
		t = new Master().hot().with(water, 1000).run(WATER_TICKS / 2, ENERGY);
		t.energy.set(0);
		t.run(COOL_TICKS / 10, 0);
		check(t.state == STATE_NO_POWER && t.progress == WATER_TICKS / 2 && !t.fed && t.heat < .91F, "pauses, cooling");
		b = new Master();
		b.readFromNBT(t.writeToNBT(new NBTTagCompound()));
		check(b.progress == t.progress && b.heat == t.heat, "saved");
		b.run(HEAT_TICKS / 10 + WATER_TICKS / 2 + 5, ENERGY).has(0, 0, distilled, 900, 0, "goes on from where it was");
		new Master().with(water, 1000).run(3 * (HEAT_TICKS + WATER_TICKS), ENERGY / 2).has(0, 0, distilled, 900, 0, "half the power");

		// no room for what it gives: stops with nothing lost
		t = new Master().hot().with(water, 1000);
		t.distillate.fillInternal(new FluidStack(distilled, TANK_CAPACITY - 899), true);
		t.run(10, ENERGY).has(1000, 0, distilled, TANK_CAPACITY - 899, 0, "full");
		check(t.state == STATE_OUTPUT_FULL, "full");
		t = new Master().hot().with(water, 8000);
		t.inventory.setStackInSlot(SLOT_SALT, new ItemStack(IARawMaterials.itemSalt, 64));
		t.run(10 * WATER_TICKS, ENERGY).has(5000, 0, distilled, 2700, 64, "three batches, and then no room for the salt");
		check(t.state == STATE_OUTPUT_FULL, "the salt is in the way");

		// redstone, and the hammer's inversion
		t = new Master().with(water, 1000);
		t.signal = true;
		t.run(50, ENERGY);
		check(t.state == STATE_DISABLED && t.heat == 0, "stopped by a signal");
		t.redstoneInverted = true;
		t.run(HEAT_TICKS + WATER_TICKS, ENERGY).has(0, 0, distilled, 900, 0, "inverted: works with it");
	}
}
