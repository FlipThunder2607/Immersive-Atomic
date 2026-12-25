package immersiveatomic.common.block;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.multiblock.MultiblockHydrofluorinator;
import immersiveatomic.common.multiblock.MultiblockReductionUnit;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.CapabilityItemHandler;

import static immersiveatomic.common.block.ReductionUnitProcess.check;
import static immersiveatomic.common.block.TileHydrofluorinator.*;
import static immersiveatomic.common.multiblock.HydrofluorinatorStructure.*;

/** The Hydrofluorinator's process, tick by tick (run by HydrofluorinatorTest): the heat, the cycle, and that nothing is made or lost. */
public class HydrofluorinatorProcess
{
	static class Master extends TileHydrofluorinator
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

		Master with(int powder, int hf)
		{
			inventory.setStackInSlot(SLOT_POWDER, powder == 0 ? ItemStack.EMPTY : new ItemStack(IAContent.itemUraniumDioxide, powder));
			acid.fill(new FluidStack(IAContent.fluidHydrofluoricAcid, hf), true);
			return this;
		}
	}

	/** Forge fills these in as it loads; without it they are all null, and every port would serve everything. */
	@SuppressWarnings("unchecked")
	static void capabilities()
	{
		CapabilityItemHandler.register();
		CapabilityFluidHandler.register();
		CapabilityEnergy.register();
		java.util.Map<String, Capability<?>> made = net.minecraftforge.fml.relauncher.ReflectionHelper.getPrivateValue(CapabilityManager.class, CapabilityManager.INSTANCE, "providers");
		CapabilityItemHandler.ITEM_HANDLER_CAPABILITY = (Capability<net.minecraftforge.items.IItemHandler>)made.get(net.minecraftforge.items.IItemHandler.class.getName());
		CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY = (Capability<net.minecraftforge.fluids.capability.IFluidHandler>)made.get(net.minecraftforge.fluids.capability.IFluidHandler.class.getName());
		CapabilityEnergy.ENERGY = (Capability<net.minecraftforge.energy.IEnergyStorage>)made.get(net.minecraftforge.energy.IEnergyStorage.class.getName());
		check(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY != null && CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY != null && CapabilityEnergy.ENERGY != null, "capabilities");
	}

	public static void content()
	{
		capabilities();
		IAContent.itemGreenSalt = new Item().setRegistryName("minecraft", "test_salt");
		ForgeRegistries.ITEMS.register(IAContent.itemGreenSalt);
		IAContent.fluidHydrofluoricAcid = EnrichmentUnitProcess.fluid("test_acid");
		IAContent.fluidDiluteHydrofluoricAcid = EnrichmentUnitProcess.fluid("test_dilute_acid");
		net.minecraft.tileentity.TileEntity.register("test_hydrofluorinator_master", Master.class);
	}

	public static void ports(World world, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		int[][] at = {{-5, -1, -3, PORT_POWDER}, {-5, -1, 7, PORT_SALT}, {0, -1, -2, PORT_ACID}, {0, -1, 5, PORT_DILUTE}, {0, 2, 1, PORT_ENERGY}};
		for(int[] p : at)
		{
			TileHydrofluorinator t = (TileHydrofluorinator)world.getTileEntity(MultiblockHydrofluorinator.instance.toWorld(trigger, facing, mirror, p[0], p[1], p[2]));
			check(t.getPort() == p[3] && t.getMaster() != null, "port " + p[3] + " is " + t.getPort());
			check(p[3] == PORT_ENERGY || world.getTileEntity(t.getPos().offset(t.portWorldFace())) == null, "port " + p[3] + " looks out");
			EnumFacing face = p[3] == PORT_ENERGY ? EnumFacing.UP : t.portWorldFace();
			check(t.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face) == (p[3] == PORT_POWDER || p[3] == PORT_SALT)
					&& t.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face) == (p[3] == PORT_ACID || p[3] == PORT_DILUTE)
					&& t.hasCapability(CapabilityEnergy.ENERGY, face) == (p[3] == PORT_ENERGY), "port " + p[3] + " serves its own thing only");
		}
	}

	/** The Reduction Unit's powder goes straight into the machine beside it. */
	public static void handOver(World world, BlockPos reduction, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		TileReductionUnit out = (TileReductionUnit)world.getTileEntity(MultiblockReductionUnit.instance.toWorld(reduction, facing, mirror, -5, -1, 6));
		TileHydrofluorinator to = ((TileHydrofluorinator)world.getTileEntity(trigger)).getMaster();
		out.getMaster().inventory.setStackInSlot(TileReductionUnit.SLOT_POWDER, new ItemStack(IAContent.itemUraniumDioxide, 3));
		out.push();
		check(to.inventory.getStackInSlot(SLOT_POWDER).getCount() == 1 && out.getMaster().inventory.getStackInSlot(TileReductionUnit.SLOT_POWDER).getCount() == 2, "handed over: " + facing + ", " + mirror);
	}

	public static void run()
	{
		// what goes in
		Master t = new Master();
		check(!t.powderPort.insertItem(0, new ItemStack(IAContent.itemYellowcake), false).isEmpty(), "powder only");
		check(t.powderPort.insertItem(0, new ItemStack(IAContent.itemUraniumDioxide, 2), false).isEmpty() && t.powderPort.extractItem(0, 1, false).isEmpty(), "in, and not back");
		check(t.acid.fill(new FluidStack(IAContent.fluidHydrogen, 100), true) == 0, "acid only");

		// it heats first; a cycle takes its things only at the end
		t.with(3, 3000).run(HEAT_TICKS - 1, ENERGY);
		check(t.heat == HEAT_TICKS - 1 && t.progress == 0 && t.state == STATE_HEATING, "heats first");
		t.run(CYCLE_TICKS - 1, ENERGY);
		check(t.state == STATE_RUNNING && t.in(SLOT_POWDER) == 3 && t.acid.getFluidAmount() == 3000 && t.in(SLOT_SALT) == 0, "all stays until the end");
		t.run(1, ENERGY);
		check(t.in(SLOT_POWDER) == 2 && t.acid.getFluidAmount() == 2000 && t.in(SLOT_SALT) == 1 && t.dilute.getFluidAmount() == 500
				&& t.dilute.getFluid().getFluid() == IAContent.fluidDiluteHydrofluoricAcid, "one cycle");

		// power cut half way: cools slowly, keeps the cycle and the material; saved and loaded there; back, it makes up only the lost heat
		t.run(CYCLE_TICKS / 2, ENERGY);
		t.energy.set(0);
		t.run(200, 0);
		int lost = 200 / COOL_EVERY;
		check(t.state == STATE_NO_POWER && t.heat == HEAT_TICKS - lost && t.progress == CYCLE_TICKS / 2 && t.in(SLOT_POWDER) == 2, "pauses: " + t.heat);
		Master b = new Master();
		b.readFromNBT(t.writeToNBT(new NBTTagCompound()));
		check(b.heat == t.heat && b.progress == t.progress && b.in(SLOT_POWDER) == 2 && b.acid.getFluidAmount() == 2000, "saved");
		b.run(lost - 1, ENERGY);
		check(b.heat == HEAT_TICKS - 1 && b.progress == CYCLE_TICKS / 2, "makes up the lost heat");
		b.run(CYCLE_TICKS / 2, ENERGY);
		check(b.in(SLOT_SALT) == 2 && b.in(SLOT_POWDER) == 1 && b.acid.getFluidAmount() == 1000, "goes on from where it was");

		// the powder taken out half way: nothing comes of it
		b.run(CYCLE_TICKS / 2, ENERGY);
		b.inventory.setStackInSlot(SLOT_POWDER, ItemStack.EMPTY);
		b.run(1, ENERGY);
		check(b.progress == 0 && b.state == STATE_NO_INPUT && b.acid.getFluidAmount() == 1000 && b.in(SLOT_SALT) == 2, "starts anew");

		// nothing to do: held hot; switched off: goes cold, for the idle power
		b.run(1000, HOLD_ENERGY);
		check(b.heat == HEAT_TICKS && b.state == STATE_NO_INPUT, "held hot");
		b.signal = true;
		b.energy.set(1000);
		b.run(100, 0);
		check(b.heat == HEAT_TICKS - 25 && b.energy.getEnergyStored() == 1000 - 100 * IDLE_ENERGY, "cools: " + b.heat + ", " + b.energy.getEnergyStored());
		b.run(HEAT_TICKS * COOL_EVERY, ENERGY);
		check(b.heat == 0, "cold");

		// outputs full: nothing is used, and it waits hot
		Master f = new Master().with(5, 5000);
		f.inventory.setStackInSlot(SLOT_SALT, new ItemStack(IAContent.itemGreenSalt, 64));
		f.run(HEAT_TICKS + CYCLE_TICKS, ENERGY);
		check(f.state == STATE_OUTPUT_FULL && f.heat == HEAT_TICKS && f.in(SLOT_POWDER) == 5, "salt full");
		f.inventory.setStackInSlot(SLOT_SALT, ItemStack.EMPTY);
		f.dilute.fillInternal(new FluidStack(IAContent.fluidDiluteHydrofluoricAcid, 15600), true);
		f.run(HEAT_TICKS + CYCLE_TICKS, ENERGY);
		check(f.state == STATE_OUTPUT_FULL && f.in(SLOT_POWDER) == 5, "dilute acid full");

		// redstone, and the hammer's inversion
		f.dilute.drainInternal(16000, true);
		f.heat = 0;
		f.signal = true;
		f.run(50, ENERGY);
		check(f.state == STATE_DISABLED && f.heat == 0, "stopped by a signal");
		f.redstoneInverted = true;
		f.run(HEAT_TICKS + CYCLE_TICKS, ENERGY);
		check(f.in(SLOT_SALT) == 1, "inverted: works with it");
	}
}
