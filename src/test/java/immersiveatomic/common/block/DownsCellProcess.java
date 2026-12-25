package immersiveatomic.common.block;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.IARawMaterials;
import immersiveatomic.common.multiblock.MultiblockDownsCell;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.oredict.OreDictionary;

import static immersiveatomic.common.block.EnrichmentUnitProcess.check;
import static immersiveatomic.common.block.TileDownsCell.*;
import static immersiveatomic.common.multiblock.DownsCellStructure.*;

/** The Downs Cell's process, tick by tick (run by DownsCellTest): melting, batches, cooling down and melting again, and that nothing is made or lost. */
public class DownsCellProcess
{
	public static final int[][] SOUND_PARTS = {RECTIFIER_PART, PUMP_PART, HEAT_PART};

	static class Master extends TileDownsCell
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

		int salt() { return inventory.getStackInSlot(SLOT_SALT).getCount(); }

		int flux() { return inventory.getStackInSlot(SLOT_FLUX).getCount(); }

		Master with(int salt)
		{
			inventory.setStackInSlot(SLOT_SALT, salt == 0 ? ItemStack.EMPTY : new ItemStack(IARawMaterials.itemSalt, salt));
			return this;
		}

		void has(int salt, int sodiumThere, int chlorineThere, String when)
		{
			check(salt() == salt && sodium.getFluidAmount() == sodiumThere && chlorine.getFluidAmount() == chlorineThere,
					when + ": " + salt() + " salt, " + sodium.getFluidAmount() + ", " + chlorine.getFluidAmount());
		}
	}

	private static void register(Block block)
	{
		ForgeRegistries.BLOCKS.register(block);
		ForgeRegistries.ITEMS.register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
	}

	public static void content()
	{
		HydrofluorinatorProcess.capabilities();
		register(IARawMaterials.reinforcedChromiteBricks = new Block(Material.ROCK).setRegistryName("minecraft", "test_bricks"));
		register(IARawMaterials.reinforcedChromiteBrickSlab = new BlockSheetmetalSlab.Half("test_slab", Material.ROCK, SoundType.STONE));
		ForgeRegistries.ITEMS.register(IARawMaterials.itemSalt = new Item().setRegistryName("minecraft", "test_salt"));
		ForgeRegistries.ITEMS.register(IAContent.itemCalciumChloride = new Item().setRegistryName("minecraft", "test_flux"));
		OreDictionary.registerOre("dustCalciumChloride", IAContent.itemCalciumChloride);
		OreDictionary.registerOre("dustSalt", IARawMaterials.itemSalt);
		OreDictionary.registerOre("dustSalt", Items.SUGAR);          // another mod's
		IAPlantFluids.liquidSodium = EnrichmentUnitProcess.fluid("test_sodium");
		IAPlantFluids.chlorine = EnrichmentUnitProcess.fluid("test_chlorine");
		net.minecraft.tileentity.TileEntity.register("test_downs_cell_master", Master.class);
	}

	public static void ports(World world, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		int[][] at = {{-2, -1, 0, PORT_SALT}, {-3, -1, 8, PORT_SODIUM}, {-1, -1, 8, PORT_CHLORINE}, {0, 2, 1, PORT_ENERGY}};
		for(int[] p : at)
		{
			TileDownsCell t = (TileDownsCell)world.getTileEntity(MultiblockDownsCell.instance.toWorld(trigger, facing, mirror, p[0], p[1], p[2]));
			check(t.getPort() == p[3] && t.getMaster() != null, "port " + p[3] + " is " + t.getPort());
			for(EnumFacing face : EnumFacing.VALUES)
			{
				boolean own = face == (p[3] == PORT_ENERGY ? EnumFacing.UP : t.portWorldFace());
				check(t.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, face) == (own && p[3] == PORT_SALT)
						&& t.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face) == (own && (p[3] == PORT_SODIUM || p[3] == PORT_CHLORINE))
						&& t.hasCapability(CapabilityEnergy.ENERGY, face) == (own && p[3] == PORT_ENERGY), "port " + p[3] + " serves its own thing only, on its own face: " + face);
			}
		}
	}

	public static void run()
	{
		// what goes in
		Master t = new Master();
		check(!t.saltPort.insertItem(0, new ItemStack(Items.STICK), false).isEmpty() && t.saltPort.insertItem(0, new ItemStack(Items.SUGAR), false).isEmpty(), "any dustSalt, and only it");
		check(t.saltPort.extractItem(0, 1, false).isEmpty() && t.sodium.fill(new FluidStack(FluidRegistry.WATER, 100), true) == 0, "in, and not back; the tanks only give");

		// cold: melts first, and only then the batch; everything stays until its end
		t = new Master().with(20).run(MELT_TICKS - 1, ENERGY);
		check(t.state == STATE_HEATING && t.heat < 1 && t.progress == 0, "melting");
		t.run(1, ENERGY);
		check(t.heat == 1 && t.progress == 1, "molten after exactly its time: " + t.heat);
		t.run(BATCH_TICKS - 2, ENERGY).has(20, 0, 0, "all stays until the end");
		t.run(1, ENERGY).has(12, 1000, 1000, "a batch");
		check(t.sodium.getFluid().getFluid() == IAPlantFluids.liquidSodium && t.chlorine.getFluid().getFluid() == IAPlantFluids.chlorine, "each in its tank");
		t.run(BATCH_TICKS, ENERGY).has(4, 2000, 2000, "the next one straight away, still molten");
		t.run(1, ENERGY);
		check(t.state == STATE_NO_INPUT && t.sodium.drain(500, true).amount == 500, "4 are not enough");

		// the flux: its own slot, the salt's full or not; melts sooner, takes less, one lasts its batches and not one more
		Master x = new Master().with(64);
		check(!x.saltPort.insertItem(SLOT_SALT, new ItemStack(IAContent.itemCalciumChloride), false).isEmpty() && !x.saltPort.insertItem(SLOT_FLUX, new ItemStack(IARawMaterials.itemSalt), false).isEmpty()
				&& x.saltPort.insertItem(SLOT_FLUX, new ItemStack(IAContent.itemCalciumChloride, 2), false).isEmpty() && x.saltPort.extractItem(SLOT_FLUX, 1, false).isEmpty(), "each in its slot");
		x.run(FLUX_MELT_TICKS, FLUX_ENERGY);
		check(FLUX_MELT_TICKS == MELT_TICKS / 2 && FLUX_ENERGY < ENERGY && x.heat == 1 && x.progress == 1 && x.energy.getEnergyStored() == 0, "molten in half the time, with less");
		x.run(BATCH_TICKS * 7 - 1, FLUX_ENERGY).has(8, 7000, 7000, "seven batches");
		check(x.flux() == 2 && x.fluxUsed == 7, "still the first one");
		Master y = new Master();
		y.readFromNBT(x.writeToNBT(new NBTTagCompound()));
		y.run(BATCH_TICKS + FLUX_MELT_TICKS, FLUX_ENERGY).has(0, 8000, 8000, "the eighth, saved and loaded before it");
		check(y.flux() == 1 && y.fluxUsed == 0, "one used up");
		// a cell saved before the flux had one slot
		NBTTagCompound old = new Master().with(5).writeToNBT(new NBTTagCompound());
		old.getCompoundTag("machine").getCompoundTag("inventory").setInteger("Size", 1);
		y.readFromNBT(old);
		check(y.salt() == 5 && y.flux() == 0 && y.inventory.getSlots() == SLOTS, "an old save keeps its salt");

		// waits: held molten; switched off: cools slowly, and only melts what it lost
		t.run(COOL_TICKS, HOLD_ENERGY);
		check(t.heat == 1, "held molten");
		t.signal = true;
		t.run(COOL_TICKS / 2 - 1, ENERGY);
		check(Math.abs(t.heat - .5) < .01, "half cold: " + t.heat);
		t.signal = false;
		t.with(8).run(MELT_TICKS / 2 + BATCH_TICKS + 10, ENERGY).has(0, 2500, 3000, "half the melting");
		t.signal = true;
		t.run(COOL_TICKS + 100, ENERGY);
		check(t.heat == 0, "cold: " + t.heat);

		// power cut half way, saved and loaded there: goes on from where it was, once molten again
		t = new Master().with(8).run(MELT_TICKS - 1 + BATCH_TICKS / 2, ENERGY);
		t.energy.set(0);
		t.run(COOL_TICKS / 10, 0);
		check(t.state == STATE_NO_POWER && t.progress == BATCH_TICKS / 2 && !t.fed && t.heat < .91F, "pauses, cooling");
		Master b = new Master();
		b.readFromNBT(t.writeToNBT(new NBTTagCompound()));
		check(b.progress == t.progress && b.heat == t.heat && b.salt() == 8, "saved");
		b.run(MELT_TICKS / 10 + BATCH_TICKS / 2 + 5, ENERGY).has(0, 1000, 1000, "goes on from where it was");

		// half the power: slower, but it gets there
		new Master().with(8).run(3 * (MELT_TICKS + BATCH_TICKS), ENERGY / 2).has(0, 1000, 1000, "half the power");

		// the salt taken out half way: nothing comes of it, and the next starts anew
		b.with(8).run(BATCH_TICKS / 2, ENERGY);
		b.with(0).run(1, ENERGY).has(0, 1000, 1000, "nothing for nothing");
		check(b.progress == 0, "starts anew");
		b.heat = 0;
		b.energy.set(1000);
		b.run(100, 0);
		check(b.energy.getEnergyStored() == 1000 - 100 * IDLE_ENERGY, "idle power: " + b.energy.getEnergyStored());

		// either output full stops it, with nothing lost; room again, it goes on
		for(int full = 0; full < 2; full++)
		{
			Master f = new Master().with(8);
			(full == 0 ? f.sodium : f.chlorine).fillInternal(new FluidStack(full == 0 ? IAPlantFluids.liquidSodium : IAPlantFluids.chlorine, TANK_CAPACITY - 999), true);
			f.run(100, ENERGY);
			check(f.state == STATE_OUTPUT_FULL && f.salt() == 8 && f.heat == 0, "full: " + full);
			(full == 0 ? f.sodium : f.chlorine).drain(1, true);
			f.run(MELT_TICKS + BATCH_TICKS, ENERGY);
			check(f.salt() == 0 && f.sodium.getFluidAmount() + f.chlorine.getFluidAmount() == TANK_CAPACITY + 1000, "room again");
		}

		// redstone, and the hammer's inversion
		Master r = new Master().with(8);
		r.signal = true;
		r.run(50, ENERGY);
		check(r.state == STATE_DISABLED && r.heat == 0, "stopped by a signal");
		r.redstoneInverted = true;
		r.run(MELT_TICKS + BATCH_TICKS, ENERGY).has(0, 1000, 1000, "inverted: works with it");
	}
}
