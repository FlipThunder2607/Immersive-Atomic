package immersiveatomic.common.block;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.multiblock.MultiblockNeutralizer;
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
import static immersiveatomic.common.block.TileNeutralizer.*;
import static immersiveatomic.common.multiblock.NeutralizerStructure.*;

/** The Neutralizer's process, tick by tick (run by NeutralizerTest): what each residue gives, and that nothing is made or lost. */
public class NeutralizerProcess
{
	static class Master extends TileNeutralizer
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

		Master with(int lime, Fluid fluid, int amount)
		{
			inventory.setStackInSlot(SLOT_LIME, lime == 0 ? ItemStack.EMPTY : new ItemStack(IAContent.itemQuicklime, lime));
			residue.fill(new FluidStack(fluid, amount), true);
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
		HydrofluorinatorProcess.capabilities();
		IAContent.itemQuicklime = item("test_quicklime");
		IAContent.itemGypsum = item("test_gypsum");
		IAContent.itemFluoriteDust = item("test_fluorite");
		IAContent.fluidEffluent = EnrichmentUnitProcess.fluid("test_effluent");
		IAContent.fluidDepletedEffluent = EnrichmentUnitProcess.fluid("test_depleted");
		IAContent.fluidDiluteHydrofluoricAcid = EnrichmentUnitProcess.fluid("test_dilute_acid");
		IAContent.fluidSulfuricAcid = EnrichmentUnitProcess.fluid("test_sulfuric");
		IAContent.itemCalciumChloride = item("test_calcium_chloride");
		immersiveatomic.common.IAPlantFluids.chlorine = EnrichmentUnitProcess.fluid("test_chlorine_gas");
		IAContent.fluidSludge = EnrichmentUnitProcess.fluid("test_sludge");
		net.minecraft.tileentity.TileEntity.register("test_neutralizer_master", Master.class);
	}

	public static void ports(World world, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		int[][] at = {{-1, -1, -7, PORT_RESIDUE}, {0, -1, -5, PORT_LIME}, {-4, -1, 1, PORT_LIQUID}, {-2, -1, 1, PORT_SOLID}, {0, 2, 1, PORT_ENERGY}};
		for(int[] p : at)
		{
			TileNeutralizer t = (TileNeutralizer)world.getTileEntity(MultiblockNeutralizer.instance.toWorld(trigger, facing, mirror, p[0], p[1], p[2]));
			check(t.getPort() == p[3] && t.getMaster() != null, "port " + p[3] + " is " + t.getPort());
			check(p[3] == PORT_ENERGY || world.getTileEntity(t.getPos().offset(t.portWorldFace())) == null, "port " + p[3] + " looks out");
			for(EnumFacing face : EnumFacing.VALUES)
			{
				boolean own = face == (p[3] == PORT_ENERGY ? EnumFacing.UP : t.portWorldFace());
				check(t.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face) == (own && (p[3] == PORT_LIME || p[3] == PORT_SOLID))
						&& t.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face) == (own && (p[3] == PORT_RESIDUE || p[3] == PORT_LIQUID))
						&& t.hasCapability(CapabilityEnergy.ENERGY, face) == (own && p[3] == PORT_ENERGY), "port " + p[3] + " serves its own thing only, on its own face: " + face);
			}
		}
	}

	public static void run()
	{
		// what goes in
		Master t = new Master();
		check(!t.limePort.insertItem(0, new ItemStack(IAContent.itemGypsum), false).isEmpty() && !t.solidPort.insertItem(0, new ItemStack(IAContent.itemQuicklime), false).isEmpty(), "quicklime only, at its port");
		check(t.limePort.insertItem(0, new ItemStack(IAContent.itemQuicklime, 2), false).isEmpty() && t.limePort.extractItem(0, 1, false).isEmpty(), "in, and not back");
		check(t.residue.fill(new FluidStack(FluidRegistry.WATER, 100), true) == 0 && t.residue.fill(new FluidStack(IAContent.fluidSludge, 100), true) == 0, "residues only");

		// each residue: everything stays until the end, then one cycle's worth
		Fluid[] fluids = {IAContent.fluidEffluent, IAContent.fluidDepletedEffluent, IAContent.fluidDiluteHydrofluoricAcid, IAContent.fluidSulfuricAcid, immersiveatomic.common.IAPlantFluids.chlorine};
		Item[] solids = {null, null, IAContent.itemFluoriteDust, IAContent.itemGypsum, IAContent.itemCalciumChloride};
		int[] liquids = {1000, 1000, 750, 750, 0};
		for(int i = 0; i < fluids.length; i++)
		{
			t = new Master().with(3, fluids[i], 3000).run(CYCLE_TICKS - 1, ENERGY);
			check(t.residue.fill(new FluidStack(fluids[(i + 1) % fluids.length], 100), true) == 0, "one residue at a time");
			check(t.state == STATE_RUNNING && t.in(SLOT_LIME) == 3 && t.residue.getFluidAmount() == 3000 && t.liquid.getFluidAmount() == 0 && t.in(SLOT_SOLID) == 0, "all stays until the end");
			t.run(1, ENERGY);
			check(t.in(SLOT_LIME) == 2 && t.residue.getFluidAmount() == 2000 && t.liquid.getFluidAmount() == liquids[i]
					&& (liquids[i] == 0 || t.liquid.getFluid().getFluid() == (i < 2 ? IAContent.fluidSludge : FluidRegistry.WATER)), "liquid of " + i);
			check(solids[i] == null ? t.in(SLOT_SOLID) == 0 : t.in(SLOT_SOLID) == 1 && t.inventory.getStackInSlot(SLOT_SOLID).getItem() == solids[i], "solid of " + i);
			t.run(CYCLE_TICKS * 5, ENERGY);
			check(t.state == STATE_NO_INPUT && t.in(SLOT_LIME) == 0 && t.residue.getFluidAmount() == 0 && t.liquid.getFluidAmount() == 3 * liquids[i] && t.in(SLOT_SOLID) == (i < 2 ? 0 : 3), "three cycles, no more: " + i);
		}

		t = new Master().with(3, IAContent.fluidSulfuricAcid, 3000).run(CYCLE_TICKS * 3, ENERGY);
		// the next residue, with the last one's products still there: waits, and loses nothing
		check(t.solidPort.extractItem(0, 64, true).getItem() == IAContent.itemGypsum && t.liquid.drain(100, false) != null, "products come out");
		t.with(2, IAContent.fluidDiluteHydrofluoricAcid, 1000).run(CYCLE_TICKS * 2, ENERGY);
		check(t.state == STATE_OUTPUT_FULL && t.in(SLOT_SOLID) == 3 && t.residue.getFluidAmount() == 1000, "gypsum in the way");
		t.solidPort.extractItem(0, 64, false);
		t.run(CYCLE_TICKS, ENERGY);
		check(t.inventory.getStackInSlot(SLOT_SOLID).getItem() == IAContent.itemFluoriteDust && t.liquid.getFluidAmount() == 3000, "goes on");
		t.with(1, IAContent.fluidEffluent, 1000).run(CYCLE_TICKS, ENERGY);
		check(t.state == STATE_OUTPUT_FULL && t.in(SLOT_LIME) == 1 && t.residue.getFluidAmount() == 1000, "water in the way of the sludge");
		t.liquid.drain(3000, true);
		t.run(CYCLE_TICKS, ENERGY);
		check(t.liquid.getFluid().getFluid() == IAContent.fluidSludge && t.in(SLOT_SOLID) == 1, "sludge, the dust left alone");

		// power cut half way, saved and loaded there: goes on from where it was
		t = new Master().with(2, IAContent.fluidSulfuricAcid, 2000).run(CYCLE_TICKS / 2, ENERGY);
		t.energy.set(0);
		t.run(200, 0);
		check(t.state == STATE_NO_POWER && t.progress == CYCLE_TICKS / 2 && !t.fed, "pauses");
		Master b = new Master();
		b.readFromNBT(t.writeToNBT(new NBTTagCompound()));
		check(b.progress == t.progress && b.in(SLOT_LIME) == 2 && b.residue.getFluidAmount() == 2000, "saved");
		b.run(CYCLE_TICKS / 2, ENERGY);
		check(b.in(SLOT_SOLID) == 1 && b.in(SLOT_LIME) == 1 && b.residue.getFluidAmount() == 1000, "goes on from where it was");

		// the lime taken out half way: nothing comes of it, and the next starts anew
		b.run(CYCLE_TICKS / 2, ENERGY);
		b.inventory.setStackInSlot(SLOT_LIME, ItemStack.EMPTY);
		b.run(1, ENERGY);
		check(b.progress == 0 && b.state == STATE_NO_INPUT && b.residue.getFluidAmount() == 1000 && b.in(SLOT_SOLID) == 1, "starts anew");
		b.energy.set(1000);
		b.run(100, 0);
		check(b.energy.getEnergyStored() == 1000 - 100 * IDLE_ENERGY, "idle power: " + b.energy.getEnergyStored());

		// outputs full
		Master f = new Master().with(5, IAContent.fluidSulfuricAcid, 5000);
		f.inventory.setStackInSlot(SLOT_SOLID, new ItemStack(IAContent.itemGypsum, 64));
		f.run(CYCLE_TICKS, ENERGY);
		check(f.state == STATE_OUTPUT_FULL && f.in(SLOT_LIME) == 5, "solids full");
		f.inventory.setStackInSlot(SLOT_SOLID, ItemStack.EMPTY);
		f.liquid.fillInternal(new FluidStack(FluidRegistry.WATER, TANK_CAPACITY - WATER_PER_CYCLE + 1), true);
		f.run(CYCLE_TICKS, ENERGY);
		check(f.state == STATE_OUTPUT_FULL && f.in(SLOT_LIME) == 5, "liquid full");

		// redstone, and the hammer's inversion
		f.liquid.drainInternal(TANK_CAPACITY, true);
		f.signal = true;
		f.run(50, ENERGY);
		check(f.state == STATE_DISABLED && f.progress == 0, "stopped by a signal");
		f.redstoneInverted = true;
		f.run(CYCLE_TICKS, ENERGY);
		check(f.in(SLOT_SOLID) == 1, "inverted: works with it");
	}
}
